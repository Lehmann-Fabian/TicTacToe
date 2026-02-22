package com.example.tictactoe.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameServiceTest {

    @Test
    void makeMoveAcceptsValidPlayerMove() {
        GameService service = new GameService();
        GameState game = service.createGame(Difficulty.HARD, PlayerSymbol.O);

        var view = service.makeMove(game.getId(), 4, PlayerSymbol.O);

        assertEquals(PlayerSymbol.O, view.board()[4]);
        assertEquals(PlayerSymbol.O, view.currentTurn());
    }

    @Test
    void makeMoveRejectsDifferentSymbolThanPlayer() {
        GameService service = new GameService();
        GameState game = service.createGame(Difficulty.MEDIUM, PlayerSymbol.O);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.makeMove(game.getId(), 0, PlayerSymbol.X));
        assertEquals("Du kannst nur mit deinem gewaehlten Symbol ziehen.", ex.getMessage());
    }

    @Test
    void createGameRejectsMissingValues() {
        GameService service = new GameService();

        IllegalArgumentException diffEx = assertThrows(IllegalArgumentException.class,
                () -> service.createGame(null, PlayerSymbol.X));
        assertEquals("Schwierigkeit fehlt.", diffEx.getMessage());

        IllegalArgumentException symbolEx = assertThrows(IllegalArgumentException.class,
                () -> service.createGame(Difficulty.EASY, null));
        assertEquals("Spielersymbol fehlt.", symbolEx.getMessage());
    }

    @Test
    void statisticsContainTotalsAndDifficultyBreakdown() {
        GameService service = new GameService();
        service.createGame(Difficulty.EASY, PlayerSymbol.X);
        GameState hardGame = service.createGame(Difficulty.HARD, PlayerSymbol.X);
        service.makeMove(hardGame.getId(), 0, PlayerSymbol.X);

        var stats = service.getStatistics();
        assertEquals(2, stats.totalGames());
        assertEquals(2, stats.inProgressGames());
        assertEquals(0, stats.completedGames());
        assertEquals(1, stats.byDifficulty().get("EASY").totalGames());
        assertEquals(1, stats.byDifficulty().get("HARD").totalGames());
    }
}
