package com.visual.driver;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.visual.config.ConfigManager;
import com.visual.config.FrameworkConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PlaywrightFactory {

    private static final Logger log = LoggerFactory.getLogger(PlaywrightFactory.class);

    private static final ThreadLocal<Playwright> playwrightTL = new ThreadLocal<>();
    private static final ThreadLocal<Browser> browserTL = new ThreadLocal<>();
    private static final ThreadLocal<BrowserContext> contextTL = new ThreadLocal<>();
    private static final ThreadLocal<Page> pageTL = new ThreadLocal<>();

    private PlaywrightFactory() {}

    public static void initDriver() {
        FrameworkConfig cfg = ConfigManager.get();
        log.info("Launching Playwright instance [browser={}, headless={}]", cfg.browser(), cfg.headless());

        Playwright playwright = Playwright.create();
        playwrightTL.set(playwright);

        BrowserType.LaunchOptions launchOptions = new BrowserType.LaunchOptions()
                .setHeadless(cfg.headless());

        Browser browser;
        switch (cfg.browser().toLowerCase().trim()) {
            case "firefox":
                browser = playwright.firefox().launch(launchOptions);
                break;
            case "webkit":
                browser = playwright.webkit().launch(launchOptions);
                break;
            case "chromium":
            default:
                browser = playwright.chromium().launch(launchOptions);
                break;
        }
        browserTL.set(browser);

        Browser.NewContextOptions contextOptions = new Browser.NewContextOptions()
                .setViewportSize(cfg.viewportWidth(), cfg.viewportHeight())
                .setDeviceScaleFactor(cfg.deviceScaleFactor());

        BrowserContext context = browser.newContext(contextOptions);
        contextTL.set(context);

        Page page = context.newPage();
        pageTL.set(page);
    }

    public static Page getPage() {
        return pageTL.get();
    }

    public static BrowserContext getContext() {
        return contextTL.get();
    }

    public static Browser getBrowser() {
        return browserTL.get();
    }

    public static void quitDriver() {
        try {
            if (pageTL.get() != null) {
                pageTL.get().close();
            }
            if (contextTL.get() != null) {
                contextTL.get().close();
            }
            if (browserTL.get() != null) {
                browserTL.get().close();
            }
            if (playwrightTL.get() != null) {
                playwrightTL.get().close();
            }
        } catch (Exception e) {
            log.error("Error closing Playwright session", e);
        } finally {
            pageTL.remove();
            contextTL.remove();
            browserTL.remove();
            playwrightTL.remove();
        }
    }
}
