package com.visual.config;

import org.aeonbits.owner.Config;

@Config.Sources({
    "system:properties",
    "system:env",
    "classpath:config.properties"
})
public interface FrameworkConfig extends Config {

    @Key("browser")
    @DefaultValue("chromium")
    String browser();

    @Key("headless")
    @DefaultValue("true")
    boolean headless();

    @Key("viewport.width")
    @DefaultValue("1280")
    int viewportWidth();

    @Key("viewport.height")
    @DefaultValue("720")
    int viewportHeight();

    @Key("device.scale.factor")
    @DefaultValue("1.0")
    double deviceScaleFactor();

    @Key("pixel.tolerance")
    @DefaultValue("0.1")
    double pixelTolerance();

    @Key("difference.percent.allowed")
    @DefaultValue("0.1")
    double differencePercentAllowed();

    @Key("update.baselines")
    @DefaultValue("false")
    boolean updateBaselines();

    @Key("baseline.dir")
    @DefaultValue("src/test/resources/baselines")
    String baselineDir();

    @Key("actual.dir")
    @DefaultValue("build/visual-actual")
    String actualDir();

    @Key("diff.dir")
    @DefaultValue("build/visual-diff")
    String diffDir();
}
