package com.raja.Backend.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.raja.Backend.dto.CandidateResponse;
import com.raja.Backend.dto.PositionResponse;
import com.raja.Backend.service.CandidateService;
import com.raja.Backend.service.PositionService;
import com.raja.Backend.service.VoteService;

@RestController
@RequestMapping("/user")
public class UserVoteController {

    @Autowired
    private VoteService voteService;

    @Autowired
    private PositionService positionService;

    @Autowired
    private CandidateService candidateService;


    // Cast a vote as the logged-in user.
    // The voter comes from the JWT (authentication.getName() is the email),
    // not from the URL, so a user cannot vote on someone else's behalf.
    @PostMapping("/votes/{candidateId}")
    public String castVote(
            @PathVariable Long candidateId,
            Authentication authentication
    ) {

        return voteService.castVote(
                authentication.getName(),
                candidateId
        );
    }


    // Position IDs the logged-in user has already voted for
    @GetMapping("/votes/my-positions")
    public List<Long> getMyVotedPositions(
            Authentication authentication
    ) {

        return voteService.getVotedPositionIds(
                authentication.getName()
        );
    }


    @GetMapping("/positions")
    public List<PositionResponse> getPositions() {

        return positionService.getAllPositions();
    }


    @GetMapping("/candidates")
    public List<CandidateResponse> getCandidates() {

        return candidateService.getAllCandidates();
    }
}
