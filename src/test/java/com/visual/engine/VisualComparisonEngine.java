package com.visual.engine;

import com.github.romankh3.image.comparison.ImageComparison;
import com.github.romankh3.image.comparison.ImageComparisonUtil;
import com.github.romankh3.image.comparison.model.ImageComparisonResult;
import com.github.romankh3.image.comparison.model.ImageComparisonState;
import com.visual.config.ConfigManager;
import com.visual.config.FrameworkConfig;
import io.qameta.allure.Allure;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

public final class VisualComparisonEngine {

    private static final Logger log = LoggerFactory.getLogger(VisualComparisonEngine.class);

    private VisualComparisonEngine() {}

    public static void compare(String snapshotName, Path actualScreenshotPath) {
        FrameworkConfig cfg = ConfigManager.get();

        Path baselineDir = Paths.get(cfg.baselineDir());
        Path diffDir = Paths.get(cfg.diffDir());

        String sanitizedName = sanitizeFilename(snapshotName);
        Path baselinePath = baselineDir.resolve(sanitizedName + ".png");
        Path diffPath = diffDir.resolve(sanitizedName + "-diff.png");

        ensureDirectoryExists(baselineDir);
        ensureDirectoryExists(diffDir);

        if (!Files.exists(baselinePath)) {
            seedBaseline(baselinePath, actualScreenshotPath, sanitizedName, false);
            return;
        }

        if (cfg.updateBaselines()) {
            seedBaseline(baselinePath, actualScreenshotPath, sanitizedName, true);
            return;
        }

        BufferedImage expectedImage = readImage(baselinePath);
        BufferedImage actualImage = readImage(actualScreenshotPath);

        ImageComparison comparison = new ImageComparison(expectedImage, actualImage, diffPath.toFile());
        comparison.setPixelToleranceLevel(cfg.pixelTolerance());
        comparison.setAllowingPercentOfDifferentPixels(cfg.differencePercentAllowed());

        ImageComparisonResult result = comparison.compareImages();

        if (result.getImageComparisonState() == ImageComparisonState.MATCH) {
            log.info("Visual MATCH for '{}' (mismatch: {}%)", sanitizedName, result.getDifferencePercent());
            attachToAllure("Baseline Reference", baselinePath);
            attachToAllure("Actual Snapshot", actualScreenshotPath);
            return;
        }

        ImageComparisonUtil.saveImage(diffPath.toFile(), result.getResult());

        attachToAllure("Expected Baseline (" + sanitizedName + ")", baselinePath);
        attachToAllure("Actual Screenshot (" + sanitizedName + ")", actualScreenshotPath);
        attachToAllure("Visual Diff (" + sanitizedName + ")", diffPath);

        String message = String.format(
                "\n================================================================================\n" +
                "VISUAL REGRESSION MISMATCH DETECTED: '%s'\n" +
                "--------------------------------------------------------------------------------\n" +
                "State               : %s\n" +
                "Difference Detected : %.4f%%\n" +
                "Allowed Threshold   : %.4f%%\n" +
                "Pixel Tolerance     : %.4f\n" +
                "Baseline Reference  : %s\n" +
                "Actual Screenshot   : %s\n" +
                "Diff Image Output   : %s\n" +
                "--------------------------------------------------------------------------------\n" +
                "ACTION REQUIRED:\n" +
                "  Review the diff image at the path above.\n" +
                "  If this visual difference is intended, update the baseline with:\n" +
                "  ./gradlew test -DupdateBaselines=true\n" +
                "================================================================================",
                sanitizedName,
                result.getImageComparisonState(),
                result.getDifferencePercent(),
                cfg.differencePercentAllowed(),
                cfg.pixelTolerance(),
                baselinePath.toAbsolutePath(),
                actualScreenshotPath.toAbsolutePath(),
                diffPath.toAbsolutePath()
        );

        throw new AssertionError(message);
    }

    private static void seedBaseline(Path baselinePath, Path actualPath, String snapshotName, boolean isUpdate) {
        try {
            Files.copy(actualPath, baselinePath, StandardCopyOption.REPLACE_EXISTING);
            String action = isUpdate ? "UPDATED" : "CREATED";
            log.info("Baseline {} for snapshot '{}' at: {}", action, snapshotName, baselinePath.toAbsolutePath());
            attachToAllure("Baseline " + action + " (" + snapshotName + ")", baselinePath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save baseline image for: " + snapshotName, e);
        }
    }

    private static BufferedImage readImage(Path path) {
        try {
            BufferedImage image = ImageIO.read(path.toFile());
            if (image == null) {
                throw new IllegalStateException("Failed to decode image from: " + path.toAbsolutePath());
            }
            return image;
        } catch (IOException e) {
            throw new RuntimeException("Error reading image file: " + path.toAbsolutePath(), e);
        }
    }

    private static void ensureDirectoryExists(Path dir) {
        try {
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to create directory: " + dir.toAbsolutePath(), e);
        }
    }

    private static String sanitizeFilename(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
    }

    private static void attachToAllure(String name, Path path) {
        try {
            if (Files.exists(path)) {
                try (InputStream stream = Files.newInputStream(path)) {
                    Allure.addAttachment(name, "image/png", stream, ".png");
                }
            }
        } catch (Exception e) {
            log.debug("Allure visual attachment skipped: {}", e.getMessage());
        }
    }
}
