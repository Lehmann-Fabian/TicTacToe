package com.example.tictactoe.engine.connect4bot;

import com.example.tictactoe.engine.ConnectFourState;
import com.example.tictactoe.engine.Difficulty;
import com.example.tictactoe.engine.PlayerSymbol;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConnectFourBotStrategyTest {

    @Test
    void easyBotChoosesPlayableColumn() {
        ConnectFourEasyBot bot = new ConnectFourEasyBot();
        ConnectFourState game = ConnectFourState.create(UUID.randomUUID(), Difficulty.EASY, PlayerSymbol.X);

        int column = bot.chooseColumn(game, PlayerSymbol.O);

        assertTrue(column >= 0 && column < ConnectFourState.COLS);
    }

    @Test
    void mediumBotBlocksImmediateThreat() {
        ConnectFourMediumBot bot = new ConnectFourMediumBot();
        ConnectFourState game = ConnectFourState.create(UUID.randomUUID(), Difficulty.MEDIUM, PlayerSymbol.O);
        game.makeMove(0, PlayerSymbol.O);
        game.makeMove(3, PlayerSymbol.X);
        game.makeMove(1, PlayerSymbol.O);
        game.makeMove(4, PlayerSymbol.X);
        game.makeMove(6, PlayerSymbol.O);
        game.makeMove(5, PlayerSymbol.X);

        int column = bot.chooseColumn(game, PlayerSymbol.X);
        assertEquals(2, column);
    }

    @Test
    void hardBotTakesImmediateWin() {
        ConnectFourHardBot bot = new ConnectFourHardBot();
        ConnectFourState game = ConnectFourState.create(UUID.randomUUID(), Difficulty.HARD, PlayerSymbol.O);
        game.makeMove(6, PlayerSymbol.O);
        game.makeMove(0, PlayerSymbol.X);
        game.makeMove(6, PlayerSymbol.O);
        game.makeMove(1, PlayerSymbol.X);
        game.makeMove(5, PlayerSymbol.O);
        game.makeMove(2, PlayerSymbol.X);

        int column = bot.chooseColumn(game, PlayerSymbol.X);
        assertEquals(3, column);
    }
}
