# Automated Visual Regression Testing System (Playwright + Java)

A high-performance visual regression testing framework built with **Playwright for Java**, **JUnit 5**, **Gradle (Kotlin DSL)**, and **Image Comparison**. Designed following enterprise QA automation best practices to deliver deterministic, pixel-perfect UI verification with parallel execution support.

---

## Key Features

- **Pixel-by-Pixel Diffing:** Powered by `image-comparison` with configurable pixel tolerance and difference percentage thresholds.
- **Flakiness Protection:**
  - Auto-freezes CSS animations & transitions (`ScreenshotAnimations.DISABLED`).
  - Web font loading synchronization (`document.fonts.ready`).
  - Network idle stabilization (`LoadState.NETWORKIDLE`).
  - Auto-scroll simulation to trigger lazy-loaded components.
  - Dynamic element masking (timestamps, live session badges, avatars).
- **Thread-Safe Architecture:** `ThreadLocal<Playwright>`, `BrowserContext`, and `Page` enabling isolated concurrent test runs.
- **Automated Baseline Management:** Automatic seeding for new snapshots, and quick baseline approval workflow via `-DupdateBaselines=true`.
- **Triaging & Reporting:** Generates highlighted diff images in `build/visual-diff/` and attaches Baseline, Actual, and Diff artifacts directly to **Allure** reports.

---

## Project Structure

```text
E:\Visual Regression Framework\
+-- gradlew / gradlew.bat          # Official Gradle Wrapper
+-- settings.gradle.kts           # Project settings
+-- build.gradle.kts              # Dependencies & test task configurations
+-- src/
¦   +-- test/
¦       +-- java/com/visual/
¦       ¦   +-- config/           # Type-safe configuration (Owner library)
¦       ¦   +-- driver/           # ThreadLocal Playwright factory & context lifecycle
¦       ¦   +-- engine/           # ScreenshotHelper, VisualAssert, and VisualComparisonEngine
¦       ¦   +-- tests/            # JUnit 5 test classes & assertion examples
¦       +-- resources/
¦           +-- baselines/        # Tracked "Golden" reference images (.png)
¦           +-- fixtures/         # Offline mock HTML test fixtures (e.g., dashboard.html)
¦           +-- config.properties # Default configuration properties
¦           +-- junit-platform.properties # Parallel execution configurations
¦           +-- logback.xml       # Formatted logging configuration
+-- build/
    +-- visual-actual/            # Ephemeral captured test screenshots
    +-- visual-diff/              # Highlighted red diff output images on mismatch
    +-- allure-results/           # Test execution and visual report artifacts
```

---

## 1. Opening and Importing the Project into IntelliJ IDEA

1. **Launch IntelliJ IDEA**.
2. Click **Open** (or `File -> Open...`).
3. Navigate to and select the root directory:
   ```text
   E:\Visual Regression Framework
   ```
   *(Alternatively, select the `build.gradle.kts` file and choose **Open as Project**).*
4. When prompted, select **Trust Project**.
5. IntelliJ will automatically detect the Gradle project and trigger Gradle Sync using the embedded wrapper.
6. **Verify the Project JDK:**
   - Go to `File -> Project Structure -> Project`.
   - Ensure the **SDK** is set to **Java 24** (or Java 17/21 LTS).
7. **Verify Gradle JVM:**
   - Go to `File -> Settings -> Build, Execution, Deployment -> Build Tools -> Gradle`.
   - Set **Gradle JVM** to the same Project SDK (Java 24).
   - Under **Run tests using:** choose **Gradle** or **IntelliJ IDEA** according to your preference.

---

## 2. Running Tests

### Via IntelliJ IDEA
- **Run All Tests:** Right-click on the `src/test/java` directory or `VisualRegressionExampleTest` and select `Run 'VisualRegressionExampleTest'`.
- **Run Individual Test:** Click the green play icon next to any test method (e.g., `testFullPageVisualWithMasking()`).
- **Pass VM Options in IntelliJ:**
  - Click `Edit Run Configurations...` for the test.
  - In **VM Options** (or **Script parameters** for Gradle), add your flags:
    ```text
    -Dbrowser=firefox -Dheadless=false
    ```

### Via Gradle CLI
Open PowerShell or your preferred terminal in the project directory:

```powershell
# Run the entire test suite
.\gradlew.bat test

# Run a specific test class
.\gradlew.bat test --tests "com.visual.tests.VisualRegressionExampleTest"

# Run a specific test method
.\gradlew.bat test --tests "com.visual.tests.VisualRegressionExampleTest.testFullPageVisualWithMasking"
```

---

## 3. Switching Browsers and Runtime Flags

All framework options can be passed dynamically via command-line system properties without modifying any code:

### Target Specific Browser Engines
Playwright supports **Chromium**, **Firefox**, and **WebKit** (Safari engine):
```powershell
# Run with Firefox
.\gradlew.bat test -Dbrowser=firefox

# Run with WebKit (Safari engine)
.\gradlew.bat test -Dbrowser=webkit

# Run with Chromium (default)
.\gradlew.bat test -Dbrowser=chromium
```

### Toggle Headless Mode (Watch Browser Execution)
```powershell
# Run in headed mode (opens real browser windows on screen)
.\gradlew.bat test -Dheadless=false

# Run in headless mode (default for CI/CD)
.\gradlew.bat test -Dheadless=true
```

### Combine Runtime Flags
```powershell
.\gradlew.bat test -Dbrowser=firefox -Dheadless=false
```

---

## 4. Approving and Updating Baselines

When you introduce new UI features or intentionally update the design, previous baseline images will differ from the new screenshots.

1. **Verify Mode (Default):**
   ```powershell
   .\gradlew.bat test
   ```
   If a visual change is detected, the test fails, prints the deviation details, and outputs a highlighted diff to `build/visual-diff/<snapshot-name>-diff.png`.

2. **Update / Seed Mode:**
   To approve the new visual design as the new golden reference:
   ```powershell
   .\gradlew.bat test -DupdateBaselines=true
   ```
   This automatically overwrites or creates the baseline images in `src/test/resources/baselines/`.
3. **Commit Updated Baselines:**
   Commit the newly approved `.png` files in `src/test/resources/baselines/` to Git so the whole team tests against the new baseline.

---

## 5. Generating and Viewing Allure Reports

The framework attaches the **Baseline Reference**, **Actual Screenshot**, and **Highlighted Diff Image** directly into Allure on any visual mismatch.

### Generate and Launch Report
Run Allure Command-Line (or using the installed allure tool):
```powershell
# If Allure CLI is installed on your machine:
allure serve build/allure-results

# Or generate a static HTML report:
allure generate build/allure-results -o build/allure-report --clean
allure open build/allure-report
```

If you do not have the Allure CLI installed globally:
- You can install it via Scoop/Chocolatey: `scoop install allure` or `choco install allure-commandline`.
- Standard JUnit HTML reports are always generated out-of-the-box by Gradle at:
  ```text
  build/reports/tests/test/index.html
  ```
  Open `index.html` in any browser to inspect full test results and execution traces.

---

## 6. How to Write a New Visual Regression Test

Inherit from `BaseVisualTest` and use the built-in fluent assertions:

```java
package com.visual.tests;

import com.microsoft.playwright.Locator;
import org.junit.jupiter.api.Test;
import java.util.List;

public class MyFeatureVisualTest extends BaseVisualTest {

    @Test
    public void testMyPage() {
        navigate("https://my-app.example.com");

        // 1. Full-page comparison
        assertVisual("my-app-homepage");

        // 2. Full-page with volatile elements masked (e.g. timestamps, user avatars)
        Locator liveClock = page().locator("#live-clock");
        assertVisual("my-app-homepage-masked", List.of(liveClock));

        // 3. Component-only comparison
        Locator navbar = page().locator("header.navbar");
        assertComponentVisual(navbar, "navbar-component");
    }
}
```
