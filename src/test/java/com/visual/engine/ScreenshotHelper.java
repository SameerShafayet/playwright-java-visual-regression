package com.visual.engine;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.ScreenshotAnimations;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class ScreenshotHelper {

    private static final Logger log = LoggerFactory.getLogger(ScreenshotHelper.class);

    private ScreenshotHelper() {}

    public static void preparePage(Page page) {
        try {
            page.waitForLoadState(LoadState.DOMCONTENTLOADED);
            page.waitForLoadState(LoadState.NETWORKIDLE);
            page.evaluate("() => document.fonts.ready");
        } catch (Exception e) {
            log.warn("Non-critical wait interruption during screenshot preparation: {}", e.getMessage());
        }
    }

    public static void stabilizeLazyContent(Page page) {
        try {
            page.evaluate("() => window.scrollTo(0, document.body.scrollHeight)");
            page.waitForTimeout(250);
            page.evaluate("() => window.scrollTo(0, 0)");
            page.waitForTimeout(150);
        } catch (Exception e) {
            log.debug("Auto-scroll stabilization skipped: {}", e.getMessage());
        }
    }

    public static void captureFullPage(Page page, Path destinationPath, List<Locator> masks) {
        ensureParentDirectory(destinationPath);
        preparePage(page);
        stabilizeLazyContent(page);

        Page.ScreenshotOptions options = new Page.ScreenshotOptions()
                .setFullPage(true)
                .setAnimations(ScreenshotAnimations.DISABLED)
                .setPath(destinationPath);

        if (masks != null && !masks.isEmpty()) {
            options.setMask(masks);
        }

        page.screenshot(options);
        log.info("Captured full-page screenshot at: {}", destinationPath);
    }

    public static void captureViewport(Page page, Path destinationPath, List<Locator> masks) {
        ensureParentDirectory(destinationPath);
        preparePage(page);

        Page.ScreenshotOptions options = new Page.ScreenshotOptions()
                .setFullPage(false)
                .setAnimations(ScreenshotAnimations.DISABLED)
                .setPath(destinationPath);

        if (masks != null && !masks.isEmpty()) {
            options.setMask(masks);
        }

        page.screenshot(options);
        log.info("Captured viewport screenshot at: {}", destinationPath);
    }

    public static void captureLocator(Locator locator, Path destinationPath) {
        ensureParentDirectory(destinationPath);
        preparePage(locator.page());

        Locator.ScreenshotOptions options = new Locator.ScreenshotOptions()
                .setAnimations(ScreenshotAnimations.DISABLED)
                .setPath(destinationPath);

        locator.screenshot(options);
        log.info("Captured locator screenshot at: {}", destinationPath);
    }

    private static void ensureParentDirectory(Path path) {
        try {
            Path parent = path.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to create screenshot directory for: " + path, e);
        }
    }
}
