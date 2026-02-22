package com.example.tictactoe.engine.connect4bot;

import com.example.tictactoe.engine.ConnectFourState;
import com.example.tictactoe.engine.PlayerSymbol;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class ConnectFourEasyBot implements ConnectFourBotStrategy {
    @Override
    public int chooseColumn(ConnectFourState game, PlayerSymbol botSymbol) {
        List<Integer> moves = ConnectFourLogicUtil.availableColumns(game.getBoardCopy());
        if (moves.isEmpty()) {
            throw new IllegalStateException("No move available.");
        }
        return moves.get(ThreadLocalRandom.current().nextInt(moves.size()));
    }
}
