package com.example.tictactoe.web.dto;

import com.example.tictactoe.engine.Difficulty;
import com.example.tictactoe.engine.GameType;
import com.example.tictactoe.engine.PlayerSymbol;

public record CreateGameRequest(GameType gameType, Difficulty difficulty, PlayerSymbol playerSymbol) {
}
