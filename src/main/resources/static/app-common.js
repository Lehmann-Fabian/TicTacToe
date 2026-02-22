(function () {
    var dictionaries = {};

    function ensureFetchPolyfill() {
        if (window.fetch) {
            return;
        }
        window.fetch = function (url, options) {
            options = options || {};
            return new Promise(function (resolve, reject) {
                var xhr = new XMLHttpRequest();
                xhr.open(options.method || "GET", url, true);

                var requestHeaders = options.headers || {};
                Object.keys(requestHeaders).forEach(function (key) {
                    xhr.setRequestHeader(key, requestHeaders[key]);
                });

                xhr.onload = function () {
                    var responseText = xhr.responseText;
                    var response = {
                        ok: xhr.status >= 200 && xhr.status < 300,
                        status: xhr.status,
                        headers: {
                            get: function (name) {
                                return xhr.getResponseHeader(name);
                            }
                        },
                        text: function () {
                            return Promise.resolve(responseText);
                        },
                        json: function () {
                            return Promise.resolve(JSON.parse(responseText));
                        }
                    };
                    resolve(response);
                };
                xhr.onerror = function () {
                    reject(new Error("Network error"));
                };
                xhr.send(options.body || null);
            });
        };
    }

    function getLang() {
        var queryLang = new URLSearchParams(window.location.search).get("lang");
        if (queryLang === "de" || queryLang === "en") {
            localStorage.setItem("lang", queryLang);
            return queryLang;
        }
        var stored = localStorage.getItem("lang");
        if (stored === "de" || stored === "en") {
            return stored;
        }
        return navigator.language && navigator.language.toLowerCase().indexOf("de") === 0 ? "de" : "en";
    }

    function setLang(lang) {
        if (lang !== "de" && lang !== "en") {
            return;
        }
        localStorage.setItem("lang", lang);
    }

    function loadTranslations(lang) {
        if (dictionaries[lang]) {
            return Promise.resolve(dictionaries[lang]);
        }
        return fetch("/i18n/" + lang + ".json")
            .then(function (response) {
                if (!response.ok) {
                    throw new Error("Could not load translation file: " + lang);
                }
                return response.json();
            })
            .then(function (json) {
                dictionaries[lang] = json;
                return json;
            });
    }

    function preloadCurrentLanguage() {
        var lang = getLang();
        return loadTranslations("de")
            .then(function () {
                if (lang === "de") {
                    return;
                }
                return loadTranslations(lang);
            });
    }

    function t(key, vars) {
        var lang = getLang();
        var dict = dictionaries[lang] || dictionaries.de || {};
        var fallbackDict = dictionaries.de || {};
        var template = dict[key] || fallbackDict[key] || key;
        var output = template;
        if (vars) {
            Object.keys(vars).forEach(function (name) {
                output = output.replace("{" + name + "}", String(vars[name]));
            });
        }
        return output;
    }

    function applyI18n(root) {
        root = root || document;
        var nodes = root.querySelectorAll("[data-i18n]");
        nodes.forEach(function (node) {
            node.textContent = t(node.getAttribute("data-i18n"));
        });
    }

    function initLanguageSwitcher(onChange) {
        var buttons = document.querySelectorAll("[data-lang-btn]");
        var current = getLang();
        buttons.forEach(function (button) {
            var lang = button.getAttribute("data-lang-btn");
            button.classList.toggle("active", lang === current);
            button.onclick = function () {
                if (lang === getLang()) {
                    return;
                }
                setLang(lang);
                loadTranslations(lang)
                    .then(function () {
                        applyI18n(document);
                        initLanguageSwitcher(onChange);
                        if (onChange) {
                            onChange();
                        }
                    });
            };
        });
    }

    function setFooterCopyright() {
        var node = document.getElementById("footerCopyright");
        if (!node) {
            return;
        }
        node.textContent = t("copyright", {year: new Date().getFullYear()});
    }

    function formatDifficulty(value) {
        if (value === "EASY") return t("diff_easy");
        if (value === "MEDIUM") return t("diff_medium");
        if (value === "HARD") return t("diff_hard");
        return value || "-";
    }

    function formatWinner(value) {
        if (value === "PLAYER") return t("winner_player");
        if (value === "BOT") return t("winner_bot");
        if (value === "DRAW") return t("winner_draw");
        return t("winner_none");
    }

    function formatGameType(value) {
        if (value === "TICTACTOE") return t("game_type_ttt");
        if (value === "CONNECT4") return t("game_type_c4");
        if (value === "NIM") return t("game_type_nim");
        return value || "-";
    }

    function parseErrorMessage(response, fallbackMessage) {
        var fallback = fallbackMessage || "Request failed.";
        var contentType = response.headers.get("content-type") || "";
        if (contentType.indexOf("application/json") >= 0) {
            return response.json()
                .then(function (body) {
                    if (body && typeof body.detail === "string" && body.detail) return body.detail;
                    if (body && typeof body.message === "string" && body.message) return body.message;
                    return fallback;
                })
                .catch(function () {
                    return fallback;
                });
        }
        return response.text().then(function (text) {
            return text || fallback;
        });
    }

    function boot(onReady) {
        ensureFetchPolyfill();
        return preloadCurrentLanguage()
            .then(function () {
                applyI18n(document);
                setFooterCopyright();
                initLanguageSwitcher(onReady);
                if (onReady) {
                    onReady();
                }
            });
    }

    window.AppCommon = {
        boot: boot,
        ensureFetchPolyfill: ensureFetchPolyfill,
        getLang: getLang,
        setLang: setLang,
        loadTranslations: loadTranslations,
        t: t,
        applyI18n: applyI18n,
        initLanguageSwitcher: initLanguageSwitcher,
        setFooterCopyright: setFooterCopyright,
        formatDifficulty: formatDifficulty,
        formatWinner: formatWinner,
        formatGameType: formatGameType,
        parseErrorMessage: parseErrorMessage
    };
})();
