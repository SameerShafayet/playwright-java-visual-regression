package com.visual.tests;

import com.microsoft.playwright.Locator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@DisplayName("Visual Regression Testing Suite")
public class VisualRegressionExampleTest extends BaseVisualTest {

    private String fixtureUrl;

    @BeforeEach
    public void navigateToFixture() {
        Path fixturePath = Paths.get("src/test/resources/fixtures/dashboard.html").toAbsolutePath();
        fixtureUrl = fixturePath.toUri().toString();
        navigate(fixtureUrl);
    }

    @Test
    @DisplayName("Verify Full Page Visual Regression with Masked Dynamic Badge")
    public void testFullPageVisualWithMasking() {
        Locator dynamicSessionBadge = page().locator("#live-session-badge");
        assertVisual("dashboard-fullpage", List.of(dynamicSessionBadge));
    }

    @Test
    @DisplayName("Verify Component-Level Visual Regression on Analytics Card")
    public void testComponentVisual() {
        Locator analyticsCard = page().locator("#analytics-card");
        assertComponentVisual(analyticsCard, "component-analytics-card");
    }

    @Test
    @DisplayName("Verify Viewport Visual Snapshot")
    public void testViewportVisual() {
        assertViewportVisual("dashboard-viewport");
    }
}
