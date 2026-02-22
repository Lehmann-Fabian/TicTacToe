package com.example.tictactoe.engine;

import lombok.AccessLevel;
import lombok.Getter;

import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;

@Getter
public class GameState {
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

    public GameState(UUID id, Difficulty difficulty, PlayerSymbol playerSymbol) {
        this.id = id;
        this.difficulty = difficulty;
        this.playerSymbol = playerSymbol;
        this.board = new PlayerSymbol[9];
        this.currentTurn = playerSymbol;
        this.status = GameStatus.IN_PROGRESS;
        this.createdAt = Instant.now();
        this.turnStartedAt = this.createdAt;
        this.finishedAt = null;
    }

    public PlayerSymbol[] getBoardCopy() {
        return Arrays.copyOf(board, board.length);
    }

    public PlayerSymbol getBotSymbol() {
        return playerSymbol.other();
    }

    public int getMoveCount() {
        int count = 0;
        for (PlayerSymbol cell : board) {
            if (cell != null) {
                count++;
            }
        }
        return count;
    }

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

    public void makeMove(int cellIndex, PlayerSymbol symbol) {
        if (status != GameStatus.IN_PROGRESS) {
            throw new IllegalStateException("Spiel ist bereits beendet.");
        }
        if (cellIndex < 0 || cellIndex > 8) {
            throw new IllegalArgumentException("Feldindex muss zwischen 0 und 8 liegen.");
        }
        if (symbol != currentTurn) {
            throw new IllegalStateException("Nicht dieser Spieler ist am Zug.");
        }
        if (board[cellIndex] != null) {
            throw new IllegalStateException("Das Feld ist bereits belegt.");
        }

        board[cellIndex] = symbol;
        status = calculateStatus();
        if (status == GameStatus.IN_PROGRESS) {
            currentTurn = currentTurn.other();
            turnStartedAt = Instant.now();
        } else {
            finishedAt = Instant.now();
        }
    }

    private GameStatus calculateStatus() {
        int[][] lines = new int[][]{
                {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
                {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
                {0, 4, 8}, {2, 4, 6}
        };

        for (int[] line : lines) {
            PlayerSymbol a = board[line[0]];
            PlayerSymbol b = board[line[1]];
            PlayerSymbol c = board[line[2]];
            if (a != null && a == b && b == c) {
                return a == PlayerSymbol.X ? GameStatus.WIN_X : GameStatus.WIN_O;
            }
        }

        for (PlayerSymbol cell : board) {
            if (cell == null) {
                return GameStatus.IN_PROGRESS;
            }
        }
        return GameStatus.DRAW;
    }
}
