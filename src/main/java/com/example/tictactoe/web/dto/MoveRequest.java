package com.example.tictactoe.web.dto;

import com.example.tictactoe.engine.PlayerSymbol;

public record MoveRequest(int cellIndex, PlayerSymbol symbol) {
}
