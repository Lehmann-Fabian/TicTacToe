(function () {
    var gameId = extractGameIdFromPath(window.location.pathname);
    var shell = document.getElementById("nimShell");
    var pileNode = document.getElementById("nimPile");
    var playerStackNode = document.getElementById("playerStack");
    var botStackNode = document.getElementById("botStack");
    var actionButtons = Array.prototype.slice.call(document.querySelectorAll(".nim-action-btn"));
    var errorText = document.getElementById("errorText");
    var resultOverlay = document.getElementById("resultOverlay");
    var resultMessage = document.getElementById("resultMessage");
    var fireworks = document.getElementById("fireworks");

    var currentState = null;
    var waitTimer = null;
    var shownResultKey = "";
    var isAnimating = false;

    AppCommon.boot(function () {
        if (!gameId) {
            showError(AppCommon.t("no_game_id"));
            return;
        }
        connectEvents(gameId);
        loadInitialState(gameId);
    });

    actionButtons.forEach(function (button) {
        button.addEventListener("click", function () {
            if (!currentState || isAnimating) {
                return;
            }
            makeMove(Number(button.dataset.take));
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

    function makeMove(takeCount) {
        if (currentState.status !== "IN_PROGRESS") {
            return;
        }
        if (currentState.currentTurn !== currentState.playerSymbol) {
            showError(AppCommon.t("not_your_turn"));
            return;
        }

        var remaining = countRemaining(currentState.board);
        if (takeCount < 1 || takeCount > 3 || takeCount > remaining) {
            showError(AppCommon.t("move_failed"));
            return;
        }

        fetch("/api/games/" + encodeURIComponent(gameId) + "/moves", {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify({cellIndex: takeCount, symbol: currentState.playerSymbol})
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
            .then(function (state) {
                updateState(state);
                errorText.textContent = "";
            })
            .catch(function (err) {
                showError(err.message);
            });
    }

    function updateState(state) {
        if (state.gameType !== "NIM") {
            showError(AppCommon.t("game_loading_failed"));
            return;
        }

        if (isAnimating && currentState && boardsEqual(state.board, currentState.board)) {
            currentState = state;
            return;
        }

        if (!currentState) {
            currentState = state;
            renderBoard(state.board, state.playerSymbol);
            renderMeta(state);
            refreshTurnWaitTime(state);
            renderEndResult(state);
            return;
        }

        var previous = currentState;
        currentState = state;
        var changes = findNewMatches(previous.board, state.board);
        if (!changes.length || isAnimating) {
            renderBoard(state.board, state.playerSymbol);
            renderMeta(state);
            refreshTurnWaitTime(state);
            renderEndResult(state);
            return;
        }

        animateStateChanges(previous, state, changes)
            .then(function () {
                renderBoard(state.board, state.playerSymbol);
                renderMeta(state);
                refreshTurnWaitTime(state);
                renderEndResult(state);
            });
    }

    function animateStateChanges(previousState, nextState, changes) {
        isAnimating = true;
        renderBoard(previousState.board, previousState.playerSymbol);
        var workingBoard = previousState.board.slice();

        var chain = Promise.resolve();
        changes.forEach(function (change) {
            chain = chain.then(function () {
                return animateMatchToStack(change.symbol, nextState.playerSymbol).then(function () {
                    workingBoard[change.index] = change.symbol;
                    renderBoard(workingBoard, nextState.playerSymbol);
                    renderMeta(deriveStateForRender(nextState, workingBoard));
                });
            });
        });

        return chain.finally(function () {
            isAnimating = false;
        });
    }

    function animateMatchToStack(symbol, playerSymbol) {
        return new Promise(function (resolve) {
            var source = pileNode.querySelector(".nim-match");
            if (!source) {
                resolve();
                return;
            }

            var sourceRect = source.getBoundingClientRect();
            var targetContainer = symbol === playerSymbol ? playerStackNode : botStackNode;
            var target = targetContainer.querySelector(".nim-match-stack:last-child");
            var targetRect = target ? target.getBoundingClientRect() : targetContainer.getBoundingClientRect();
            var shellRect = shell.getBoundingClientRect();

            var ghost = document.createElement("span");
            ghost.className = "nim-match nim-match-fly";
            ghost.style.left = (sourceRect.left - shellRect.left) + "px";
            ghost.style.top = (sourceRect.top - shellRect.top) + "px";
            shell.appendChild(ghost);

            requestAnimationFrame(function () {
                ghost.style.left = (targetRect.left - shellRect.left + 12) + "px";
                ghost.style.top = (targetRect.top - shellRect.top + 8) + "px";
            });

            setTimeout(function () {
                ghost.remove();
                resolve();
            }, 420);
        });
    }

    function renderBoard(board, playerSymbol) {
        var playerCount = 0;
        var botCount = 0;
        var remainingCount = 0;

        board.forEach(function (symbol) {
            if (symbol === null) {
                remainingCount++;
            } else if (symbol === playerSymbol) {
                playerCount++;
            } else {
                botCount++;
            }
        });

        pileNode.innerHTML = repeatMarkup("<span class=\"nim-match\"></span>", remainingCount);
        playerStackNode.innerHTML = repeatMarkup("<span class=\"nim-match-stack\"></span>", playerCount);
        botStackNode.innerHTML = repeatMarkup("<span class=\"nim-match-stack\"></span>", botCount);
    }

    function repeatMarkup(markup, count) {
        if (count <= 0) {
            return "<span class=\"nim-empty\">-</span>";
        }
        var parts = [];
        for (var i = 0; i < count; i++) {
            parts.push(markup);
        }
        return parts.join("");
    }

    function renderMeta(state) {
        var remaining = countRemaining(state.board);
        document.getElementById("difficultyText").textContent = AppCommon.formatDifficulty(state.difficulty);
        document.getElementById("playerSymbolText").textContent = state.playerSymbol;
        document.getElementById("currentTurnText").textContent = state.status === "IN_PROGRESS" ? state.currentTurn : "-";
        document.getElementById("statusText").textContent = state.status === "IN_PROGRESS"
            ? AppCommon.t("game_running")
            : AppCommon.t("game_finished");
        document.getElementById("moveCountText").textContent = String(countTurns(state.board));
        document.getElementById("remainingText").textContent = String(remaining);

        actionButtons.forEach(function (button) {
            var take = Number(button.dataset.take);
            button.disabled = isAnimating ||
                state.status !== "IN_PROGRESS" ||
                state.currentTurn !== state.playerSymbol ||
                take > remaining;
        });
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
    }

    function isPlayerWin(state) {
        return (state.status === "WIN_X" && state.playerSymbol === "X") ||
            (state.status === "WIN_O" && state.playerSymbol === "O");
    }

    function findNewMatches(previousBoard, nextBoard) {
        var changes = [];
        for (var i = 0; i < nextBoard.length; i++) {
            if (previousBoard[i] === null && nextBoard[i] !== null) {
                changes.push({index: i, symbol: nextBoard[i]});
            }
        }
        return changes;
    }

    function boardsEqual(a, b) {
        if (!a || !b || a.length !== b.length) {
            return false;
        }
        for (var i = 0; i < a.length; i++) {
            if (a[i] !== b[i]) {
                return false;
            }
        }
        return true;
    }

    function countRemaining(board) {
        var remaining = 0;
        for (var i = 0; i < board.length; i++) {
            if (board[i] === null) {
                remaining++;
            }
        }
        return remaining;
    }

    function countTurns(board) {
        var turns = 0;
        var previousSymbol = null;
        for (var i = 0; i < board.length; i++) {
            var symbol = board[i];
            if (symbol === null) {
                break;
            }
            if (previousSymbol !== symbol) {
                turns++;
                previousSymbol = symbol;
            }
        }
        return turns;
    }

    function deriveStateForRender(sourceState, board) {
        return {
            difficulty: sourceState.difficulty,
            playerSymbol: sourceState.playerSymbol,
            currentTurn: sourceState.currentTurn,
            status: sourceState.status,
            turnStartedAt: sourceState.turnStartedAt,
            board: board
        };
    }

    function showError(message) {
        errorText.textContent = message;
    }

    function extractGameIdFromPath(pathname) {
        var match = pathname.match(/^\/game\/nim\/([0-9a-fA-F-]+)\/?$/);
        return match ? match[1] : null;
    }
})();
