package com.visual.tests;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Playwright Lifecycle Optimization Tests")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Execution(ExecutionMode.SAME_THREAD)
public class PlaywrightLifecycleOptimizationTest extends BaseVisualTest {

    private static Browser firstBrowserInstance;
    private static BrowserContext firstContextInstance;
    private static Page firstPageInstance;

    @Test
    @Order(1)
    @DisplayName("Step 1: Record initial browser, context, and page instances, then set context state")
    public void testFirstExecutionSetsState() {
        assertNotNull(browser(), "Browser should be initialized");
        assertNotNull(context(), "BrowserContext should be initialized");
        assertNotNull(page(), "Page should be initialized");

        firstBrowserInstance = browser();
        firstContextInstance = context();
        firstPageInstance = page();

        // Add a cookie to the context to test isolation
        Cookie cookie = new Cookie("qa_session_id", "test-session-xyz")
                .setDomain("localhost")
                .setPath("/");
        context().addCookies(List.of(cookie));

        List<Cookie> cookies = context().cookies();
        assertTrue(cookies.stream().anyMatch(c -> "qa_session_id".equals(c.name)),
                "Cookie should exist in the first test context");
    }

    @Test
    @Order(2)
    @DisplayName("Step 2: Confirm browser instance is reused while context and page are completely isolated")
    public void testSecondExecutionReusesBrowserAndIsolatesContext() {
        assertNotNull(firstBrowserInstance, "Previous test should have recorded browser instance");

        // Verify the browser process is reused
        assertSame(firstBrowserInstance, browser(),
                "The browser instance must be reused across tests on the same thread without cold restarts");

        // Verify that context and page are fresh instances
        assertNotSame(firstContextInstance, context(),
                "A fresh BrowserContext must be allocated for the second test");
        assertNotSame(firstPageInstance, page(),
                "A fresh Page must be allocated for the second test");

        // Verify complete isolation: cookie from previous test should not exist
        List<Cookie> cookies = context().cookies();
        assertFalse(cookies.stream().anyMatch(c -> "qa_session_id".equals(c.name)),
                "Context state (cookies) must be isolated and not leaked from the previous test");
    }
}
