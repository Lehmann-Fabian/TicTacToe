package com.example.tictactoe.engine.bot;

import com.example.tictactoe.engine.PlayerSymbol;

import java.util.ArrayList;
import java.util.List;

final class BotLogicUtil {
    private static final int[][] LINES = new int[][]{
            {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
            {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
            {0, 4, 8}, {2, 4, 6}
    };

    private BotLogicUtil() {
    }

    static List<Integer> availableMoves(PlayerSymbol[] board) {
        List<Integer> moves = new ArrayList<>();
        for (int i = 0; i < board.length; i++) {
            if (board[i] == null) {
                moves.add(i);
            }
        }
        return moves;
    }

    static PlayerSymbol winner(PlayerSymbol[] board) {
        for (int[] line : LINES) {
            PlayerSymbol a = board[line[0]];
            PlayerSymbol b = board[line[1]];
            PlayerSymbol c = board[line[2]];
            if (a != null && a == b && b == c) {
                return a;
            }
        }
        return null;
    }

    static boolean isDraw(PlayerSymbol[] board) {
        for (PlayerSymbol cell : board) {
            if (cell == null) {
                return false;
            }
        }
        return winner(board) == null;
    }
}
