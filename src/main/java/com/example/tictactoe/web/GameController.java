package com.example.tictactoe.web;

import com.example.tictactoe.engine.Difficulty;
import com.example.tictactoe.engine.GameService;
import com.example.tictactoe.engine.GameType;
import com.example.tictactoe.engine.PlayerSymbol;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class GameController {
    private final GameService gameService;

    @PostMapping("/game/start")
    public String startGame(
            @RequestParam(defaultValue = "TICTACTOE") GameType gameType,
            @RequestParam Difficulty difficulty,
            @RequestParam PlayerSymbol playerSymbol
    ) {
        var game = gameService.createGame(gameType, difficulty, playerSymbol);
        String path = resolvePath(game.getGameType());
        return "redirect:/game/" + path + "/" + game.getId() + "/";
    }

    @GetMapping({"/game/tictactoe/{gameId}", "/game/tictactoe/{gameId}/"})
    public String ticTacToePage(@PathVariable String gameId) {
        return gamePage(gameId, GameType.TICTACTOE, "/game.html");
    }

    @GetMapping({"/game/connect4/{gameId}", "/game/connect4/{gameId}/"})
    public String connect4Page(@PathVariable String gameId) {
        return gamePage(gameId, GameType.CONNECT4, "/connect4.html");
    }

    @GetMapping({"/game/nim/{gameId}", "/game/nim/{gameId}/"})
    public String nimPage(@PathVariable String gameId) {
        return gamePage(gameId, GameType.NIM, "/nim.html");
    }

    private String resolvePath(GameType gameType) {
        if (gameType == GameType.CONNECT4) {
            return "connect4";
        }
        if (gameType == GameType.NIM) {
            return "nim";
        }
        return "tictactoe";
    }

    private String gamePage(String gameId, GameType expectedType, String forwardPage) {
        UUID parsedId;
        try {
            parsedId = UUID.fromString(gameId);
        } catch (IllegalArgumentException ex) {
            return "redirect:/?error=invalid_game_id";
        }

        try {
            gameService.requireGame(parsedId, expectedType);
            return "forward:" + forwardPage;
        } catch (IllegalArgumentException ex) {
            return "redirect:/?error=game_not_found";
        }
    }
}
