package com.example.tictactoe.engine;

import com.example.tictactoe.engine.bot.BotStrategy;
import com.example.tictactoe.engine.bot.EasyRandomBot;
import com.example.tictactoe.engine.bot.HardBot;
import com.example.tictactoe.engine.bot.MediumBot;
import com.example.tictactoe.engine.connect4bot.ConnectFourBotStrategy;
import com.example.tictactoe.engine.connect4bot.ConnectFourEasyBot;
import com.example.tictactoe.engine.connect4bot.ConnectFourHardBot;
import com.example.tictactoe.engine.connect4bot.ConnectFourMediumBot;
import com.example.tictactoe.engine.nimbot.NimBotStrategy;
import com.example.tictactoe.engine.nimbot.NimEasyBot;
import com.example.tictactoe.engine.nimbot.NimHardBot;
import com.example.tictactoe.engine.nimbot.NimMediumBot;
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

    private final Map<UUID, PlayableGame> games = new ConcurrentHashMap<>();
    private final Map<UUID, List<SseEmitter>> emittersByGameId = new ConcurrentHashMap<>();
    private final Map<Difficulty, BotStrategy> tttBotsByDifficulty = Map.of(
            Difficulty.EASY, new EasyRandomBot(),
            Difficulty.MEDIUM, new MediumBot(),
            Difficulty.HARD, new HardBot()
    );
    private final Map<Difficulty, ConnectFourBotStrategy> connect4BotsByDifficulty = Map.of(
            Difficulty.EASY, new ConnectFourEasyBot(),
            Difficulty.MEDIUM, new ConnectFourMediumBot(),
            Difficulty.HARD, new ConnectFourHardBot()
    );
    private final Map<Difficulty, NimBotStrategy> nimBotsByDifficulty = Map.of(
            Difficulty.EASY, new NimEasyBot(),
            Difficulty.MEDIUM, new NimMediumBot(),
            Difficulty.HARD, new NimHardBot()
    );

    public PlayableGame createGame(Difficulty difficulty, PlayerSymbol playerSymbol) {
        return createGame(GameType.TICTACTOE, difficulty, playerSymbol);
    }

    public PlayableGame createGame(GameType gameType, Difficulty difficulty, PlayerSymbol playerSymbol) {
        if (difficulty == null) {
            throw new IllegalArgumentException("Difficulty is required.");
        }
        if (playerSymbol == null) {
            throw new IllegalArgumentException("Player symbol is required.");
        }

        GameType resolvedType = gameType == null ? GameType.TICTACTOE : gameType;
        UUID id = UUID.randomUUID();
        PlayableGame game = createByType(resolvedType, id, difficulty, playerSymbol);
        games.put(id, game);
        return game;
    }

    public PlayableGame requireGame(UUID gameId) {
        PlayableGame game = games.get(gameId);
        if (game == null) {
            throw new IllegalArgumentException("Game not found: " + gameId);
        }
        return game;
    }

    public PlayableGame requireGame(UUID gameId, GameType expectedType) {
        PlayableGame game = requireGame(gameId);
        if (game.getGameType() != expectedType) {
            throw new IllegalArgumentException("Game type does not match requested path.");
        }
        return game;
    }

    public GameView getGame(UUID gameId) {
        return toView(requireGame(gameId));
    }

    public GameView makeMove(UUID gameId, int moveIndex, PlayerSymbol symbol) {
        if (symbol == null) {
            throw new IllegalArgumentException("Symbol is required.");
        }
        PlayableGame game = requireGame(gameId);
        synchronized (game) {
            if (symbol != game.getPlayerSymbol()) {
                throw new IllegalStateException("You can only play with your selected symbol.");
            }

            game.makeMove(moveIndex, symbol);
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
        List<PlayableGame> snapshot = new ArrayList<>(games.values());
        long total = snapshot.size();
        long inProgress = snapshot.stream().filter(g -> g.getStatus() == GameStatus.IN_PROGRESS).count();
        long completed = total - inProgress;
        long draws = snapshot.stream().filter(g -> g.getWinnerType() == WinnerType.DRAW).count();
        long playerWins = snapshot.stream().filter(g -> g.getWinnerType() == WinnerType.PLAYER).count();
        long botWins = snapshot.stream().filter(g -> g.getWinnerType() == WinnerType.BOT).count();

        double avgMoves = snapshot.stream()
                .filter(g -> g.getStatus() != GameStatus.IN_PROGRESS)
                .mapToInt(PlayableGame::getMoveCount)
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
                .sorted(Comparator.comparing(PlayableGame::getFinishedAt).reversed())
                .limit(10)
                .map(g -> new GameStatisticsView.RecentGameView(
                        g.getGameType().name(),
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

    private PlayableGame createByType(GameType gameType, UUID id, Difficulty difficulty, PlayerSymbol playerSymbol) {
        if (gameType == GameType.TICTACTOE) {
            return GameState.create(id, difficulty, playerSymbol);
        }
        if (gameType == GameType.CONNECT4) {
            return ConnectFourState.create(id, difficulty, playerSymbol);
        }
        if (gameType == GameType.NIM) {
            return NimState.create(id, difficulty, playerSymbol);
        }
        throw new IllegalArgumentException("Unknown game type: " + gameType);
    }

    private Map<String, DifficultyStatsView> buildDifficultyStats(List<PlayableGame> snapshot) {
        Map<Difficulty, DifficultyAccumulator> accumulators = new EnumMap<>(Difficulty.class);
        for (Difficulty difficulty : Difficulty.values()) {
            accumulators.put(difficulty, new DifficultyAccumulator());
        }

        for (PlayableGame game : snapshot) {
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

    private void maybeLetBotPlay(PlayableGame game) {
        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            return;
        }
        if (game.getCurrentTurn() == game.getPlayerSymbol()) {
            return;
        }

        PlayerSymbol botSymbol = game.getBotSymbol();
        if (game.getGameType() == GameType.TICTACTOE) {
            playTicTacToeBot((GameState) game, botSymbol);
            return;
        }
        if (game.getGameType() == GameType.CONNECT4) {
            playConnect4Bot((ConnectFourState) game, botSymbol);
            return;
        }
        if (game.getGameType() == GameType.NIM) {
            playNimBot((NimState) game, botSymbol);
            return;
        }
        throw new IllegalStateException("Unsupported game type for bot.");
    }

    private void playTicTacToeBot(GameState game, PlayerSymbol botSymbol) {
        BotStrategy strategy = tttBotsByDifficulty.get(game.getDifficulty());
        if (strategy == null) {
            throw new IllegalStateException("No bot strategy configured for difficulty " + game.getDifficulty());
        }
        int move = strategy.chooseMove(game, botSymbol);
        game.makeMove(move, botSymbol);
    }

    private void playConnect4Bot(ConnectFourState game, PlayerSymbol botSymbol) {
        ConnectFourBotStrategy strategy = connect4BotsByDifficulty.get(game.getDifficulty());
        if (strategy == null) {
            throw new IllegalStateException("No bot strategy configured for difficulty " + game.getDifficulty());
        }
        int column = strategy.chooseColumn(game, botSymbol);
        game.makeMove(column, botSymbol);
    }

    private void playNimBot(NimState game, PlayerSymbol botSymbol) {
        NimBotStrategy strategy = nimBotsByDifficulty.get(game.getDifficulty());
        if (strategy == null) {
            throw new IllegalStateException("No bot strategy configured for difficulty " + game.getDifficulty());
        }
        int take = strategy.chooseTakeCount(game, botSymbol);
        game.makeMove(take, botSymbol);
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

    private GameView toView(PlayableGame game) {
        return new GameView(
                game.getId(),
                game.getGameType(),
                game.getDifficulty(),
                game.getPlayerSymbol(),
                game.getCurrentTurn(),
                game.getStatus(),
                game.getBoardCopy(),
                game.getRows(),
                game.getCols(),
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
