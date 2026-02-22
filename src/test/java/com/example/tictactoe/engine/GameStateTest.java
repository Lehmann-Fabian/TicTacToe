package com.example.tictactoe.engine;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameStateTest {

    @Test
    void playerStartsFirstWithSelectedSymbol() {
        GameState state = GameState.create(UUID.randomUUID(), Difficulty.MEDIUM, PlayerSymbol.O);
        assertEquals(PlayerSymbol.O, state.getCurrentTurn());
    }

    @Test
    void validMoveUpdatesBoardAndTurn() {
        GameState state = GameState.create(UUID.randomUUID(), Difficulty.EASY, PlayerSymbol.X);
        Instant previousTurnStart = state.getTurnStartedAt();

        state.makeMove(0, PlayerSymbol.X);

        assertEquals(PlayerSymbol.X, state.getBoardCopy()[0]);
        assertEquals(PlayerSymbol.O, state.getCurrentTurn());
        assertEquals(GameStatus.IN_PROGRESS, state.getStatus());
        assertTrue(!state.getTurnStartedAt().isBefore(previousTurnStart));
    }

    @Test
    void invalidMoveRejectedWhenWrongTurn() {
        GameState state = GameState.create(UUID.randomUUID(), Difficulty.EASY, PlayerSymbol.X);
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> state.makeMove(0, PlayerSymbol.O));
        assertEquals("It is not this player's turn.", ex.getMessage());
    }

    @Test
    void invalidMoveRejectedWhenCellAlreadyOccupied() {
        GameState state = GameState.create(UUID.randomUUID(), Difficulty.EASY, PlayerSymbol.X);
        state.makeMove(0, PlayerSymbol.X);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> state.makeMove(0, PlayerSymbol.O));
        assertEquals("Cell is already occupied.", ex.getMessage());
    }

    @Test
    void detectsWinnerAndStopsGame() {
        GameState state = GameState.create(UUID.randomUUID(), Difficulty.EASY, PlayerSymbol.X);
        state.makeMove(0, PlayerSymbol.X);
        state.makeMove(3, PlayerSymbol.O);
        state.makeMove(1, PlayerSymbol.X);
        state.makeMove(4, PlayerSymbol.O);
        state.makeMove(2, PlayerSymbol.X);

        assertEquals(GameStatus.WIN_X, state.getStatus());
        assertEquals(PlayerSymbol.X, state.getBoardCopy()[2]);
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> state.makeMove(5, PlayerSymbol.O));
        assertEquals("Game is already finished.", ex.getMessage());
    }
}
