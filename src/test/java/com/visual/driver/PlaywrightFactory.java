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

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class PlaywrightFactory {

    private static final Logger log = LoggerFactory.getLogger(PlaywrightFactory.class);

    private static final ThreadLocal<Playwright> playwrightTL = new ThreadLocal<>();
    private static final ThreadLocal<Browser> browserTL = new ThreadLocal<>();
    private static final ThreadLocal<BrowserContext> contextTL = new ThreadLocal<>();
    private static final ThreadLocal<Page> pageTL = new ThreadLocal<>();

    // Thread-safe tracking of all active instances for graceful JVM shutdown
    private static final Set<Browser> openBrowsers = ConcurrentHashMap.newKeySet();
    private static final Set<Playwright> openPlaywrights = ConcurrentHashMap.newKeySet();

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(PlaywrightFactory::closeAllBrowsers, "playwright-shutdown-cleanup"));
    }

    private PlaywrightFactory() {}

    /**
     * Allocates an isolated BrowserContext and Page for an individual test.
     * Reuses the current thread's running Playwright and Browser process without restarting them.
     */
    public static void initDriver() {
        FrameworkConfig cfg = ConfigManager.get();
        Browser browser = getOrCreateBrowser(cfg);

        Browser.NewContextOptions contextOptions = new Browser.NewContextOptions()
                .setViewportSize(cfg.viewportWidth(), cfg.viewportHeight())
                .setDeviceScaleFactor(cfg.deviceScaleFactor());

        BrowserContext context = browser.newContext(contextOptions);
        contextTL.set(context);

        Page page = context.newPage();
        pageTL.set(page);
    }

    /**
     * Closes the test-specific Page and BrowserContext to guarantee complete isolation
     * (clearing cookies, cache, local storage, history) while preserving the Browser process.
     */
    public static void quitDriver() {
        try {
            if (pageTL.get() != null) {
                pageTL.get().close();
            }
        } catch (Exception e) {
            log.warn("Error closing Page: {}", e.getMessage());
        } finally {
            pageTL.remove();
        }

        try {
            if (contextTL.get() != null) {
                contextTL.get().close();
            }
        } catch (Exception e) {
            log.warn("Error closing BrowserContext: {}", e.getMessage());
        } finally {
            contextTL.remove();
        }
    }

    private static Browser getOrCreateBrowser(FrameworkConfig cfg) {
        Playwright playwright = playwrightTL.get();
        if (playwright == null) {
            log.info("Creating new Playwright instance for thread: {}", Thread.currentThread().getName());
            playwright = Playwright.create();
            playwrightTL.set(playwright);
            openPlaywrights.add(playwright);
        }

        Browser browser = browserTL.get();
        if (browser == null || !browser.isConnected()) {
            log.info("Launching reusable Browser [{}] for thread: {}", cfg.browser(), Thread.currentThread().getName());
            BrowserType.LaunchOptions launchOptions = new BrowserType.LaunchOptions()
                    .setHeadless(cfg.headless());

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
            openBrowsers.add(browser);
        }
        return browser;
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

    public static Playwright getPlaywright() {
        return playwrightTL.get();
    }

    /**
     * Closes the current thread's Browser and Playwright instances.
     */
    public static void closeThreadDriver() {
        quitDriver();

        Browser browser = browserTL.get();
        if (browser != null) {
            try {
                openBrowsers.remove(browser);
                browser.close();
            } catch (Exception e) {
                log.warn("Error closing Browser for thread {}: {}", Thread.currentThread().getName(), e.getMessage());
            } finally {
                browserTL.remove();
            }
        }

        Playwright playwright = playwrightTL.get();
        if (playwright != null) {
            try {
                openPlaywrights.remove(playwright);
                playwright.close();
            } catch (Exception e) {
                log.warn("Error closing Playwright for thread {}: {}", Thread.currentThread().getName(), e.getMessage());
            } finally {
                playwrightTL.remove();
            }
        }
    }

    /**
     * Closes all active Browser and Playwright instances across all worker threads.
     */
    public static synchronized void closeAllBrowsers() {
        log.debug("Cleaning up all active Playwright browser instances...");
        for (Browser browser : openBrowsers) {
            try {
                if (browser.isConnected()) {
                    browser.close();
                }
            } catch (Exception ignored) {}
        }
        openBrowsers.clear();

        for (Playwright playwright : openPlaywrights) {
            try {
                playwright.close();
            } catch (Exception ignored) {}
        }
        openPlaywrights.clear();
    }
}
