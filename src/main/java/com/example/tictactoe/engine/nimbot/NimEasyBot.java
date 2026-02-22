package com.example.tictactoe.engine.nimbot;

import com.example.tictactoe.engine.NimState;
import com.example.tictactoe.engine.PlayerSymbol;

import java.util.concurrent.ThreadLocalRandom;

public class NimEasyBot implements NimBotStrategy {
    @Override
    public int chooseTakeCount(NimState game, PlayerSymbol botSymbol) {
        int maxTake = Math.min(NimState.MAX_TAKE, game.getRemainingMatches());
        return ThreadLocalRandom.current().nextInt(1, maxTake + 1);
    }
}
