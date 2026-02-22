package com.example.tictactoe.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameServiceTest {

    @Test
    void makeMoveAcceptsValidPlayerMove() {
        GameService service = new GameService();
        PlayableGame game = service.createGame(Difficulty.HARD, PlayerSymbol.O);

        var view = service.makeMove(game.getId(), 4, PlayerSymbol.O);

        assertEquals(PlayerSymbol.O, view.board()[4]);
        assertEquals(PlayerSymbol.O, view.currentTurn());
    }

    @Test
    void makeMoveRejectsDifferentSymbolThanPlayer() {
        GameService service = new GameService();
        PlayableGame game = service.createGame(Difficulty.MEDIUM, PlayerSymbol.O);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.makeMove(game.getId(), 0, PlayerSymbol.X));
        assertEquals("You can only play with your selected symbol.", ex.getMessage());
    }

    @Test
    void createGameRejectsMissingValues() {
        GameService service = new GameService();

        IllegalArgumentException diffEx = assertThrows(IllegalArgumentException.class,
                () -> service.createGame(null, PlayerSymbol.X));
        assertEquals("Difficulty is required.", diffEx.getMessage());

        IllegalArgumentException symbolEx = assertThrows(IllegalArgumentException.class,
                () -> service.createGame(Difficulty.EASY, null));
        assertEquals("Player symbol is required.", symbolEx.getMessage());
    }

    @Test
    void statisticsContainTotalsAndDifficultyBreakdown() {
        GameService service = new GameService();
        service.createGame(Difficulty.EASY, PlayerSymbol.X);
        PlayableGame hardGame = service.createGame(Difficulty.HARD, PlayerSymbol.X);
        service.makeMove(hardGame.getId(), 0, PlayerSymbol.X);

        var stats = service.getStatistics();
        assertEquals(2, stats.totalGames());
        assertEquals(2, stats.inProgressGames());
        assertEquals(0, stats.completedGames());
        assertEquals(1, stats.byDifficulty().get("EASY").totalGames());
        assertEquals(1, stats.byDifficulty().get("HARD").totalGames());
    }

    @Test
    void createConnectFourGameAndAcceptColumnMove() {
        GameService service = new GameService();
        PlayableGame game = service.createGame(GameType.CONNECT4, Difficulty.MEDIUM, PlayerSymbol.X);

        var view = service.makeMove(game.getId(), 3, PlayerSymbol.X);

        assertEquals(GameType.CONNECT4, view.gameType());
        assertEquals(7, view.rows());
        assertEquals(7, view.cols());
        assertEquals(PlayerSymbol.X, view.board()[45]);
    }

    @Test
    void createNimGameAndAcceptTakeMove() {
        GameService service = new GameService();
        PlayableGame game = service.createGame(GameType.NIM, Difficulty.EASY, PlayerSymbol.X);

        var view = service.makeMove(game.getId(), 2, PlayerSymbol.X);

        assertEquals(GameType.NIM, view.gameType());
        assertEquals(1, view.rows());
        assertEquals(10, view.cols());
        assertEquals(PlayerSymbol.X, view.board()[0]);
        assertEquals(PlayerSymbol.X, view.board()[1]);
    }
}
