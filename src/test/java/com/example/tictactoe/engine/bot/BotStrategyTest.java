package com.example.tictactoe.engine.bot;

import com.example.tictactoe.engine.Difficulty;
import com.example.tictactoe.engine.GameState;
import com.example.tictactoe.engine.PlayerSymbol;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BotStrategyTest {

    @Test
    void easyBotPicksOnlyFreeFields() {
        EasyRandomBot bot = new EasyRandomBot();
        GameState game = GameState.create(UUID.randomUUID(), Difficulty.EASY, PlayerSymbol.X);
        game.makeMove(0, PlayerSymbol.X);
        game.makeMove(4, PlayerSymbol.O);

        int move = bot.chooseMove(game, PlayerSymbol.O);
        List<Integer> free = BotLogicUtil.availableMoves(game.getBoardCopy());
        assertTrue(free.contains(move));
    }

    @Test
    void mediumBotBlocksImmediateLoss() {
        MediumBot bot = new MediumBot();
        GameState game = GameState.create(UUID.randomUUID(), Difficulty.MEDIUM, PlayerSymbol.X);
        game.makeMove(0, PlayerSymbol.X);
        game.makeMove(4, PlayerSymbol.O);
        game.makeMove(1, PlayerSymbol.X);

        int move = bot.chooseMove(game, PlayerSymbol.O);
        assertEquals(2, move);
    }

    @Test
    void hardBotDoesNotLoseAgainstAnyPlayerSequence() {
        HardBot bot = new HardBot();
        PlayerSymbol botSymbol = PlayerSymbol.O;
        PlayerSymbol[] board = new PlayerSymbol[9];

        boolean botCanLose = exploreAllPlayerBranches(board, PlayerSymbol.X, botSymbol, bot);
        assertTrue(!botCanLose);
    }

    private boolean exploreAllPlayerBranches(PlayerSymbol[] board, PlayerSymbol turn, PlayerSymbol bot, HardBot hardBot) {
        PlayerSymbol winner = BotLogicUtil.winner(board);
        if (winner != null) {
            return winner != bot;
        }
        if (BotLogicUtil.isDraw(board)) {
            return false;
        }

        if (turn == bot) {
            int move = hardBot.chooseMove(board, bot);
            board[move] = bot;
            boolean loses = exploreAllPlayerBranches(board, bot.other(), bot, hardBot);
            board[move] = null;
            return loses;
        }

        for (int move : BotLogicUtil.availableMoves(board)) {
            board[move] = turn;
            boolean branchLoses = exploreAllPlayerBranches(board, turn.other(), bot, hardBot);
            board[move] = null;
            if (branchLoses) {
                return true;
            }
        }
        return false;
    }

}
