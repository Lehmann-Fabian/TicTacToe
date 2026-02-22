package com.example.tictactoe.engine.bot;

import com.example.tictactoe.engine.GameState;
import com.example.tictactoe.engine.PlayerSymbol;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class MediumBot implements BotStrategy {
    @Override
    public int chooseMove(GameState game, PlayerSymbol botSymbol) {
        PlayerSymbol[] board = game.getBoardCopy();
        List<Integer> moves = BotLogicUtil.availableMoves(board);
        if (moves.isEmpty()) {
            throw new IllegalStateException("Kein Zug verfuegbar.");
        }

        Integer winningMove = findWinningMove(board, botSymbol);
        if (winningMove != null) {
            return winningMove;
        }

        Integer blockingMove = findWinningMove(board, botSymbol.other());
        if (blockingMove != null) {
            return blockingMove;
        }

        if (board[4] == null && ThreadLocalRandom.current().nextInt(100) < 70) {
            return 4;
        }

        List<Integer> corners = new ArrayList<>();
        for (int corner : new int[]{0, 2, 6, 8}) {
            if (board[corner] == null) {
                corners.add(corner);
            }
        }
        if (!corners.isEmpty() && ThreadLocalRandom.current().nextInt(100) < 75) {
            return corners.get(ThreadLocalRandom.current().nextInt(corners.size()));
        }

        return moves.get(ThreadLocalRandom.current().nextInt(moves.size()));
    }

    private Integer findWinningMove(PlayerSymbol[] board, PlayerSymbol symbol) {
        for (int move : BotLogicUtil.availableMoves(board)) {
            board[move] = symbol;
            boolean wins = BotLogicUtil.winner(board) == symbol;
            board[move] = null;
            if (wins) {
                return move;
            }
        }
        return null;
    }
}
