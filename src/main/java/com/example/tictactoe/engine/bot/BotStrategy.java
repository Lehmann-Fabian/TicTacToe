package com.example.tictactoe.engine.bot;

import com.example.tictactoe.engine.GameState;
import com.example.tictactoe.engine.PlayerSymbol;

public interface BotStrategy {
    int chooseMove(GameState game, PlayerSymbol botSymbol);
}
