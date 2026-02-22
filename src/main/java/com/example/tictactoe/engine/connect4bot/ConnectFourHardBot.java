package com.example.tictactoe.engine.connect4bot;

import com.example.tictactoe.engine.ConnectFourState;
import com.example.tictactoe.engine.PlayerSymbol;

import java.util.Comparator;
import java.util.List;

public class ConnectFourHardBot implements ConnectFourBotStrategy {
    private static final int SEARCH_DEPTH = 6;

    @Override
    public int chooseColumn(ConnectFourState game, PlayerSymbol botSymbol) {
        PlayerSymbol[] board = game.getBoardCopy();
        List<Integer> moves = orderedMoves(ConnectFourLogicUtil.availableColumns(board));
        if (moves.isEmpty()) {
            throw new IllegalStateException("No move available.");
        }

        Integer immediateWin = findImmediateWinningColumn(board, moves, botSymbol);
        if (immediateWin != null) {
            return immediateWin;
        }

        Integer forcedBlock = findImmediateWinningColumn(board, moves, botSymbol.other());
        if (forcedBlock != null) {
            return forcedBlock;
        }

        int bestMove = moves.getFirst();
        int bestScore = Integer.MIN_VALUE;
        int alpha = Integer.MIN_VALUE;
        int beta = Integer.MAX_VALUE;

        for (int col : moves) {
            int row = ConnectFourLogicUtil.findDropRow(board, col);
            int idx = ConnectFourLogicUtil.index(row, col);
            board[idx] = botSymbol;
            int score = minimax(board, SEARCH_DEPTH - 1, alpha, beta, false, botSymbol);
            board[idx] = null;

            if (score > bestScore) {
                bestScore = score;
                bestMove = col;
            }
            alpha = Math.max(alpha, bestScore);
        }
        return bestMove;
    }

    private int minimax(PlayerSymbol[] board, int depth, int alpha, int beta, boolean maximizing, PlayerSymbol bot) {
        if (ConnectFourLogicUtil.hasWinner(board, bot)) {
            return 250_000 + depth;
        }
        if (ConnectFourLogicUtil.hasWinner(board, bot.other())) {
            return -250_000 - depth;
        }
        if (depth == 0 || ConnectFourLogicUtil.isDraw(board)) {
            return ConnectFourLogicUtil.evaluateBoard(board, bot);
        }

        List<Integer> moves = orderedMoves(ConnectFourLogicUtil.availableColumns(board));
        if (maximizing) {
            int value = Integer.MIN_VALUE;
            for (int col : moves) {
                int row = ConnectFourLogicUtil.findDropRow(board, col);
                int idx = ConnectFourLogicUtil.index(row, col);
                board[idx] = bot;
                int score = minimax(board, depth - 1, alpha, beta, false, bot);
                board[idx] = null;
                value = Math.max(value, score);
                alpha = Math.max(alpha, value);
                if (alpha >= beta) {
                    break;
                }
            }
            return value;
        }

        int value = Integer.MAX_VALUE;
        for (int col : moves) {
            int row = ConnectFourLogicUtil.findDropRow(board, col);
            int idx = ConnectFourLogicUtil.index(row, col);
            board[idx] = bot.other();
            int score = minimax(board, depth - 1, alpha, beta, true, bot);
            board[idx] = null;
            value = Math.min(value, score);
            beta = Math.min(beta, value);
            if (alpha >= beta) {
                break;
            }
        }
        return value;
    }

    private Integer findImmediateWinningColumn(PlayerSymbol[] board, List<Integer> moves, PlayerSymbol symbol) {
        for (int col : moves) {
            int row = ConnectFourLogicUtil.findDropRow(board, col);
            int idx = ConnectFourLogicUtil.index(row, col);
            board[idx] = symbol;
            boolean winning = ConnectFourLogicUtil.hasWinner(board, symbol);
            board[idx] = null;
            if (winning) {
                return col;
            }
        }
        return null;
    }

    private List<Integer> orderedMoves(List<Integer> moves) {
        int center = ConnectFourState.COLS / 2;
        return moves.stream()
                .sorted(Comparator.comparingInt(c -> Math.abs(c - center)))
                .toList();
    }
}
