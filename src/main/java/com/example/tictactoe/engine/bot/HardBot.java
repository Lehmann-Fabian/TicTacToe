package com.example.tictactoe.engine.bot;

import com.example.tictactoe.engine.GameState;
import com.example.tictactoe.engine.PlayerSymbol;

import java.util.List;

public class HardBot implements BotStrategy {
    @Override
    public int chooseMove(GameState game, PlayerSymbol botSymbol) {
        return chooseMove(game.getBoardCopy(), botSymbol);
    }

    int chooseMove(PlayerSymbol[] board, PlayerSymbol botSymbol) {
        List<Integer> moves = BotLogicUtil.availableMoves(board);
        if (moves.isEmpty()) {
            throw new IllegalStateException("Kein Zug verfuegbar.");
        }

        int bestScore = Integer.MIN_VALUE;
        int bestMove = moves.getFirst();
        for (int move : moves) {
            board[move] = botSymbol;
            int score = minimax(board, botSymbol.other(), botSymbol, 1);
            board[move] = null;
            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
            }
        }
        return bestMove;
    }

    private int minimax(PlayerSymbol[] board, PlayerSymbol current, PlayerSymbol bot, int depth) {
        PlayerSymbol winner = BotLogicUtil.winner(board);
        if (winner != null) {
            if (winner == bot) {
                return 10 - depth;
            }
            return depth - 10;
        }
        if (BotLogicUtil.isDraw(board)) {
            return 0;
        }

        List<Integer> moves = BotLogicUtil.availableMoves(board);
        int best = current == bot ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        for (int move : moves) {
            board[move] = current;
            int score = minimax(board, current.other(), bot, depth + 1);
            board[move] = null;
            if (current == bot) {
                best = Math.max(best, score);
            } else {
                best = Math.min(best, score);
            }
        }
        return best;
    }
}
