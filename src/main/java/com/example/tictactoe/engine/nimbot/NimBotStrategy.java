package com.example.tictactoe.engine.nimbot;

import com.example.tictactoe.engine.NimState;
import com.example.tictactoe.engine.PlayerSymbol;

public interface NimBotStrategy {
    int chooseTakeCount(NimState game, PlayerSymbol botSymbol);
}
