package com.example.tictactoe.web;

import com.example.tictactoe.engine.GameService;
import com.example.tictactoe.web.dto.CreateGameRequest;
import com.example.tictactoe.web.dto.CreateGameResult;
import com.example.tictactoe.web.dto.GameStatisticsView;
import com.example.tictactoe.web.dto.GameView;
import com.example.tictactoe.web.dto.MoveRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@RestController
@RequestMapping("/api/games")
@RequiredArgsConstructor
public class GameApiController {
    private final GameService gameService;

    @PostMapping
    public CreateGameResult createGame(@RequestBody CreateGameRequest request) {
        return runSafely(() -> {
            var game = gameService.createGame(request.gameType(), request.difficulty(), request.playerSymbol());
            return new CreateGameResult(game.getId(), game.getGameType());
        });
    }

    @GetMapping("/stats")
    public GameStatisticsView getStats() {
        return gameService.getStatistics();
    }

    @GetMapping("/{gameId}")
    public GameView getGame(@PathVariable UUID gameId) {
        return runSafely(() -> gameService.getGame(gameId));
    }

    @PostMapping("/{gameId}/moves")
    public GameView makeMove(@PathVariable UUID gameId, @RequestBody MoveRequest request) {
        return runSafely(() -> gameService.makeMove(gameId, request.cellIndex(), request.symbol()));
    }

    @GetMapping(path = "/{gameId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter events(@PathVariable UUID gameId) {
        return runSafely(() -> gameService.registerEmitter(gameId));
    }

    private <T> T runSafely(UnsafeSupplier<T> supplier) {
        try {
            return supplier.get();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw new ResponseStatusException(BAD_REQUEST, ex.getMessage(), ex);
        }
    }

    @FunctionalInterface
    private interface UnsafeSupplier<T> {
        T get();
    }
}
