package com.example.tictactoe.engine;

import java.time.Instant;
import java.util.UUID;

public interface PlayableGame {
    UUID getId();

    GameType getGameType();

    Difficulty getDifficulty();

    PlayerSymbol getPlayerSymbol();

    PlayerSymbol getCurrentTurn();

    GameStatus getStatus();

    PlayerSymbol[] getBoardCopy();

    int getRows();

    int getCols();

    Instant getCreatedAt();

    Instant getTurnStartedAt();

    Instant getFinishedAt();

    int getMoveCount();

    WinnerType getWinnerType();

    PlayerSymbol getBotSymbol();

    void makeMove(int moveIndex, PlayerSymbol symbol);
}

