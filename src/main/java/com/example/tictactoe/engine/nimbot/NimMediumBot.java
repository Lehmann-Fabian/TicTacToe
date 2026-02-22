package com.example.tictactoe.engine.nimbot;

import com.example.tictactoe.engine.NimState;
import com.example.tictactoe.engine.PlayerSymbol;

import java.util.concurrent.ThreadLocalRandom;

public class NimMediumBot implements NimBotStrategy {
    private static final int OPTIMAL_CHANCE_PERCENT = 65;

    private final NimHardBot hardBot = new NimHardBot();
    private final NimEasyBot easyBot = new NimEasyBot();

    @Override
    public int chooseTakeCount(NimState game, PlayerSymbol botSymbol) {
        if (ThreadLocalRandom.current().nextInt(100) < OPTIMAL_CHANCE_PERCENT) {
            return hardBot.chooseTakeCount(game, botSymbol);
        }
        return easyBot.chooseTakeCount(game, botSymbol);
    }
}
