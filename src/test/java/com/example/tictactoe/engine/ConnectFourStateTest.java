package com.example.tictactoe.engine;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConnectFourStateTest {

    @Test
    void dropsCoinToBottomRow() {
        ConnectFourState state = ConnectFourState.create(UUID.randomUUID(), Difficulty.EASY, PlayerSymbol.X);

        state.makeMove(2, PlayerSymbol.X);

        int bottomIndex = (ConnectFourState.ROWS - 1) * ConnectFourState.COLS + 2;
        assertEquals(PlayerSymbol.X, state.getBoardCopy()[bottomIndex]);
    }

    @Test
    void rejectsMoveIntoFullColumn() {
        ConnectFourState state = ConnectFourState.create(UUID.randomUUID(), Difficulty.EASY, PlayerSymbol.X);
        for (int i = 0; i < ConnectFourState.ROWS; i++) {
            state.makeMove(0, state.getCurrentTurn());
        }

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> state.makeMove(0, state.getCurrentTurn()));
        assertEquals("Column is full.", ex.getMessage());
    }

    @Test
    void detectsHorizontalWinner() {
        ConnectFourState state = ConnectFourState.create(UUID.randomUUID(), Difficulty.MEDIUM, PlayerSymbol.X);
        state.makeMove(0, PlayerSymbol.X);
        state.makeMove(0, PlayerSymbol.O);
        state.makeMove(1, PlayerSymbol.X);
        state.makeMove(1, PlayerSymbol.O);
        state.makeMove(2, PlayerSymbol.X);
        state.makeMove(2, PlayerSymbol.O);
        state.makeMove(3, PlayerSymbol.X);

        assertEquals(GameStatus.WIN_X, state.getStatus());
    }
}
