package com.example.tictactoe.engine;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NimStateTest {

    @Test
    void takeCountFillsBoardSequentially() {
        NimState state = NimState.create(UUID.randomUUID(), Difficulty.EASY, PlayerSymbol.X);

        state.makeMove(3, PlayerSymbol.X);

        assertEquals(PlayerSymbol.X, state.getBoardCopy()[0]);
        assertEquals(PlayerSymbol.X, state.getBoardCopy()[1]);
        assertEquals(PlayerSymbol.X, state.getBoardCopy()[2]);
        assertEquals(7, state.getRemainingMatches());
    }

    @Test
    void rejectsTakeAboveRemaining() {
        NimState state = NimState.create(UUID.randomUUID(), Difficulty.EASY, PlayerSymbol.X);
        state.makeMove(3, PlayerSymbol.X);
        state.makeMove(3, PlayerSymbol.O);
        state.makeMove(3, PlayerSymbol.X);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> state.makeMove(2, PlayerSymbol.O));
        assertEquals("Not enough matches remaining.", ex.getMessage());
    }

    @Test
    void lastTakeWinsGame() {
        NimState state = NimState.create(UUID.randomUUID(), Difficulty.MEDIUM, PlayerSymbol.X);
        state.makeMove(3, PlayerSymbol.X);
        state.makeMove(3, PlayerSymbol.O);
        state.makeMove(3, PlayerSymbol.X);
        state.makeMove(1, PlayerSymbol.O);

        assertEquals(GameStatus.WIN_O, state.getStatus());
        assertEquals(WinnerType.BOT, state.getWinnerType());
    }
}
