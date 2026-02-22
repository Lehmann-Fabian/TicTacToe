# Fabian's Gaming Paradise

Spring Boot game platform with multiple games and live updates:
- TicTacToe (3x3)
- Connect Four / Vier Gewinnt (7x7)
- Nim (10 matches, take 1-3)
- in-memory game state per game ID
- bot difficulties (`easy`, `medium`, `hard`) per game
- live game updates via SSE
- bilingual UI (German/English) using translation files
- backend + frontend tests (including Selenium/HtmlUnit)

## Requirements

- Java 25
- Maven Wrapper (already included)

## Run locally

```bash
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Then open:
- `http://localhost:8080/`

## Available games

- TicTacToe
  - symbol selection (`X` / `O`)
  - difficulty selection
  - live status, active turn, move wait timer
  - win/draw/lose end states with animations
- Connect Four (7x7)
  - animated coin drop and bot move preview
  - same difficulty model (`easy`, `medium`, `hard`)
  - live status, active turn, move counter, move wait timer
  - win/draw/lose end states with animations
- Nim
  - 10 matches, each turn take 1-3, last match wins
  - animated match movement to player/bot stacks
  - same difficulty model (`easy`, `medium`, `hard`)
  - live status, active turn, move counter, remaining matches, move wait timer
  - win/lose end states with animations

## Screenshots

### Stats page

<img src="docs/screenshots/stats.png" alt="Stats page" width="600" />

### TicTacToe

<img src="docs/screenshots/tictactoe.png" alt="TicTacToe" width="600" />

### Connect Four

<img src="docs/screenshots/connect4.png" alt="Connect Four" width="600" />

### Nim

<img src="docs/screenshots/nim.png" alt="Nim" width="600" />

## Run tests

```bash
./mvnw test
```

On Windows PowerShell:

```powershell
.\mvnw.cmd test
```

## Project structure

- `src/main/java` - backend (engine, controllers, DTOs)
- `src/main/resources/static` - frontend (HTML/CSS/JS + i18n JSON files)
- `src/test/java` - unit/integration/frontend tests
- `docs/screenshots` - README screenshots
- `.github/workflows` - CI pipelines
