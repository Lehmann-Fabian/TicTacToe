package com.example.tictactoe.engine;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ConnectFourState implements PlayableGame {
    public static final int ROWS = 7;
    public static final int COLS = 7;

    private final UUID id;
    private final Difficulty difficulty;
    private final PlayerSymbol playerSymbol;
    @Getter(AccessLevel.NONE)
    private final PlayerSymbol[] board;
    private PlayerSymbol currentTurn;
    private GameStatus status;
    private Instant createdAt;
    private Instant turnStartedAt;
    private Instant finishedAt;

    public static ConnectFourState create(UUID id, Difficulty difficulty, PlayerSymbol playerSymbol) {
        Instant now = Instant.now();
        ConnectFourState state = new ConnectFourState(id, difficulty, playerSymbol, new PlayerSymbol[ROWS * COLS]);
        state.currentTurn = playerSymbol;
        state.status = GameStatus.IN_PROGRESS;
        state.createdAt = now;
        state.turnStartedAt = now;
        state.finishedAt = null;
        return state;
    }

    @Override
    public GameType getGameType() {
        return GameType.CONNECT4;
    }

    @Override
    public int getRows() {
        return ROWS;
    }

    @Override
    public int getCols() {
        return COLS;
    }

    @Override
    public PlayerSymbol[] getBoardCopy() {
        return Arrays.copyOf(board, board.length);
    }

    @Override
    public PlayerSymbol getBotSymbol() {
        return playerSymbol.other();
    }

    @Override
    public int getMoveCount() {
        int count = 0;
        for (PlayerSymbol cell : board) {
            if (cell != null) {
                count++;
            }
        }
        return count;
    }

    @Override
    public WinnerType getWinnerType() {
        if (status == GameStatus.DRAW) {
            return WinnerType.DRAW;
        }
        if (status == GameStatus.WIN_X) {
            return playerSymbol == PlayerSymbol.X ? WinnerType.PLAYER : WinnerType.BOT;
        }
        if (status == GameStatus.WIN_O) {
            return playerSymbol == PlayerSymbol.O ? WinnerType.PLAYER : WinnerType.BOT;
        }
        return WinnerType.NONE;
    }

    @Override
    public void makeMove(int column, PlayerSymbol symbol) {
        if (status != GameStatus.IN_PROGRESS) {
            throw new IllegalStateException("Game is already finished.");
        }
        if (column < 0 || column >= COLS) {
            throw new IllegalArgumentException("Column must be between 0 and 6.");
        }
        if (symbol != currentTurn) {
            throw new IllegalStateException("It is not this player's turn.");
        }

        int targetRow = findDropRow(column);
        if (targetRow < 0) {
            throw new IllegalStateException("Column is full.");
        }

        board[index(targetRow, column)] = symbol;
        status = calculateStatus(targetRow, column, symbol);
        if (status == GameStatus.IN_PROGRESS) {
            currentTurn = currentTurn.other();
            turnStartedAt = Instant.now();
        } else {
            finishedAt = Instant.now();
        }
    }

    private int findDropRow(int column) {
        for (int row = ROWS - 1; row >= 0; row--) {
            if (board[index(row, column)] == null) {
                return row;
            }
        }
        return -1;
    }

    private GameStatus calculateStatus(int row, int col, PlayerSymbol symbol) {
        int[][] directions = new int[][]{
                {1, 0},
                {0, 1},
                {1, 1},
                {1, -1}
        };

        for (int[] dir : directions) {
            int count = 1;
            count += countDirection(row, col, dir[0], dir[1], symbol);
            count += countDirection(row, col, -dir[0], -dir[1], symbol);
            if (count >= 4) {
                return symbol == PlayerSymbol.X ? GameStatus.WIN_X : GameStatus.WIN_O;
            }
        }

        for (PlayerSymbol cell : board) {
            if (cell == null) {
                return GameStatus.IN_PROGRESS;
            }
        }
        return GameStatus.DRAW;
    }

    private int countDirection(int row, int col, int dr, int dc, PlayerSymbol symbol) {
        int count = 0;
        int r = row + dr;
        int c = col + dc;
        while (r >= 0 && r < ROWS && c >= 0 && c < COLS && board[index(r, c)] == symbol) {
            count++;
            r += dr;
            c += dc;
        }
        return count;
    }

    private int index(int row, int col) {
        return row * COLS + col;
    }
}
