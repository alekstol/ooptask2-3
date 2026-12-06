package org.example.persist;
import java.util.List;
/** Сериализуемый снимок партии для JSON. */
public record GameSnapshot(
        long seed,
        int roundNumber,
        int maxScore,
        List<PlayerDto> players,
        List<CardDto> currentTrick,
        String currentSuit,
        boolean heartsBroken,
        int trickLeader,
        List<CardDto> playedCards)
{
    public record PlayerDto(String name, List<CardDto> hand, int totalScore, int roundScore) {}
    public record CardDto(String suit, String rank) {}
}