# B22_IT_Group_03 — QA Training App Automation

Automated **API** and **UI** test suite for the QA Training App built with **Java 21**, **Maven**, **Cucumber BDD**, and **Playwright for Java** (Google Chrome for UI, `APIRequestContext` for API).

## Prerequisites
- **Java 21** (`java -version`)
- **Apache Maven 3.9+** (`mvn -version`)
- **Google Chrome** installed locally (used for `@ui` tests)
- **QA Training App** running at `http://localhost:8080`

## Project Structure
```text
src/test/
├── resources/
│   ├── config.properties              # Shared base URL, Chrome settings, credentials
│   ├── junit-platform.properties      # Cucumber glue & HTML/JSON reports
│   └── features/
│       └── <module_folder>/           # Module-specific .feature files (e.g. m2_plants/)
└── java/com/group03/qa/
    ├── config/ConfigManager.java      # Shared config loader (-D overridable)
    ├── context/TestContext.java       # Shared PicoContainer per-scenario state
    ├── hooks/Hooks.java               # Shared @Before / @After lifecycle
    ├── api/AuthClient.java            # Shared Admin & Client JWT login
    ├── pages/<module_folder>/         # Module-specific Page Objects
    ├── steps/<module_folder>/         # Module-specific Step Definitions
    └── runners/                       # JUnit 5 @Suite runners
```

## Running Tests
```bash
# Compile only
mvn test-compile

# Run a module's passing regression suite (example: M2)
mvn test "-Dcucumber.filter.tags=@m2 and not @known-bug"

# Run the M5 Client Registration tests
mvn test "-Dcucumber.filter.tags=@m5"

# Run only M5 API or UI tests
mvn test "-Dcucumber.filter.tags=@m5 and @api"
mvn test "-Dcucumber.filter.tags=@m5 and @ui"
mvn test '-Dcucumber.filter.tags=@m5 and @ui' -Dheadless=false

# Run API-only tests
mvn test "-Dcucumber.filter.tags=@m2 and @api"

# Run UI tests with visible Google Chrome window
mvn test "-Dcucumber.filter.tags=@m2 and @ui" -Dheadless=false
```

Reports are generated in `target/cucumber-reports/cucumber.html` and `target/cucumber-reports/cucumber.json`.

M5 registration success tests create uniquely named Client accounts that remain in the app database; run them against a test database.

## Git Workflow
- Branch off `dev` using `feature/<module>-api` or `feature/<module>-ui`.
- Keep module code inside your own module folder (`features/m2_plants`, `pages/m2_plants`, `steps/m2_plants`, etc.) to avoid merge conflicts.
- Open a Pull Request into `dev` once local Maven tests pass.
