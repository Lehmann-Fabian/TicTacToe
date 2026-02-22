package com.example.tictactoe.engine.nimbot;

import com.example.tictactoe.engine.NimState;
import com.example.tictactoe.engine.PlayerSymbol;

public class NimHardBot implements NimBotStrategy {
    @Override
    public int chooseTakeCount(NimState game, PlayerSymbol botSymbol) {
        int remaining = game.getRemainingMatches();
        int take = remaining % (NimState.MAX_TAKE + 1);
        if (take == 0) {
            take = 1;
        }
        return Math.min(take, Math.min(NimState.MAX_TAKE, remaining));
    }
}
