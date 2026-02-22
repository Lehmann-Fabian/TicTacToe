(function () {
    var startForm = document.getElementById("startForm");
    var startErrorText = document.getElementById("startErrorText");
    var difficultyStatsBody = document.getElementById("difficultyStatsBody");
    var recentGamesBody = document.getElementById("recentGamesBody");
    var globalErrorBanner = document.getElementById("globalErrorBanner");
    var globalErrorText = document.getElementById("globalErrorText");

    AppCommon.boot(function () {
        renderDifficultyOptions();
        renderEmptyRecentGames();
        showErrorFromUrl();
        loadStats();
    }).then(function () {
        setInterval(loadStats, 4000);
    });

    startForm.addEventListener("submit", function (event) {
        event.preventDefault();
        startErrorText.textContent = "";

        var payload = {
            difficulty: document.getElementById("difficulty").value,
            playerSymbol: document.getElementById("playerSymbol").value
        };

        fetch("/api/games", {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify(payload)
        })
            .then(function (response) {
                if (!response.ok) {
                    return AppCommon.parseErrorMessage(response, AppCommon.t("start_failed"))
                        .then(function (message) {
                            throw new Error(message);
                        });
                }
                return response.json();
            })
            .then(function (result) {
                if (!result.gameId) {
                    throw new Error(AppCommon.t("missing_game_id"));
                }
                window.location.href = "/game/tictactoe/" + encodeURIComponent(result.gameId) + "/";
            })
            .catch(function (err) {
                startErrorText.textContent = err.message;
            });
    });

    function loadStats() {
        fetch("/api/games/stats")
            .then(function (response) {
                if (!response.ok) {
                    throw new Error(AppCommon.t("stats_unavailable"));
                }
                return response.json();
            })
            .then(function (stats) {
                renderStats(stats);
            })
            .catch(function () {
                document.getElementById("statsUpdatedText").textContent = AppCommon.t("stats_unavailable");
            });
    }

    function renderStats(stats) {
        document.getElementById("totalGames").textContent = stats.totalGames;
        document.getElementById("inProgressGames").textContent = stats.inProgressGames;
        document.getElementById("completedGames").textContent = stats.completedGames;
        document.getElementById("playerWins").textContent = stats.playerWins;
        document.getElementById("botWins").textContent = stats.botWins;
        document.getElementById("draws").textContent = stats.draws;
        document.getElementById("avgMoves").textContent = stats.avgMovesCompletedGames;
        document.getElementById("avgDuration").textContent = stats.avgDurationSecondsCompletedGames;
        document.getElementById("statsUpdatedText").textContent = AppCommon.t("stats_updated", {time: new Date().toLocaleTimeString()});

        renderDifficultyTable(stats.byDifficulty || {});
        renderRecentGames(stats.recentCompletedGames || []);
    }

    function renderDifficultyTable(byDifficulty) {
        var order = ["EASY", "MEDIUM", "HARD"];
        var rows = order.map(function (difficulty) {
            var row = byDifficulty[difficulty] || {
                totalGames: 0, inProgressGames: 0, completedGames: 0, playerWins: 0, botWins: 0, draws: 0
            };
            return "<tr>" +
                "<td>" + AppCommon.formatDifficulty(difficulty) + "</td>" +
                "<td>" + row.totalGames + "</td>" +
                "<td>" + row.inProgressGames + "</td>" +
                "<td>" + row.completedGames + "</td>" +
                "<td>" + row.playerWins + "</td>" +
                "<td>" + row.botWins + "</td>" +
                "<td>" + row.draws + "</td>" +
                "</tr>";
        });
        difficultyStatsBody.innerHTML = rows.join("");
    }

    function renderRecentGames(games) {
        if (!games.length) {
            renderEmptyRecentGames();
            return;
        }
        recentGamesBody.innerHTML = games.map(function (game) {
            return "<tr>" +
                "<td class=\"small\">" + game.gameId + "</td>" +
                "<td>" + AppCommon.formatDifficulty(game.difficulty) + "</td>" +
                "<td>" + AppCommon.formatWinner(game.winner) + "</td>" +
                "<td>" + game.moves + "</td>" +
                "<td>" + game.durationSeconds + "</td>" +
                "</tr>";
        }).join("");
    }

    function renderEmptyRecentGames() {
        recentGamesBody.innerHTML = "<tr><td colspan=\"5\" class=\"text-muted\">" + AppCommon.t("no_recent_games") + "</td></tr>";
    }

    function showErrorFromUrl() {
        var params = new URLSearchParams(window.location.search);
        var error = params.get("error");
        if (error === "invalid_game_id") {
            globalErrorText.textContent = AppCommon.t("error_invalid_id");
            globalErrorBanner.classList.remove("d-none");
            return;
        }
        if (error === "game_not_found") {
            globalErrorText.textContent = AppCommon.t("error_game_not_found");
            globalErrorBanner.classList.remove("d-none");
            return;
        }
        globalErrorBanner.classList.add("d-none");
    }

    function renderDifficultyOptions() {
        var difficultySelect = document.getElementById("difficulty");
        var options = Array.prototype.slice.call(difficultySelect.options);
        options.forEach(function (opt) {
            opt.textContent = AppCommon.formatDifficulty(opt.value);
        });
    }
})();
