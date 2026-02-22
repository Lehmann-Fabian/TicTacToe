package com.example.tictactoe.engine;

import com.example.tictactoe.engine.bot.BotStrategy;
import com.example.tictactoe.engine.bot.EasyRandomBot;
import com.example.tictactoe.engine.bot.HardBot;
import com.example.tictactoe.engine.bot.MediumBot;
import com.example.tictactoe.web.dto.DifficultyStatsView;
import com.example.tictactoe.web.dto.GameStatisticsView;
import com.example.tictactoe.web.dto.GameView;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class GameService {
    private static final long SSE_TIMEOUT_MS = 0L;

    private final Map<UUID, GameState> games = new ConcurrentHashMap<>();
    private final Map<UUID, List<SseEmitter>> emittersByGameId = new ConcurrentHashMap<>();
    private final Map<Difficulty, BotStrategy> botsByDifficulty = Map.of(
            Difficulty.EASY, new EasyRandomBot(),
            Difficulty.MEDIUM, new MediumBot(),
            Difficulty.HARD, new HardBot()
    );

    public GameState createGame(Difficulty difficulty, PlayerSymbol playerSymbol) {
        if (difficulty == null) {
            throw new IllegalArgumentException("Schwierigkeit fehlt.");
        }
        if (playerSymbol == null) {
            throw new IllegalArgumentException("Spielersymbol fehlt.");
        }
        UUID id = UUID.randomUUID();
        GameState game = new GameState(id, difficulty, playerSymbol);
        games.put(id, game);
        return game;
    }

    public GameState requireGame(UUID gameId) {
        GameState game = games.get(gameId);
        if (game == null) {
            throw new IllegalArgumentException("Spiel nicht gefunden: " + gameId);
        }
        return game;
    }

    public GameView getGame(UUID gameId) {
        return toView(requireGame(gameId));
    }

    public GameView makeMove(UUID gameId, int cellIndex, PlayerSymbol symbol) {
        if (symbol == null) {
            throw new IllegalArgumentException("Symbol fehlt.");
        }
        GameState game = requireGame(gameId);
        synchronized (game) {
            if (symbol != game.getPlayerSymbol()) {
                throw new IllegalStateException("Du kannst nur mit deinem gewaehlten Symbol ziehen.");
            }

            game.makeMove(cellIndex, symbol);
            maybeLetBotPlay(game);
        }

        GameView view = toView(game);
        broadcast(gameId, view);
        return view;
    }

    public SseEmitter registerEmitter(UUID gameId) {
        requireGame(gameId);
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        emittersByGameId.computeIfAbsent(gameId, ignored -> new CopyOnWriteArrayList<>()).add(emitter);

        emitter.onCompletion(() -> removeEmitter(gameId, emitter));
        emitter.onTimeout(() -> removeEmitter(gameId, emitter));
        emitter.onError(ex -> removeEmitter(gameId, emitter));

        send(emitter, toView(requireGame(gameId)));
        return emitter;
    }

    public GameStatisticsView getStatistics() {
        List<GameState> snapshot = new ArrayList<>(games.values());
        long total = snapshot.size();
        long inProgress = snapshot.stream().filter(g -> g.getStatus() == GameStatus.IN_PROGRESS).count();
        long completed = total - inProgress;
        long draws = snapshot.stream().filter(g -> g.getWinnerType() == WinnerType.DRAW).count();
        long playerWins = snapshot.stream().filter(g -> g.getWinnerType() == WinnerType.PLAYER).count();
        long botWins = snapshot.stream().filter(g -> g.getWinnerType() == WinnerType.BOT).count();

        double avgMoves = snapshot.stream()
                .filter(g -> g.getStatus() != GameStatus.IN_PROGRESS)
                .mapToInt(GameState::getMoveCount)
                .average()
                .orElse(0.0);

        double avgDurationSeconds = snapshot.stream()
                .filter(g -> g.getFinishedAt() != null)
                .mapToLong(g -> Duration.between(g.getCreatedAt(), g.getFinishedAt()).toSeconds())
                .average()
                .orElse(0.0);

        Map<String, DifficultyStatsView> byDifficulty = buildDifficultyStats(snapshot);
        List<GameStatisticsView.RecentGameView> recentCompleted = snapshot.stream()
                .filter(g -> g.getFinishedAt() != null)
                .sorted(Comparator.comparing(GameState::getFinishedAt).reversed())
                .limit(10)
                .map(g -> new GameStatisticsView.RecentGameView(
                        g.getId(),
                        g.getDifficulty().name(),
                        g.getWinnerType().name(),
                        g.getMoveCount(),
                        Duration.between(g.getCreatedAt(), g.getFinishedAt()).toSeconds()
                ))
                .toList();

        return new GameStatisticsView(
                total,
                inProgress,
                completed,
                playerWins,
                botWins,
                draws,
                round2(avgMoves),
                round2(avgDurationSeconds),
                byDifficulty,
                recentCompleted
        );
    }

    private Map<String, DifficultyStatsView> buildDifficultyStats(List<GameState> snapshot) {
        Map<Difficulty, DifficultyAccumulator> accumulators = new EnumMap<>(Difficulty.class);
        for (Difficulty difficulty : Difficulty.values()) {
            accumulators.put(difficulty, new DifficultyAccumulator());
        }

        for (GameState game : snapshot) {
            DifficultyAccumulator acc = accumulators.get(game.getDifficulty());
            acc.totalGames++;
            if (game.getStatus() == GameStatus.IN_PROGRESS) {
                acc.inProgressGames++;
                continue;
            }
            acc.completedGames++;
            if (game.getWinnerType() == WinnerType.PLAYER) {
                acc.playerWins++;
            } else if (game.getWinnerType() == WinnerType.BOT) {
                acc.botWins++;
            } else if (game.getWinnerType() == WinnerType.DRAW) {
                acc.draws++;
            }
        }

        Map<String, DifficultyStatsView> result = new ConcurrentHashMap<>();
        for (Difficulty difficulty : Difficulty.values()) {
            DifficultyAccumulator acc = accumulators.get(difficulty);
            result.put(difficulty.name(), new DifficultyStatsView(
                    acc.totalGames,
                    acc.inProgressGames,
                    acc.completedGames,
                    acc.playerWins,
                    acc.botWins,
                    acc.draws
            ));
        }
        return result;
    }

    private void maybeLetBotPlay(GameState game) {
        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            return;
        }
        if (game.getCurrentTurn() == game.getPlayerSymbol()) {
            return;
        }
        PlayerSymbol botSymbol = game.getBotSymbol();
        BotStrategy strategy = botsByDifficulty.get(game.getDifficulty());
        if (strategy == null) {
            throw new IllegalStateException("Keine Bot-Strategie fuer Schwierigkeit " + game.getDifficulty());
        }
        int botMove = strategy.chooseMove(game, botSymbol);
        game.makeMove(botMove, botSymbol);
    }

    private void removeEmitter(UUID gameId, SseEmitter emitter) {
        List<SseEmitter> emitters = emittersByGameId.get(gameId);
        if (emitters != null) {
            emitters.remove(emitter);
        }
    }

    private void broadcast(UUID gameId, GameView view) {
        List<SseEmitter> emitters = emittersByGameId.get(gameId);
        if (emitters == null) {
            return;
        }
        for (SseEmitter emitter : emitters) {
            send(emitter, view);
        }
    }

    private void send(SseEmitter emitter, GameView view) {
        try {
            emitter.send(SseEmitter.event().name("game-state").data(view));
        } catch (IOException ex) {
            emitter.complete();
        }
    }

    private GameView toView(GameState game) {
        return new GameView(
                game.getId(),
                game.getDifficulty(),
                game.getPlayerSymbol(),
                game.getCurrentTurn(),
                game.getStatus(),
                game.getBoardCopy(),
                game.getCreatedAt(),
                game.getTurnStartedAt()
        );
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static class DifficultyAccumulator {
        long totalGames;
        long inProgressGames;
        long completedGames;
        long playerWins;
        long botWins;
        long draws;
    }
}
