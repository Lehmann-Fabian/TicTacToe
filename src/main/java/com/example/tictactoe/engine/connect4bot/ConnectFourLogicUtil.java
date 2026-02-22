package com.example.tictactoe.engine.connect4bot;

import com.example.tictactoe.engine.ConnectFourState;
import com.example.tictactoe.engine.PlayerSymbol;

import java.util.ArrayList;
import java.util.List;

final class ConnectFourLogicUtil {
    private ConnectFourLogicUtil() {
    }

    static List<Integer> availableColumns(PlayerSymbol[] board) {
        List<Integer> moves = new ArrayList<>();
        for (int col = 0; col < ConnectFourState.COLS; col++) {
            if (board[index(0, col)] == null) {
                moves.add(col);
            }
        }
        return moves;
    }

    static int findDropRow(PlayerSymbol[] board, int col) {
        for (int row = ConnectFourState.ROWS - 1; row >= 0; row--) {
            if (board[index(row, col)] == null) {
                return row;
            }
        }
        return -1;
    }

    static boolean hasWinner(PlayerSymbol[] board, PlayerSymbol symbol) {
        for (int row = 0; row < ConnectFourState.ROWS; row++) {
            for (int col = 0; col < ConnectFourState.COLS; col++) {
                if (board[index(row, col)] != symbol) {
                    continue;
                }
                if (count(board, row, col, 1, 0, symbol) >= 4) return true;
                if (count(board, row, col, 0, 1, symbol) >= 4) return true;
                if (count(board, row, col, 1, 1, symbol) >= 4) return true;
                if (count(board, row, col, 1, -1, symbol) >= 4) return true;
            }
        }
        return false;
    }

    static boolean isDraw(PlayerSymbol[] board) {
        for (PlayerSymbol cell : board) {
            if (cell == null) {
                return false;
            }
        }
        return true;
    }

    static int evaluateBoard(PlayerSymbol[] board, PlayerSymbol botSymbol) {
        PlayerSymbol playerSymbol = botSymbol.other();
        int score = 0;

        int center = ConnectFourState.COLS / 2;
        for (int row = 0; row < ConnectFourState.ROWS; row++) {
            PlayerSymbol cell = board[index(row, center)];
            if (cell == botSymbol) {
                score += 4;
            } else if (cell == playerSymbol) {
                score -= 4;
            }
        }

        for (int row = 0; row < ConnectFourState.ROWS; row++) {
            for (int col = 0; col < ConnectFourState.COLS; col++) {
                score += scoreWindow(board, row, col, 1, 0, botSymbol);
                score += scoreWindow(board, row, col, 0, 1, botSymbol);
                score += scoreWindow(board, row, col, 1, 1, botSymbol);
                score += scoreWindow(board, row, col, 1, -1, botSymbol);
            }
        }
        return score;
    }

    private static int scoreWindow(PlayerSymbol[] board, int row, int col, int dr, int dc, PlayerSymbol botSymbol) {
        int endRow = row + (3 * dr);
        int endCol = col + (3 * dc);
        if (endRow < 0 || endRow >= ConnectFourState.ROWS || endCol < 0 || endCol >= ConnectFourState.COLS) {
            return 0;
        }

        int botCount = 0;
        int oppCount = 0;
        int emptyCount = 0;
        PlayerSymbol opp = botSymbol.other();
        for (int i = 0; i < 4; i++) {
            PlayerSymbol cell = board[index(row + i * dr, col + i * dc)];
            if (cell == botSymbol) {
                botCount++;
            } else if (cell == opp) {
                oppCount++;
            } else {
                emptyCount++;
            }
        }

        if (botCount == 4) return 100_000;
        if (oppCount == 4) return -100_000;
        if (botCount == 3 && emptyCount == 1) return 120;
        if (botCount == 2 && emptyCount == 2) return 20;
        if (oppCount == 3 && emptyCount == 1) return -140;
        if (oppCount == 2 && emptyCount == 2) return -20;
        return 0;
    }

    private static int count(PlayerSymbol[] board, int row, int col, int dr, int dc, PlayerSymbol symbol) {
        int count = 0;
        int r = row;
        int c = col;
        while (r >= 0 && r < ConnectFourState.ROWS && c >= 0 && c < ConnectFourState.COLS
                && board[index(r, c)] == symbol) {
            count++;
            r += dr;
            c += dc;
        }
        return count;
    }

    static int index(int row, int col) {
        return row * ConnectFourState.COLS + col;
    }
}

