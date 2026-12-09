import API from "../api/axios";

// CAST VOTE (the voter is taken from the login token)
export const castVote = async (
    candidateId
) => {

    const response =
        await API.post(
            `/user/votes/${candidateId}`
        );

    return response.data;
};

// POSITIONS THE LOGGED-IN USER HAS VOTED FOR
export const getMyVotedPositions = async () => {

    const response =
        await API.get("/user/votes/my-positions");

    return response.data;
};

// GET VOTES BY POSITION (admin only, anonymised)
export const getVotesByPosition = async (
    positionId
) => {

    const response =
        await API.get(
            `/results/votes/position/${positionId}`
        );

    return response.data;
};

// GET RESULTS
export const getResultsByPosition = async (
    positionId
) => {

    const response =
        await API.get(
            `/results/position/${positionId}`
        );

    return response.data;
};