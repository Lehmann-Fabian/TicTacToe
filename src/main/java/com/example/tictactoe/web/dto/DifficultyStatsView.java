package com.example.tictactoe.web.dto;

public record DifficultyStatsView(
        long totalGames,
        long inProgressGames,
        long completedGames,
        long playerWins,
        long botWins,
        long draws
) {
}
