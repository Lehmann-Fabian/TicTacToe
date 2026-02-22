package com.example.tictactoe.engine;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class GameState implements PlayableGame {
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

    public static GameState create(UUID id, Difficulty difficulty, PlayerSymbol playerSymbol) {
        Instant now = Instant.now();
        GameState state = new GameState(id, difficulty, playerSymbol, new PlayerSymbol[9]);
        state.currentTurn = playerSymbol;
        state.status = GameStatus.IN_PROGRESS;
        state.createdAt = now;
        state.turnStartedAt = now;
        state.finishedAt = null;
        return state;
    }

    @Override
    public GameType getGameType() {
        return GameType.TICTACTOE;
    }

    @Override
    public int getRows() {
        return 3;
    }

    @Override
    public int getCols() {
        return 3;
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
            throw new IllegalStateException("Game is already finished.");
        }
        if (cellIndex < 0 || cellIndex > 8) {
            throw new IllegalArgumentException("Cell index must be between 0 and 8.");
        }
        if (symbol != currentTurn) {
            throw new IllegalStateException("It is not this player's turn.");
        }
        if (board[cellIndex] != null) {
            throw new IllegalStateException("Cell is already occupied.");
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
