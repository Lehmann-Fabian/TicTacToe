package com.example.tictactoe.web.dto;

import com.example.tictactoe.engine.Difficulty;
import com.example.tictactoe.engine.GameType;
import com.example.tictactoe.engine.GameStatus;
import com.example.tictactoe.engine.PlayerSymbol;

import java.time.Instant;
import java.util.UUID;

public record GameView(
        UUID id,
        GameType gameType,
        Difficulty difficulty,
        PlayerSymbol playerSymbol,
        PlayerSymbol currentTurn,
        GameStatus status,
        PlayerSymbol[] board,
        int rows,
        int cols,
        Instant createdAt,
        Instant turnStartedAt
) {
}
