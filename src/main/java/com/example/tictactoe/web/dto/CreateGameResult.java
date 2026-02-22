package com.example.tictactoe.web.dto;

import com.example.tictactoe.engine.GameType;

import java.util.UUID;

public record CreateGameResult(UUID gameId, GameType gameType) {
}
