package com.raja.Backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.raja.Backend.entity.Candidate;
import com.raja.Backend.entity.Position;
import com.raja.Backend.entity.Role;
import com.raja.Backend.entity.User;
import com.raja.Backend.entity.Vote;
import com.raja.Backend.exception.AlreadyVotedException;
import com.raja.Backend.exception.ElectionNotActiveException;
import com.raja.Backend.exception.UserBlockedException;
import com.raja.Backend.repository.CandidateRepository;
import com.raja.Backend.repository.UserRepository;
import com.raja.Backend.repository.VoteRepository;

@ExtendWith(MockitoExtension.class)
class VoteServiceTest {

    @Mock
    private VoteRepository voteRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CandidateRepository candidateRepository;

    @InjectMocks
    private VoteService voteService;

    private User voter;
    private Position position;
    private Candidate candidate;

    @BeforeEach
    void setUp() {
        voter = new User();
        voter.setId(1L);
        voter.setEmail("voter@test.local");
        voter.setRole(Role.USER);

        position = new Position();
        position.setId(10L);
        position.setActive(true);
        position.setEndTime(LocalDateTime.now().plusDays(1));

        candidate = new Candidate();
        candidate.setId(100L);
        candidate.setName("Candidate A");
        candidate.setPosition(position);
    }

    private void stubLookups() {
        when(userRepository.findByEmail("voter@test.local"))
                .thenReturn(Optional.of(voter));
        when(candidateRepository.findById(100L))
                .thenReturn(Optional.of(candidate));
    }

    @Test
    void castVote_recordsVoteForAuthenticatedUser() {
        stubLookups();

        String result = voteService.castVote("voter@test.local", 100L);

        assertThat(result).isEqualTo("Vote Cast Successfully");
        ArgumentCaptor<Vote> saved = ArgumentCaptor.forClass(Vote.class);
        verify(voteRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getUser()).isSameAs(voter);
        assertThat(saved.getValue().getCandidate()).isSameAs(candidate);
        assertThat(saved.getValue().getPosition()).isSameAs(position);
    }

    @Test
    void castVote_rejectsBlockedUser() {
        voter.setBlocked(true);
        when(userRepository.findByEmail("voter@test.local"))
                .thenReturn(Optional.of(voter));

        assertThatThrownBy(() -> voteService.castVote("voter@test.local", 100L))
                .isInstanceOf(UserBlockedException.class);
        verify(voteRepository, never()).saveAndFlush(any());
    }

    @Test
    void castVote_rejectsInactivePosition() {
        position.setActive(false);
        stubLookups();

        assertThatThrownBy(() -> voteService.castVote("voter@test.local", 100L))
                .isInstanceOf(ElectionNotActiveException.class);
        verify(voteRepository, never()).saveAndFlush(any());
    }

    @Test
    void castVote_rejectsPositionPastEndTime() {
        position.setEndTime(LocalDateTime.now().minusMinutes(1));
        stubLookups();

        assertThatThrownBy(() -> voteService.castVote("voter@test.local", 100L))
                .isInstanceOf(ElectionNotActiveException.class)
                .hasMessageContaining("ended");
        verify(voteRepository, never()).saveAndFlush(any());
    }

    @Test
    void castVote_rejectsSecondVoteForSamePosition() {
        stubLookups();
        when(voteRepository.existsByUserIdAndPositionId(1L, 10L))
                .thenReturn(true);

        assertThatThrownBy(() -> voteService.castVote("voter@test.local", 100L))
                .isInstanceOf(AlreadyVotedException.class);
        verify(voteRepository, never()).saveAndFlush(any());
    }

    @Test
    void castVote_mapsUniqueConstraintViolationToAlreadyVoted() {
        // Simulates a concurrent request that slipped past the exists() check
        stubLookups();
        when(voteRepository.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> voteService.castVote("voter@test.local", 100L))
                .isInstanceOf(AlreadyVotedException.class);
    }
}
