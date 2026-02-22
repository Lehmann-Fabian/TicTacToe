(function () {
    var gameId = extractGameIdFromPath(window.location.pathname);
    var shell = document.getElementById("connect4Shell");
    var stage = document.getElementById("connect4Stage");
    var boardNode = document.getElementById("connect4Board");
    var overlayNode = document.getElementById("connect4Overlay");
    var previewNode = document.getElementById("connect4Preview");
    var errorText = document.getElementById("errorText");
    var resultOverlay = document.getElementById("resultOverlay");
    var resultMessage = document.getElementById("resultMessage");
    var fireworks = document.getElementById("fireworks");

    var currentState = null;
    var waitTimer = null;
    var shownResultKey = "";
    var hoverColumn = null;
    var isAnimating = false;

    AppCommon.boot(function () {
        if (!gameId) {
            showError(AppCommon.t("no_game_id"));
            return;
        }
        connectEvents(gameId);
        loadInitialState(gameId);
    });

    window.addEventListener("resize", function () {
        if (hoverColumn !== null && currentState && isPlayerTurn(currentState) && !isAnimating) {
            showPreview(hoverColumn, currentState.playerSymbol);
        }
    });

    shell.addEventListener("mousemove", function (event) {
        if (!currentState || currentState.status !== "IN_PROGRESS") {
            hidePreview();
            return;
        }
        var col = resolveColumn(event.clientX);
        if (col === null || !isPlayerTurn(currentState) || !isColumnPlayable(currentState, col) || isAnimating) {
            hidePreview();
            return;
        }
        hoverColumn = col;
        showPreview(col, currentState.playerSymbol);
    });

    shell.addEventListener("mouseleave", function () {
        hoverColumn = null;
        hidePreview();
    });

    shell.addEventListener("click", function () {
        if (!currentState || isAnimating || hoverColumn === null) {
            return;
        }
        makeMove(hoverColumn);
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

    function makeMove(column) {
        if (currentState.status !== "IN_PROGRESS") {
            return;
        }
        if (!isPlayerTurn(currentState)) {
            showError(AppCommon.t("not_your_turn"));
            return;
        }
        if (!isColumnPlayable(currentState, column)) {
            showError(AppCommon.t("move_failed"));
            return;
        }

        hoverColumn = null;
        hidePreview();

        fetch("/api/games/" + encodeURIComponent(gameId) + "/moves", {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify({cellIndex: column, symbol: currentState.playerSymbol})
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
        if (state.gameType !== "CONNECT4") {
            showError(AppCommon.t("game_loading_failed"));
            return;
        }

        // Ignore duplicate snapshots while a drop animation is still running.
        if (isAnimating && currentState && boardsEqual(state.board, currentState.board)) {
            currentState = state;
            return;
        }

        if (!currentState) {
            currentState = state;
            buildBoardOverlay(state.rows, state.cols);
            renderBoard(state.board, state.rows, state.cols);
            renderMeta(state);
            refreshTurnWaitTime(state);
            renderEndResult(state);
            return;
        }

        var previous = currentState;
        currentState = state;
        var changes = findNewStones(previous.board, state.board);
        if (!changes.length) {
            renderBoard(state.board, state.rows, state.cols);
            renderMeta(state);
            refreshTurnWaitTime(state);
            renderEndResult(state);
            return;
        }

        animateStateChanges(previous, state, orderChanges(changes, state.playerSymbol))
            .then(function () {
                renderBoard(state.board, state.rows, state.cols);
                renderMeta(state);
                refreshTurnWaitTime(state);
                renderEndResult(state);
            });
    }

    function animateStateChanges(previousState, nextState, changes) {
        isAnimating = true;
        hidePreview();
        renderBoard(previousState.board, previousState.rows, previousState.cols);

        var workingBoard = previousState.board.slice();
        var chain = Promise.resolve();
        changes.forEach(function (change) {
            var botMove = change.symbol !== nextState.playerSymbol;
            chain = chain.then(function () {
                return animateDrop(change.index, change.symbol, botMove).then(function () {
                    workingBoard[change.index] = change.symbol;
                    renderBoard(workingBoard, nextState.rows, nextState.cols);
                });
            });
        });

        return chain.finally(function () {
            isAnimating = false;
        });
    }

    function animateDrop(index, symbol, isBotMove) {
        var col = index % currentState.cols;
        var piece = createFloatingPiece(symbol, 2);
        applyPieceSize(piece);
        piece.style.left = columnCenterPx(col) + "px";
        piece.style.top = "4px";
        piece.style.opacity = isBotMove ? "0" : "1";

        var beforeDrop = Promise.resolve();
        if (isBotMove) {
            beforeDrop = animateBotAiming(col, symbol).then(function () {
                applyPieceSize(piece);
                piece.style.left = columnCenterPx(col) + "px";
                piece.style.top = "4px";
                piece.style.opacity = "1";
            });
        }

        return beforeDrop.then(function () {
            return new Promise(function (resolve) {
                piece.style.transition = "top 380ms cubic-bezier(.22,.82,.32,1)";
                piece.style.top = targetTopPx(index) + "px";
                setTimeout(function () {
                    piece.remove();
                    resolve();
                }, 410);
            });
        });
    }

    function animateBotAiming(finalCol, symbol) {
        var ghost = createFloatingPiece(symbol, 6);
        applyPieceSize(ghost);
        ghost.style.top = "4px";
        ghost.style.opacity = "1";

        var candidates = [];
        var min = Math.max(0, finalCol - 3);
        var max = Math.min(currentState.cols - 1, finalCol + 3);
        for (var c = min; c <= max; c++) {
            candidates.push(c);
        }
        if (candidates.length < 4) {
            candidates = [];
            for (var i = 0; i < currentState.cols; i++) {
                candidates.push(i);
            }
        }

        var sequence = [];
        while (sequence.length < 7) {
            sequence.push(candidates[Math.floor(Math.random() * candidates.length)]);
        }
        sequence.push(finalCol);

        return new Promise(function (resolve) {
            var idx = 0;
            var tick = setInterval(function () {
                applyPieceSize(ghost);
                ghost.style.left = columnCenterPx(sequence[idx]) + "px";
                idx++;
                if (idx >= sequence.length) {
                    clearInterval(tick);
                    ghost.remove();
                    resolve();
                }
            }, 125);
        });
    }

    function renderBoard(board, rows, cols) {
        var html = "";
        for (var row = 0; row < rows; row++) {
            for (var col = 0; col < cols; col++) {
                var idx = row * cols + col;
                var value = board[idx];
                var coinClass = value === "X" ? " coin-x" : value === "O" ? " coin-o" : "";
                html += "<div class=\"c4-cell-coin\"><span class=\"c4-coin" + coinClass + "\"></span></div>";
            }
        }
        boardNode.innerHTML = html;
    }

    function buildBoardOverlay(rows, cols) {
        if (!overlayNode || overlayNode.children.length > 0) {
            return;
        }
        var ns = "http://www.w3.org/2000/svg";
        overlayNode.setAttribute("viewBox", "0 0 700 700");
        overlayNode.setAttribute("preserveAspectRatio", "none");

        var defs = document.createElementNS(ns, "defs");
        var mask = document.createElementNS(ns, "mask");
        mask.setAttribute("id", "c4Mask");

        var maskBase = document.createElementNS(ns, "rect");
        maskBase.setAttribute("x", "0");
        maskBase.setAttribute("y", "0");
        maskBase.setAttribute("width", "700");
        maskBase.setAttribute("height", "700");
        maskBase.setAttribute("fill", "white");
        mask.appendChild(maskBase);

        for (var row = 0; row < rows; row++) {
            for (var col = 0; col < cols; col++) {
                var circle = document.createElementNS(ns, "circle");
                circle.setAttribute("cx", String(col * 100 + 50));
                circle.setAttribute("cy", String(row * 100 + 50));
                circle.setAttribute("r", "44");
                circle.setAttribute("fill", "black");
                mask.appendChild(circle);
            }
        }

        defs.appendChild(mask);
        overlayNode.appendChild(defs);

        var plate = document.createElementNS(ns, "rect");
        plate.setAttribute("x", "0");
        plate.setAttribute("y", "0");
        plate.setAttribute("width", "700");
        plate.setAttribute("height", "700");
        plate.setAttribute("rx", "58");
        plate.setAttribute("fill", "url(#c4BoardGradient)");
        plate.setAttribute("mask", "url(#c4Mask)");
        overlayNode.appendChild(plate);

        var grad = document.createElementNS(ns, "linearGradient");
        grad.setAttribute("id", "c4BoardGradient");
        grad.setAttribute("x1", "0");
        grad.setAttribute("y1", "0");
        grad.setAttribute("x2", "0");
        grad.setAttribute("y2", "1");
        var stopA = document.createElementNS(ns, "stop");
        stopA.setAttribute("offset", "0%");
        stopA.setAttribute("stop-color", "#2f6ce5");
        var stopB = document.createElementNS(ns, "stop");
        stopB.setAttribute("offset", "100%");
        stopB.setAttribute("stop-color", "#1a4fbf");
        grad.appendChild(stopA);
        grad.appendChild(stopB);
        defs.appendChild(grad);
    }

    function renderMeta(state) {
        document.getElementById("difficultyText").textContent = AppCommon.formatDifficulty(state.difficulty);
        document.getElementById("playerSymbolText").textContent = state.playerSymbol;
        document.getElementById("currentTurnText").textContent = state.status === "IN_PROGRESS" ? state.currentTurn : "-";
        document.getElementById("statusText").textContent = state.status === "IN_PROGRESS"
            ? AppCommon.t("game_running")
            : AppCommon.t("game_finished");
        document.getElementById("moveCountText").textContent = countMoves(state.board);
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
        for (var i = 0; i < 46; i++) {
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

    function isPlayerTurn(state) {
        return state.currentTurn === state.playerSymbol && state.status === "IN_PROGRESS";
    }

    function isColumnPlayable(state, col) {
        return state.board[col] === null;
    }

    function findNewStones(previousBoard, nextBoard) {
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

    function orderChanges(changes, playerSymbol) {
        if (changes.length <= 1) {
            return changes;
        }
        return changes.slice().sort(function (a, b) {
            var aScore = a.symbol === playerSymbol ? 0 : 1;
            var bScore = b.symbol === playerSymbol ? 0 : 1;
            return aScore - bScore;
        });
    }

    function countMoves(board) {
        var count = 0;
        for (var i = 0; i < board.length; i++) {
            if (board[i] !== null) {
                count++;
            }
        }
        return count;
    }

    function resolveColumn(clientX) {
        if (!currentState) {
            return null;
        }
        var rect = stage.getBoundingClientRect();
        if (clientX < rect.left || clientX > rect.right) {
            return null;
        }
        var x = clientX - rect.left;
        var colWidth = rect.width / currentState.cols;
        var col = Math.floor(x / colWidth);
        return col >= 0 && col < currentState.cols ? col : null;
    }

    function showPreview(col, symbol) {
        applyPieceSize(previewNode);
        previewNode.classList.remove("d-none");
        previewNode.classList.toggle("coin-x", symbol === "X");
        previewNode.classList.toggle("coin-o", symbol === "O");
        previewNode.style.left = columnCenterPx(col) + "px";
        previewNode.style.top = "4px";
    }

    function hidePreview() {
        previewNode.classList.add("d-none");
    }

    function columnCenterPx(col) {
        var shellRect = shell.getBoundingClientRect();
        var stageRect = stage.getBoundingClientRect();
        var colWidth = stageRect.width / currentState.cols;
        var stageLeftInShell = stageRect.left - shellRect.left;
        return stageLeftInShell + col * colWidth + colWidth / 2;
    }

    function targetTopPx(index) {
        var cell = boardNode.children[index];
        if (!cell) {
            return 4;
        }
        var shellRect = shell.getBoundingClientRect();
        var cellRect = cell.getBoundingClientRect();
        return cellRect.top - shellRect.top;
    }

    function applyPieceSize(node) {
        if (!currentState) {
            return;
        }
        var stageRect = stage.getBoundingClientRect();
        var colSize = stageRect.width / currentState.cols;
        var size = colSize * 0.92;
        node.style.width = size + "px";
        node.style.height = size + "px";
    }

    function createFloatingPiece(symbol, zIndex) {
        var piece = document.createElement("div");
        piece.className = "connect4-preview connect4-preview-drop";
        piece.classList.add(symbol === "X" ? "coin-x" : "coin-o");
        piece.style.zIndex = String(zIndex);
        shell.appendChild(piece);
        return piece;
    }

    function showError(message) {
        errorText.textContent = message;
    }

    function extractGameIdFromPath(pathname) {
        var match = pathname.match(/^\/game\/connect4\/([0-9a-fA-F-]+)\/?$/);
        return match ? match[1] : null;
    }
})();
