package com.visual.engine;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.visual.config.ConfigManager;
import com.visual.config.FrameworkConfig;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;

public final class VisualAssert {

    private VisualAssert() {}

    public static void assertPageMatchesBaseline(Page page, String snapshotName) {
        assertPageMatchesBaseline(page, snapshotName, Collections.emptyList());
    }

    public static void assertPageMatchesBaseline(Page page, String snapshotName, List<Locator> masks) {
        FrameworkConfig cfg = ConfigManager.get();
        Path actualPath = Paths.get(cfg.actualDir()).resolve(sanitize(snapshotName) + ".png");
        ScreenshotHelper.captureFullPage(page, actualPath, masks);
        VisualComparisonEngine.compare(snapshotName, actualPath);
    }

    public static void assertViewportMatchesBaseline(Page page, String snapshotName) {
        assertViewportMatchesBaseline(page, snapshotName, Collections.emptyList());
    }

    public static void assertViewportMatchesBaseline(Page page, String snapshotName, List<Locator> masks) {
        FrameworkConfig cfg = ConfigManager.get();
        Path actualPath = Paths.get(cfg.actualDir()).resolve(sanitize(snapshotName) + ".png");
        ScreenshotHelper.captureViewport(page, actualPath, masks);
        VisualComparisonEngine.compare(snapshotName, actualPath);
    }

    public static void assertLocatorMatchesBaseline(Locator locator, String snapshotName) {
        FrameworkConfig cfg = ConfigManager.get();
        Path actualPath = Paths.get(cfg.actualDir()).resolve(sanitize(snapshotName) + ".png");
        ScreenshotHelper.captureLocator(locator, actualPath);
        VisualComparisonEngine.compare(snapshotName, actualPath);
    }

    private static String sanitize(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
    }
}
