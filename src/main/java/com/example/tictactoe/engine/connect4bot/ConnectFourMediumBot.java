package com.example.tictactoe.engine.connect4bot;

import com.example.tictactoe.engine.ConnectFourState;
import com.example.tictactoe.engine.PlayerSymbol;

import java.util.Comparator;
import java.util.List;

public class ConnectFourMediumBot implements ConnectFourBotStrategy {
    @Override
    public int chooseColumn(ConnectFourState game, PlayerSymbol botSymbol) {
        PlayerSymbol[] board = game.getBoardCopy();
        List<Integer> moves = ConnectFourLogicUtil.availableColumns(board);
        if (moves.isEmpty()) {
            throw new IllegalStateException("No move available.");
        }

        Integer win = findImmediateWinningColumn(board, moves, botSymbol);
        if (win != null) {
            return win;
        }
        Integer block = findImmediateWinningColumn(board, moves, botSymbol.other());
        if (block != null) {
            return block;
        }

        return moves.stream()
                .min(Comparator.comparingInt(c -> Math.abs(c - (ConnectFourState.COLS / 2))))
                .orElse(moves.getFirst());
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
}
