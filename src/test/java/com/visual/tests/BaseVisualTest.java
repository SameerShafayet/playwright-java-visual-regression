package com.visual.tests;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.visual.driver.PlaywrightFactory;
import com.visual.engine.VisualAssert;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.util.List;

public abstract class BaseVisualTest {

    @BeforeEach
    public void setUp() {
        PlaywrightFactory.initDriver();
    }

    @AfterEach
    public void tearDown() {
        PlaywrightFactory.quitDriver();
    }

    protected Page page() {
        return PlaywrightFactory.getPage();
    }

    protected BrowserContext context() {
        return PlaywrightFactory.getContext();
    }

    protected Browser browser() {
        return PlaywrightFactory.getBrowser();
    }

    protected void navigate(String url) {
        page().navigate(url);
    }

    protected void assertVisual(String snapshotName) {
        VisualAssert.assertPageMatchesBaseline(page(), snapshotName);
    }

    protected void assertVisual(String snapshotName, List<Locator> masks) {
        VisualAssert.assertPageMatchesBaseline(page(), snapshotName, masks);
    }

    protected void assertViewportVisual(String snapshotName) {
        VisualAssert.assertViewportMatchesBaseline(page(), snapshotName);
    }

    protected void assertComponentVisual(Locator locator, String snapshotName) {
        VisualAssert.assertLocatorMatchesBaseline(locator, snapshotName);
    }
}
