package com.raja.Backend.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
// The database itself guarantees one vote per user per position,
// so two simultaneous requests can never both be saved.
@Table(
        name = "votes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_vote_user_position",
                columnNames = {"user_id", "position_id"}
        )
)
public class Vote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "candidate_id")
    private Candidate candidate;

    @ManyToOne
    @JoinColumn(name = "position_id")
    private Position position;

    private LocalDateTime votedAt;

    public Vote() {}

    public Vote(
            User user,
            Candidate candidate,
            Position position,
            LocalDateTime votedAt
    ) {
        this.user = user;
        this.candidate = candidate;
        this.position = position;
        this.votedAt = votedAt;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Candidate getCandidate() {
        return candidate;
    }

    public void setCandidate(Candidate candidate) {
        this.candidate = candidate;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        this.position = position;
    }

    public LocalDateTime getVotedAt() {
        return votedAt;
    }

    public void setVotedAt(LocalDateTime votedAt) {
        this.votedAt = votedAt;
    }
}
