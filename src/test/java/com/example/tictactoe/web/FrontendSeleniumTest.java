package com.example.tictactoe.web;

import com.example.tictactoe.engine.Difficulty;
import com.example.tictactoe.engine.GameType;
import com.example.tictactoe.engine.GameService;
import com.example.tictactoe.engine.PlayerSymbol;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.htmlunit.HtmlUnitDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FrontendSeleniumTest {

    @LocalServerPort
    private int port;

    @Autowired
    private GameService gameService;

    private WebDriver driver;

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    void gamePageLoadsByPathAndHomeLinkNavigatesToStart() {
        UUID gameId = gameService.createGame(Difficulty.EASY, PlayerSymbol.X).getId();
        driver = new HtmlUnitDriver(true);

        driver.get(gameUrl(gameId));
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        wait.until(d -> !"-".equals(d.findElement(By.id("difficultyText")).getText()));
        String diffText = driver.findElement(By.id("difficultyText")).getText();
        assertTrue("Easy".equals(diffText) || "Leicht".equals(diffText));

        driver.findElement(By.id("homeLink")).click();
        wait.until(d -> d.getCurrentUrl().endsWith("/"));
        assertTrue(driver.getCurrentUrl().endsWith("/"));
    }

    @Test
    void extractErrorMessageDoesNotConsumeBodyTwice() {
        UUID gameId = gameService.createGame(Difficulty.MEDIUM, PlayerSymbol.X).getId();
        driver = new HtmlUnitDriver(true);
        driver.get(gameUrl(gameId));

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        wait.until(d -> (Boolean) ((JavascriptExecutor) d)
                .executeScript("return !!(window.tictactoeTestHooks && window.tictactoeTestHooks.extractErrorMessage);"));

        Object result = ((JavascriptExecutor) driver).executeAsyncScript(
                "var done = arguments[arguments.length - 1];" +
                        "var mockResponse = {" +
                        "  headers: { get: function() { return 'application/json'; } }," +
                        "  json: function() { return Promise.resolve({}); }," +
                        "  text: function() { return Promise.reject(new TypeError('Body has already been consumed.')); }" +
                        "};" +
                        "window.tictactoeTestHooks.extractErrorMessage(mockResponse)" +
                        "  .then(function(value) { done('OK:' + value); })" +
                        "  .catch(function(error) { done('ERR:' + error.message); });"
        );

        String text = String.valueOf(result);
        assertTrue(text.startsWith("OK:"), "Expected no body-consumed error, got: " + text);
    }

    @Test
    void connect4PageLoadsByPath() {
        UUID gameId = gameService.createGame(GameType.CONNECT4, Difficulty.EASY, PlayerSymbol.X).getId();
        driver = new HtmlUnitDriver(true);

        driver.get(connect4Url(gameId));
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        wait.until(d -> !"-".equals(d.findElement(By.id("difficultyText")).getText()));

        assertTrue(driver.findElement(By.id("playerSymbolText")).getText().equals("X"));
    }

    @Test
    void nimPageLoadsByPath() {
        UUID gameId = gameService.createGame(GameType.NIM, Difficulty.EASY, PlayerSymbol.X).getId();
        driver = new HtmlUnitDriver(true);

        driver.get(nimUrl(gameId));
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        wait.until(d -> !"-".equals(d.findElement(By.id("difficultyText")).getText()));

        assertTrue(driver.findElement(By.id("remainingText")).getText().equals("10"));
    }

    private String gameUrl(UUID gameId) {
        return "http://localhost:" + port + "/game/tictactoe/" + gameId + "/";
    }

    private String connect4Url(UUID gameId) {
        return "http://localhost:" + port + "/game/connect4/" + gameId + "/";
    }

    private String nimUrl(UUID gameId) {
        return "http://localhost:" + port + "/game/nim/" + gameId + "/";
    }
}
