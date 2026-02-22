package com.example.tictactoe.engine;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class NimState implements PlayableGame {
    public static final int INITIAL_MATCHES = 10;
    public static final int MAX_TAKE = 3;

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
    private int turnCount;

    public static NimState create(UUID id, Difficulty difficulty, PlayerSymbol playerSymbol) {
        Instant now = Instant.now();
        NimState state = new NimState(id, difficulty, playerSymbol, new PlayerSymbol[INITIAL_MATCHES]);
        state.currentTurn = playerSymbol;
        state.status = GameStatus.IN_PROGRESS;
        state.createdAt = now;
        state.turnStartedAt = now;
        state.finishedAt = null;
        state.turnCount = 0;
        return state;
    }

    @Override
    public GameType getGameType() {
        return GameType.NIM;
    }

    @Override
    public int getRows() {
        return 1;
    }

    @Override
    public int getCols() {
        return INITIAL_MATCHES;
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
        return turnCount;
    }

    @Override
    public WinnerType getWinnerType() {
        if (status == GameStatus.WIN_X) {
            return playerSymbol == PlayerSymbol.X ? WinnerType.PLAYER : WinnerType.BOT;
        }
        if (status == GameStatus.WIN_O) {
            return playerSymbol == PlayerSymbol.O ? WinnerType.PLAYER : WinnerType.BOT;
        }
        return WinnerType.NONE;
    }

    @Override
    public void makeMove(int takeCount, PlayerSymbol symbol) {
        if (status != GameStatus.IN_PROGRESS) {
            throw new IllegalStateException("Game is already finished.");
        }
        if (takeCount < 1 || takeCount > MAX_TAKE) {
            throw new IllegalArgumentException("Take count must be between 1 and 3.");
        }
        if (symbol != currentTurn) {
            throw new IllegalStateException("It is not this player's turn.");
        }

        int alreadyTaken = countTaken();
        int remaining = INITIAL_MATCHES - alreadyTaken;
        if (takeCount > remaining) {
            throw new IllegalStateException("Not enough matches remaining.");
        }

        for (int i = 0; i < takeCount; i++) {
            board[alreadyTaken + i] = symbol;
        }
        turnCount++;

        if (alreadyTaken + takeCount >= INITIAL_MATCHES) {
            status = symbol == PlayerSymbol.X ? GameStatus.WIN_X : GameStatus.WIN_O;
            finishedAt = Instant.now();
            return;
        }

        currentTurn = currentTurn.other();
        turnStartedAt = Instant.now();
    }

    public int getRemainingMatches() {
        return INITIAL_MATCHES - countTaken();
    }

    private int countTaken() {
        int taken = 0;
        for (PlayerSymbol value : board) {
            if (value != null) {
                taken++;
            }
        }
        return taken;
    }
}
