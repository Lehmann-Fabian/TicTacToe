package com.example.tictactoe.engine.bot;

import com.example.tictactoe.engine.GameState;
import com.example.tictactoe.engine.PlayerSymbol;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class EasyRandomBot implements BotStrategy {
    @Override
    public int chooseMove(GameState game, PlayerSymbol botSymbol) {
        PlayerSymbol[] board = game.getBoardCopy();
        List<Integer> moves = BotLogicUtil.availableMoves(board);
        if (moves.isEmpty()) {
            throw new IllegalStateException("Kein Zug verfuegbar.");
        }
        int idx = ThreadLocalRandom.current().nextInt(moves.size());
        return moves.get(idx);
    }
}
