package com.raja.Backend.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;

// Anonymised view of a vote: deliberately contains no voter information
@Data
@AllArgsConstructor
public class VoteResponse {

    private Long id;

    private Long candidateId;

    private String candidateName;

    private Long positionId;

    private LocalDateTime votedAt;
}
