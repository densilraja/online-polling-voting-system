package com.raja.Backend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raja.Backend.entity.Candidate;
import com.raja.Backend.entity.Position;
import com.raja.Backend.entity.User;
import com.raja.Backend.entity.Vote;
import com.raja.Backend.repository.CandidateRepository;
import com.raja.Backend.repository.PositionRepository;
import com.raja.Backend.repository.UserRepository;
import com.raja.Backend.repository.VoteRepository;

@SpringBootTest
@AutoConfigureMockMvc
class VotingSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PositionRepository positionRepository;
    @Autowired private CandidateRepository candidateRepository;
    @Autowired private VoteRepository voteRepository;

    private Candidate candidate;

    @BeforeEach
    void setUp() {
        voteRepository.deleteAll();
        candidateRepository.deleteAll();
        positionRepository.deleteAll();
        userRepository.findAll().stream()
                .filter(u -> !u.getEmail().equals("admin@test.local"))
                .forEach(userRepository::delete);

        Position position = new Position();
        position.setTitle("President");
        position.setActive(true);
        position.setEndTime(LocalDateTime.now().plusDays(1));
        positionRepository.save(position);

        candidate = new Candidate();
        candidate.setName("Candidate A");
        candidate.setParty("Party A");
        candidate.setPosition(position);
        candidateRepository.save(candidate);
    }

    private JsonNode register(String name, String email) throws Exception {
        String body = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","email":"%s","password":"Secret123!"}
                                """.formatted(name, email)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    private String login(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("token").asText();
    }

    @Test
    void voteIsRecordedForTokenOwner_notForAnyIdInTheUrl() throws Exception {
        String aliceToken = register("Alice", "alice@test.local").get("token").asText();
        JsonNode bob = register("Bob", "bob@test.local");

        // The old endpoint that took a userId in the URL no longer exists
        mockMvc.perform(post("/user/votes/{userId}/{candidateId}",
                        bob.get("id").asLong(), candidate.getId())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/user/votes/{candidateId}", candidate.getId())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk());

        List<Vote> votes = voteRepository.findAll();
        assertThat(votes).hasSize(1);
        assertThat(votes.get(0).getUser().getEmail()).isEqualTo("alice@test.local");

        // Alice sees her own vote; Bob has none
        mockMvc.perform(get("/user/votes/my-positions")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/user/votes/my-positions")
                        .header("Authorization", "Bearer " + bob.get("token").asText()))
                .andExpect(jsonPath("$.length()").value(0));

        // Second vote for the same position is rejected
        mockMvc.perform(post("/user/votes/{candidateId}", candidate.getId())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isConflict());
    }

    @Test
    void databaseRejectsDuplicateVoteForSamePosition() {
        User user = new User();
        user.setName("Dup");
        user.setEmail("dup@test.local");
        user.setPassword("x");
        user.setRole(com.raja.Backend.entity.Role.USER);
        userRepository.save(user);

        voteRepository.saveAndFlush(new Vote(user, candidate, candidate.getPosition(), LocalDateTime.now()));

        assertThatThrownBy(() -> voteRepository.saveAndFlush(
                new Vote(user, candidate, candidate.getPosition(), LocalDateTime.now())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void blockedUserCannotLoginOrUseExistingToken() throws Exception {
        String token = register("Carol", "carol@test.local").get("token").asText();

        User carol = userRepository.findByEmail("carol@test.local").orElseThrow();
        carol.setBlocked(true);
        userRepository.save(carol);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"carol@test.local\",\"password\":\"Secret123!\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Your account has been blocked"));

        mockMvc.perform(post("/user/votes/{candidateId}", candidate.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        assertThat(voteRepository.count()).isZero();
    }

    @Test
    void voteAfterEndTimeIsRejected() throws Exception {
        Position position = candidate.getPosition();
        position.setEndTime(LocalDateTime.now().minusMinutes(5));
        positionRepository.save(position);

        String token = register("Dave", "dave@test.local").get("token").asText();

        mockMvc.perform(post("/user/votes/{candidateId}", candidate.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        assertThat(voteRepository.count()).isZero();
    }

    @Test
    void voteListIsAdminOnlyAndContainsNoVoterData() throws Exception {
        String userToken = register("Eve", "eve@test.local").get("token").asText();
        mockMvc.perform(post("/user/votes/{candidateId}", candidate.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());

        Long positionId = candidate.getPosition().getId();

        mockMvc.perform(get("/results/votes/position/{id}", positionId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        String adminToken = login("admin@test.local", "test-admin-password");
        String body = mockMvc.perform(get("/results/votes/position/{id}", positionId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].candidateName").value("Candidate A"))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("eve@test.local", "password", "user");
    }

    @Test
    void invalidTokenIsTreatedAsUnauthenticated() throws Exception {
        mockMvc.perform(get("/user/positions")
                        .header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void uploadRejectsNonImageFiles() throws Exception {
        String adminToken = login("admin@test.local", "test-admin-password");

        MockMultipartFile script = new MockMultipartFile(
                "file", "evil.html", "text/html", "<script>alert(1)</script>".getBytes());
        mockMvc.perform(multipart("/admin/upload/image").file(script)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        MockMultipartFile fakePng = new MockMultipartFile(
                "file", "fake.png", "image/png", "<script>alert(1)</script>".getBytes());
        mockMvc.perform(multipart("/admin/upload/image").file(fakePng)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        MockMultipartFile realPng = new MockMultipartFile("file", "logo.png", "image/png", png);
        mockMvc.perform(multipart("/admin/upload/image").file(realPng)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.matchesPattern(
                        "http://localhost/uploads/[0-9a-f-]+\\.png")));
    }
}
