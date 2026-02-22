package com.example.tictactoe.engine.connect4bot;

import com.example.tictactoe.engine.ConnectFourState;
import com.example.tictactoe.engine.PlayerSymbol;

public interface ConnectFourBotStrategy {
    int chooseColumn(ConnectFourState game, PlayerSymbol botSymbol);
}

