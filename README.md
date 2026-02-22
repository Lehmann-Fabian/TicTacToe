# Fabian's Gaming Paradise - TicTacToe

Spring Boot TicTacToe project with:
- game creation and in-memory game state
- bot difficulties (easy, medium, hard)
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
- `.github/workflows` - CI pipelines
