package com.raja.Backend.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.raja.Backend.dto.VoteResponse;
import com.raja.Backend.dto.VoteResultDTO;
import com.raja.Backend.entity.Candidate;
import com.raja.Backend.entity.Position;
import com.raja.Backend.entity.User;
import com.raja.Backend.entity.Vote;
import com.raja.Backend.exception.AlreadyVotedException;
import com.raja.Backend.exception.CandidateNotFoundException;
import com.raja.Backend.exception.ElectionNotActiveException;
import com.raja.Backend.exception.UserBlockedException;
import com.raja.Backend.exception.UserNotFoundException;
import com.raja.Backend.repository.CandidateRepository;
import com.raja.Backend.repository.UserRepository;
import com.raja.Backend.repository.VoteRepository;

@Service
public class VoteService {

    @Autowired
    private VoteRepository voteRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CandidateRepository candidateRepository;


    // -------------------- CAST VOTE --------------------

    // The voter is identified by the email inside their verified JWT,
    // never by an ID sent in the request, so nobody can vote as someone else.
    @Transactional
    public String castVote(
            String voterEmail,
            Long candidateId
    ) {

        User user = userRepository.findByEmail(voterEmail)
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User not found"
                        )
                );

        if (user.isBlocked()) {
            throw new UserBlockedException(
                    "Your account has been blocked"
            );
        }

        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() ->
                        new CandidateNotFoundException(
                                "Candidate not found"
                        )
                );

        Position position = candidate.getPosition();

        if (!position.isActive()) {
            throw new ElectionNotActiveException(
                    "Election is not active"
            );
        }

        if (position.getEndTime() != null
                && LocalDateTime.now().isAfter(position.getEndTime())) {
            throw new ElectionNotActiveException(
                    "Election is not active: voting for this position has ended"
            );
        }

        if (voteRepository.existsByUserIdAndPositionId(
                user.getId(),
                position.getId()
        )) {
            throw new AlreadyVotedException(
                    "You already voted for this position"
            );
        }

        Vote vote = new Vote();
        vote.setUser(user);
        vote.setCandidate(candidate);
        vote.setPosition(position);
        vote.setVotedAt(LocalDateTime.now());

        try {
            // Flush now so a duplicate is caught here. If two requests
            // pass the check above at the same moment, the database's
            // unique (user_id, position_id) constraint rejects the second.
            voteRepository.saveAndFlush(vote);
        } catch (DataIntegrityViolationException e) {
            throw new AlreadyVotedException(
                    "You already voted for this position"
            );
        }

        return "Vote Cast Successfully";
    }


    // -------------------- MY VOTED POSITIONS --------------------

    public List<Long> getVotedPositionIds(String voterEmail) {

        User user = userRepository.findByEmail(voterEmail)
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User not found"
                        )
                );

        return voteRepository.findVotedPositionIdsByUserId(
                user.getId()
        );
    }


    // -------------------- VOTES BY POSITION (anonymised) --------------------

    public List<VoteResponse> getVotesByPosition(
            Long positionId
    ) {

        return voteRepository.findByPositionId(positionId)
                .stream()
                .map(vote -> new VoteResponse(
                        vote.getId(),
                        vote.getCandidate().getId(),
                        vote.getCandidate().getName(),
                        vote.getPosition().getId(),
                        vote.getVotedAt()
                ))
                .toList();
    }


    // -------------------- RESULTS --------------------

    public List<VoteResultDTO> getResultsByPosition(
            Long positionId
    ) {

        return voteRepository.getResultsByPosition(
                positionId
        );
    }

    public VoteResultDTO getWinner(
            Long positionId
    ) {

        List<VoteResultDTO> results =
                voteRepository.getResultsByPosition(
                        positionId
                );

        if (results.isEmpty()) {
            return null;
        }

        return results.get(0);
    }

    public Long getTotalVotes() {

        return voteRepository.count();
    }

    public Long getTotalVoters() {

        return voteRepository.countDistinctVoters();
    }
}
