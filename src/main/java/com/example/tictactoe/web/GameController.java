package com.example.tictactoe.web;

import com.example.tictactoe.engine.Difficulty;
import com.example.tictactoe.engine.GameService;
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
            @RequestParam Difficulty difficulty,
            @RequestParam PlayerSymbol playerSymbol
    ) {
        var game = gameService.createGame(difficulty, playerSymbol);
        return "redirect:/game/tictactoe/" + game.getId() + "/";
    }

    @GetMapping({"/game/tictactoe/{gameId}", "/game/tictactoe/{gameId}/"})
    public String gamePage(@PathVariable String gameId) {
        UUID parsedId;
        try {
            parsedId = UUID.fromString(gameId);
        } catch (IllegalArgumentException ex) {
            return "redirect:/?error=invalid_game_id";
        }

        try {
            gameService.requireGame(parsedId);
            return "forward:/game.html";
        } catch (IllegalArgumentException ex) {
            return "redirect:/?error=game_not_found";
        }
    }
}
