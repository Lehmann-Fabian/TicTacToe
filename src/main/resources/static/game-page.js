(function () {
    var gameId = extractGameIdFromPath(window.location.pathname);
    var boardCells = Array.prototype.slice.call(document.querySelectorAll(".board-cell"));
    var errorText = document.getElementById("errorText");
    var resultOverlay = document.getElementById("resultOverlay");
    var resultMessage = document.getElementById("resultMessage");
    var fireworks = document.getElementById("fireworks");

    var currentState = null;
    var waitTimer = null;
    var shownResultKey = "";

    AppCommon.boot(function () {
        if (!gameId) {
            showError(AppCommon.t("no_game_id"));
            return;
        }
        connectEvents(gameId);
        loadInitialState(gameId);
        if (currentState) {
            updateState(currentState);
        }
    });

    boardCells.forEach(function (cell) {
        cell.addEventListener("click", function () {
            if (!currentState) {
                return;
            }
            var index = Number(cell.dataset.index);
            makeMove(index);
        });
    });

    function loadInitialState(id) {
        fetch("/api/games/" + encodeURIComponent(id))
            .then(function (response) {
                if (!response.ok) {
                    throw new Error(AppCommon.t("game_loading_failed"));
                }
                return response.json();
            })
            .then(function (state) {
                updateState(state);
            })
            .catch(function (err) {
                showError(err.message);
            });
    }

    function connectEvents(id) {
        var source = new EventSource("/api/games/" + encodeURIComponent(id) + "/events");
        source.addEventListener("game-state", function (event) {
            var state = JSON.parse(event.data);
            updateState(state);
        });
        source.onerror = function () {
            if (currentState && currentState.status !== "IN_PROGRESS") {
                return;
            }
            showError(AppCommon.t("live_connection_lost"));
        };
    }

    function makeMove(cellIndex) {
        if (currentState.status !== "IN_PROGRESS") {
            return;
        }
        if (currentState.board[cellIndex] !== null) {
            return;
        }
        if (currentState.currentTurn !== currentState.playerSymbol) {
            showError(AppCommon.t("not_your_turn"));
            return;
        }

        var previousState = deepCopy(currentState);
        var optimisticState = deepCopy(currentState);
        optimisticState.board[cellIndex] = currentState.playerSymbol;
        optimisticState.currentTurn = currentState.playerSymbol === "X" ? "O" : "X";
        optimisticState.turnStartedAt = new Date().toISOString();
        updateState(optimisticState);

        fetch("/api/games/" + encodeURIComponent(gameId) + "/moves", {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify({cellIndex: cellIndex, symbol: currentState.playerSymbol})
        })
            .then(function (response) {
                if (!response.ok) {
                    return AppCommon.parseErrorMessage(response, AppCommon.t("move_failed"))
                        .then(function (message) {
                            throw new Error(message);
                        });
                }
                return response.json();
            })
            .then(function (updatedState) {
                updateState(updatedState);
                errorText.textContent = "";
            })
            .catch(function (err) {
                updateState(previousState);
                showError(err.message);
            });
    }

    function updateState(state) {
        currentState = state;
        document.getElementById("difficultyText").textContent = AppCommon.formatDifficulty(state.difficulty);
        document.getElementById("playerSymbolText").textContent = state.playerSymbol;
        document.getElementById("currentTurnText").textContent = state.status === "IN_PROGRESS"
            ? state.currentTurn
            : "-";
        document.getElementById("statusText").textContent = state.status === "IN_PROGRESS"
            ? AppCommon.t("game_running")
            : AppCommon.t("game_finished");

        boardCells.forEach(function (cell, idx) {
            var value = state.board[idx];
            cell.textContent = value || "";
            var clickable = state.status === "IN_PROGRESS" &&
                value === null &&
                state.currentTurn === state.playerSymbol;
            cell.disabled = !clickable;
        });

        refreshTurnWaitTime(state);
        renderEndResult(state);
    }

    function refreshTurnWaitTime(state) {
        if (waitTimer !== null) {
            clearInterval(waitTimer);
            waitTimer = null;
        }
        renderTurnWaitSeconds(state);
        if (state.status === "IN_PROGRESS") {
            waitTimer = setInterval(function () {
                renderTurnWaitSeconds(state);
            }, 1000);
        }
    }

    function renderTurnWaitSeconds(state) {
        var textNode = document.getElementById("turnWaitText");
        if (!state || state.status !== "IN_PROGRESS") {
            textNode.textContent = "-";
            return;
        }
        if (!state.turnStartedAt) {
            textNode.textContent = "0s";
            return;
        }
        var startedAt = Date.parse(state.turnStartedAt);
        var seconds = Math.max(0, Math.floor((Date.now() - startedAt) / 1000));
        textNode.textContent = seconds + "s";
    }

    function renderEndResult(state) {
        if (state.status === "IN_PROGRESS") {
            resultOverlay.classList.add("d-none");
            fireworks.innerHTML = "";
            shownResultKey = "";
            return;
        }

        var message = "";
        var outcomeKey = "";
        if (isPlayerWin(state)) {
            message = AppCommon.t("you_won");
            outcomeKey = "PLAYER_WIN";
        } else if (state.status === "DRAW") {
            message = AppCommon.t("draw_message");
            outcomeKey = "DRAW";
        } else {
            message = AppCommon.t("you_lost");
            outcomeKey = "BOT_WIN";
        }
        resultMessage.textContent = message;
        resultOverlay.classList.remove("d-none");

        if (outcomeKey !== shownResultKey && outcomeKey === "PLAYER_WIN") {
            launchFireworks();
        }
        shownResultKey = outcomeKey;
    }

    function launchFireworks() {
        fireworks.innerHTML = "";
        for (var i = 0; i < 42; i++) {
            createBurst();
        }
    }

    function createBurst() {
        var burst = document.createElement("span");
        burst.className = "firework-burst";
        burst.style.left = (5 + Math.random() * 90) + "%";
        burst.style.top = (10 + Math.random() * 75) + "%";
        burst.style.animationDelay = (Math.random() * 250) + "ms";
        burst.style.setProperty("--tx", (-80 + Math.random() * 160) + "px");
        burst.style.setProperty("--ty", (-95 + Math.random() * 45) + "px");
        burst.style.setProperty("--h", String(Math.floor(Math.random() * 360)));
        fireworks.appendChild(burst);
    }

    function isPlayerWin(state) {
        return (state.status === "WIN_X" && state.playerSymbol === "X") ||
            (state.status === "WIN_O" && state.playerSymbol === "O");
    }

    function showError(message) {
        errorText.textContent = message;
    }

    function deepCopy(value) {
        return JSON.parse(JSON.stringify(value));
    }

    function extractGameIdFromPath(pathname) {
        var match = pathname.match(/^\/game\/tictactoe\/([0-9a-fA-F-]+)\/?$/);
        return match ? match[1] : null;
    }

    window.tictactoeTestHooks = {
        extractErrorMessage: function (response) {
            return AppCommon.parseErrorMessage(response, AppCommon.t("move_failed"));
        }
    };
})();
