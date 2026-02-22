package com.example.tictactoe.web.dto;

import com.example.tictactoe.engine.Difficulty;
import com.example.tictactoe.engine.GameStatus;
import com.example.tictactoe.engine.PlayerSymbol;

import java.time.Instant;
import java.util.UUID;

public record GameView(
        UUID id,
        Difficulty difficulty,
        PlayerSymbol playerSymbol,
        PlayerSymbol currentTurn,
        GameStatus status,
        PlayerSymbol[] board,
        Instant createdAt,
        Instant turnStartedAt
) {
}
