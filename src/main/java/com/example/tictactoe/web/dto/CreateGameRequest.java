package com.example.tictactoe.web.dto;

import com.example.tictactoe.engine.Difficulty;
import com.example.tictactoe.engine.PlayerSymbol;

public record CreateGameRequest(Difficulty difficulty, PlayerSymbol playerSymbol) {
}
