package com.example.tictactoe.web.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record GameStatisticsView(
        long totalGames,
        long inProgressGames,
        long completedGames,
        long playerWins,
        long botWins,
        long draws,
        double avgMovesCompletedGames,
        double avgDurationSecondsCompletedGames,
        Map<String, DifficultyStatsView> byDifficulty,
        List<RecentGameView> recentCompletedGames
) {
    public record RecentGameView(
            UUID gameId,
            String difficulty,
            String winner,
            int moves,
            long durationSeconds
    ) {
    }
}
