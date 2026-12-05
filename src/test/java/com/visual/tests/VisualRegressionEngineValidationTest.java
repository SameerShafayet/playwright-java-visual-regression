package com.visual.tests;

import com.visual.engine.VisualAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Visual Regression Engine Validation")
public class VisualRegressionEngineValidationTest extends BaseVisualTest {

    @BeforeEach
    public void setupPage() {
        Path fixturePath = Paths.get("src/test/resources/fixtures/dashboard.html").toAbsolutePath();
        navigate(fixturePath.toUri().toString());
    }

    @Test
    @DisplayName("Verify that unexpected UI alteration triggers failure and produces diff output")
    public void testMismatchTriggersFailureAndGeneratesDiff() {
        // First run seeds baseline
        VisualAssert.assertLocatorMatchesBaseline(page().locator("#card-tests"), "card-tests-verification");

        // Now inject an intentional visual defect (simulate unexpected UI change)
        page().evaluate("() => { document.querySelector('#card-tests .value').innerText = '9,999'; }");

        // Expect visual regression assertion to catch the defect and fail
        AssertionError error = assertThrows(AssertionError.class, () -> {
            VisualAssert.assertLocatorMatchesBaseline(page().locator("#card-tests"), "card-tests-verification");
        });

        assertTrue(error.getMessage().contains("VISUAL REGRESSION MISMATCH DETECTED"));
        assertTrue(error.getMessage().contains("card-tests-verification"));

        // Verify that the highlighted diff image was generated on disk
        File diffFile = new File("build/visual-diff/card-tests-verification-diff.png");
        assertTrue(diffFile.exists(), "Diff image must be generated on failure");
    }
}
