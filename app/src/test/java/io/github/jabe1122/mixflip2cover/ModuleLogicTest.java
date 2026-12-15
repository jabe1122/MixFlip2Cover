package io.github.jabe1122.mixflip2cover;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.Surface;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class ModuleLogicTest {

    @Test
    public void coverDisplay_targetSpecificationAndHyperOs4Detection() {
        assertEquals("bixi", CoverDisplay.DEVICE);
        assertEquals("MIX Flip 2", CoverDisplay.TARGET_DEVICE_NAME);
        assertEquals("HyperOS 4", CoverDisplay.TARGET_SYSTEM_NAME);

        // Valid HyperOS 4 markers
        assertTrue(CoverDisplay.isHyperOs4Version("OS4.0.0.11.XOHCNXM", "", ""));
        assertTrue(CoverDisplay.isHyperOs4Version("", "OS4", ""));
        assertTrue(CoverDisplay.isHyperOs4Version("", "OS4.0", ""));
        assertTrue(CoverDisplay.isHyperOs4Version(null, null, "4"));

        // Non-HyperOS 4 markers (e.g. HyperOS 2 / HyperOS 3 / OS40 / AOSP)
        assertFalse(CoverDisplay.isHyperOs4Version("OS3.0.5.0.WOHCNXM", "OS3.0", "3"));
        assertFalse(CoverDisplay.isHyperOs4Version("OS2.0.100.0.VOHCNXM", "OS2.0", "2"));
        assertFalse(CoverDisplay.isHyperOs4Version("", "OS40.0", ""));
        assertFalse(CoverDisplay.isHyperOs4Version("", "", ""));
        assertFalse(CoverDisplay.isHyperOs4Version(null, null, null));
    }

    @Test
    public void coverDisplay_dimensionsAndRotation() {
        assertTrue(CoverDisplay.isOuterDimensions(1208, 1392));
        assertTrue(CoverDisplay.isOuterDimensions(1392, 1208));
        assertFalse(CoverDisplay.isOuterDimensions(1224, 2912));
        assertFalse(CoverDisplay.isOuterDimensions(0, 0));
        assertFalse(CoverDisplay.isOuterDimensions(-1208, 1392));

        assertTrue(CoverDisplay.isPortraitRotation(Surface.ROTATION_0));
        assertTrue(CoverDisplay.isPortraitRotation(Surface.ROTATION_180));
        assertFalse(CoverDisplay.isPortraitRotation(Surface.ROTATION_90));
        assertFalse(CoverDisplay.isPortraitRotation(Surface.ROTATION_270));

        // ROTATION_180 (normal cover portrait, camera at top-left Rect(0, 0, 398, 728)):
        // full 1208 px width at bottom, 730 px height (minTop 662 px, matching native SogouIME),
        // candidate bar inset 398 px from left to avoid the top-left camera
        assertEquals(0, CoverDisplay.coverImeSafeLeft(Surface.ROTATION_180));
        assertEquals(1208, CoverDisplay.coverImeSafeRight(Surface.ROTATION_180));
        assertEquals(1208, CoverDisplay.coverImeWidth(Surface.ROTATION_180));
        assertEquals(1392, CoverDisplay.coverImeDisplayHeight(Surface.ROTATION_180));
        assertEquals(398, CoverDisplay.coverImeCandidateLeftInset(Surface.ROTATION_180));
        assertEquals(730, CoverDisplay.coverImeMaxHeight(Surface.ROTATION_180));
        assertEquals(662, CoverDisplay.coverImeMinTop(Surface.ROTATION_180));
        assertEquals(420, CoverDisplay.coverImeDensityDpi(Surface.ROTATION_180));
        assertEquals(372, CoverDisplay.coverImeScreenWidthDp(Surface.ROTATION_180));

        // ROTATION_0 (inverted cover portrait, camera at bottom-right Rect(810, 664, 1208, 1392)):
        // left 810 px column avoids camera horizontally
        assertEquals(0, CoverDisplay.coverImeSafeLeft(Surface.ROTATION_0));
        assertEquals(810, CoverDisplay.coverImeSafeRight(Surface.ROTATION_0));
        assertEquals(810, CoverDisplay.coverImeWidth(Surface.ROTATION_0));
        assertEquals(1392, CoverDisplay.coverImeDisplayHeight(Surface.ROTATION_0));
        assertEquals(0, CoverDisplay.coverImeCandidateLeftInset(Surface.ROTATION_0));
        assertEquals(1392, CoverDisplay.coverImeMaxHeight(Surface.ROTATION_0));
        assertEquals(0, CoverDisplay.coverImeMinTop(Surface.ROTATION_0));
        assertEquals(340, CoverDisplay.coverImeDensityDpi(Surface.ROTATION_0));
        assertEquals(372, CoverDisplay.coverImeScreenWidthDp(Surface.ROTATION_0));
        assertEquals(655, CoverDisplay.coverImeScreenHeightDp(Surface.ROTATION_0));

        // ROTATION_90 (camera at top-right Rect(664, 0, 1392, 398)): full 1392 px width at bottom, minTop 398 px
        assertEquals(0, CoverDisplay.coverImeSafeLeft(Surface.ROTATION_90));
        assertEquals(1392, CoverDisplay.coverImeSafeRight(Surface.ROTATION_90));
        assertEquals(1392, CoverDisplay.coverImeWidth(Surface.ROTATION_90));
        assertEquals(1208, CoverDisplay.coverImeDisplayHeight(Surface.ROTATION_90));
        assertEquals(810, CoverDisplay.coverImeMaxHeight(Surface.ROTATION_90));
        assertEquals(398, CoverDisplay.coverImeMinTop(Surface.ROTATION_90));

        // ROTATION_270 (camera at bottom-left Rect(0, 810, 728, 1208)): right 664 px column [728, 1392]
        assertEquals(728, CoverDisplay.coverImeSafeLeft(Surface.ROTATION_270));
        assertEquals(1392, CoverDisplay.coverImeSafeRight(Surface.ROTATION_270));
        assertEquals(664, CoverDisplay.coverImeWidth(Surface.ROTATION_270));
        assertEquals(1208, CoverDisplay.coverImeDisplayHeight(Surface.ROTATION_270));

        // Top pull-down split: left 1/3 (< 402.67 px) opens Notification Shade, right 2/3 (>= 402.67 px) opens Control Center
        assertEquals(1208 / 3f, CoverDisplay.controlCenterSplitX(1208), 0.01f);
        assertEquals(1208 / 3f, CoverDisplay.controlCenterSplitX(0), 0.01f);
        assertFalse(CoverDisplay.isControlCenterPull(0f, 1208));
        assertFalse(CoverDisplay.isControlCenterPull(200f, 1208));
        assertFalse(CoverDisplay.isControlCenterPull(402f, 1208));
        assertTrue(CoverDisplay.isControlCenterPull(403f, 1208));
        assertTrue(CoverDisplay.isControlCenterPull(604f, 1208));
        assertTrue(CoverDisplay.isControlCenterPull(810f, 1208));
        assertTrue(CoverDisplay.isControlCenterPull(1207f, 1208));
    }

    @Test
    public void frameworkPolicy_coverDisplayAndEligibility() {
        assertTrue(FrameworkPolicy.coverDisplay("local:4630946545580055170", 1208, 1392));
        assertTrue(FrameworkPolicy.coverDisplay("local:1", 1392, 1208));
        assertFalse(FrameworkPolicy.coverDisplay(null, 1208, 1392));
        assertFalse(FrameworkPolicy.coverDisplay("virtual:cast", 1208, 1392));
        assertFalse(FrameworkPolicy.coverDisplay("local:0", 1224, 2912));

        // Eligible application window on cover display
        assertTrue(FrameworkPolicy.eligible("local:1", 1208, 1392, 1, true, 1));
        assertTrue(FrameworkPolicy.eligible("local:1", 1208, 1392, 2, true, 0));
        assertTrue(FrameworkPolicy.eligible("local:1", 1208, 1392, 1000, true, 6));

        // Non-activity or system window or unsupported windowing mode
        assertFalse(FrameworkPolicy.eligible("local:1", 1208, 1392, 1, false, 1));
        assertFalse(FrameworkPolicy.eligible("local:1", 1208, 1392, 2000, true, 1));
        assertFalse(FrameworkPolicy.eligible("local:1", 1208, 1392, 1, true, 5));
    }

    @Test
    public void frameworkPolicy_filteredTypesAndNativeFullscreen() {
        int statusBars = 1;
        int navBars = 2;
        assertEquals(navBars, FrameworkPolicy.filteredTypes(statusBars | navBars, statusBars));
        assertEquals(0, FrameworkPolicy.filteredTypes(statusBars, statusBars));

        assertFalse(FrameworkPolicy.nativeFullscreen(0, true, true)); // home is never treated as fullscreen app
        assertTrue(FrameworkPolicy.nativeFullscreen(statusBars, true, false)); // FLAG_FULLSCREEN set
        assertTrue(FrameworkPolicy.nativeFullscreen(navBars, false, false)); // statusBar not requested
        assertFalse(FrameworkPolicy.nativeFullscreen(statusBars | navBars, false, false)); // normal app
    }

    @Test
    public void liveIslandGeometry_compactAndRotated() {
        LiveIslandGeometry.Box box = LiveIslandGeometry.compact(240, 18, 300, 300);
        assertNotNull(box);
        assertTrue(box.left() >= CoverDisplay.CAMERA_LEFT);
        assertTrue(box.right() <= CoverDisplay.WIDTH);
        assertTrue(box.top() >= 258);
        assertTrue(box.bottom() <= CoverDisplay.CAMERA_TOP - 18);
        assertEquals(box.width(), box.height());

        // Invalid parameters return null
        assertNull(LiveIslandGeometry.compact(240, 18, 0, 300));
        assertNull(LiveIslandGeometry.compact(240, 18, 300, -1));
        assertNull(LiveIslandGeometry.compact(CoverDisplay.CAMERA_TOP, 18, 300, 300));
        assertNull(LiveIslandGeometry.compact(240, 300, 300, 300));

        // Rotations preserve dimensions and handle null/invalid rotation safely
        assertNull(LiveIslandGeometry.rotated(null, 0));
        assertNull(LiveIslandGeometry.rotated(box, 99));
        assertEquals(box, LiveIslandGeometry.rotated(box, 0));

        LiveIslandGeometry.Box r180 = LiveIslandGeometry.rotated(box, 2);
        assertNotNull(r180);
        assertEquals(box.width(), r180.width());
        assertEquals(box.height(), r180.height());
        assertEquals(CoverDisplay.WIDTH - box.right(), r180.left());
        assertEquals(CoverDisplay.HEIGHT - box.bottom(), r180.top());
    }

    @Test
    public void appHeaderSpace_paddingTopEdgeCases() {
        assertEquals(20, AppHeaderSpace.paddingTop(20, 100, 100, 56)); // zero overlap
        assertEquals(20, AppHeaderSpace.paddingTop(20, 120, 100, 0));  // invalid toolbarHeight
        assertEquals(40, AppHeaderSpace.paddingTop(20, 140, 100, 56)); // 40px overlap > 20px native
        assertEquals(50, AppHeaderSpace.paddingTop(50, 140, 100, 56)); // nativePadding already larger
        assertEquals(20, AppHeaderSpace.paddingTop(20, 300, 100, 56)); // overlap exceeds toolbar + 30px
    }

    @Test
    public void mainActivity_resolveDependencies() {
        Map<String, Boolean> base = new HashMap<>();
        base.put(ModuleConfig.KEY_PANEL, true);
        base.put(ModuleConfig.KEY_LIVE_ISLAND, true);
        base.put(ModuleConfig.KEY_IMMERSIVE, true);
        base.put(ModuleConfig.KEY_UNIVERSAL_COMPAT, true);
        base.put(ModuleConfig.KEY_BATTERY_NUMBER, true);
        base.put(ModuleConfig.KEY_DUAL_SIM, true);

        // Turning off Live Island must also turn off Panel and its children (Battery Number & Dual SIM)
        Map<String, Boolean> offIsland = MainActivity.resolveDependencies(base, ModuleConfig.KEY_LIVE_ISLAND, false);
        assertEquals(Boolean.FALSE, offIsland.get(ModuleConfig.KEY_LIVE_ISLAND));
        assertEquals(Boolean.FALSE, offIsland.get(ModuleConfig.KEY_PANEL));
        assertEquals(Boolean.FALSE, offIsland.get(ModuleConfig.KEY_BATTERY_NUMBER));
        assertEquals(Boolean.FALSE, offIsland.get(ModuleConfig.KEY_DUAL_SIM));

        // Turning on Battery Number when Panel & Island are off must turn on Panel and Live Island
        Map<String, Boolean> allOff = new HashMap<>();
        allOff.put(ModuleConfig.KEY_PANEL, false);
        allOff.put(ModuleConfig.KEY_LIVE_ISLAND, false);
        allOff.put(ModuleConfig.KEY_IMMERSIVE, false);
        allOff.put(ModuleConfig.KEY_UNIVERSAL_COMPAT, false);
        allOff.put(ModuleConfig.KEY_BATTERY_NUMBER, false);
        allOff.put(ModuleConfig.KEY_DUAL_SIM, false);

        Map<String, Boolean> onBattery = MainActivity.resolveDependencies(allOff, ModuleConfig.KEY_BATTERY_NUMBER, true);
        assertEquals(Boolean.TRUE, onBattery.get(ModuleConfig.KEY_BATTERY_NUMBER));
        assertEquals(Boolean.TRUE, onBattery.get(ModuleConfig.KEY_PANEL));
        assertEquals(Boolean.TRUE, onBattery.get(ModuleConfig.KEY_LIVE_ISLAND));

        // Turning on Immersive turns on Universal Compat; turning off Immersive turns off Universal Compat
        Map<String, Boolean> onImmersive = MainActivity.resolveDependencies(allOff, ModuleConfig.KEY_IMMERSIVE, true);
        assertEquals(Boolean.TRUE, onImmersive.get(ModuleConfig.KEY_IMMERSIVE));
        assertEquals(Boolean.TRUE, onImmersive.get(ModuleConfig.KEY_UNIVERSAL_COMPAT));

        Map<String, Boolean> offImmersive = MainActivity.resolveDependencies(base, ModuleConfig.KEY_IMMERSIVE, false);
        assertEquals(Boolean.FALSE, offImmersive.get(ModuleConfig.KEY_IMMERSIVE));
        assertEquals(Boolean.FALSE, offImmersive.get(ModuleConfig.KEY_UNIVERSAL_COMPAT));
    }

    @Test
    public void appCompatibility_supportsPackageFiltering() {
        assertFalse(AppCompatibility.supports(null));
        assertFalse(AppCompatibility.supports(""));
        assertFalse(AppCompatibility.supports("android"));
        assertFalse(AppCompatibility.supports("com.android.systemui"));
        assertFalse(AppCompatibility.supports("com.miui.home"));
        assertFalse(AppCompatibility.supports("io.github.jabe1122.mixflip2cover"));

        assertTrue(AppCompatibility.supports("com.miui.fliphome"));
        assertTrue(AppCompatibility.supports("com.xiaomi.calendar"));
        assertTrue(AppCompatibility.supports("com.tencent.mm"));
        assertTrue(AppCompatibility.supports("com.netease.cloudmusic"));
        assertTrue(AppCompatibility.supports(AppCompatibility.VOICEASSIST_PKG));

        assertTrue(AppCompatibility.hasDedicatedInProcessAdapter("com.tencent.mm"));
        assertTrue(AppCompatibility.hasDedicatedInProcessAdapter("com.tencent.mobileqq"));
        assertTrue(AppCompatibility.hasDedicatedInProcessAdapter(AppCompatibility.VOICEASSIST_PKG));
        assertFalse(AppCompatibility.hasDedicatedInProcessAdapter("com.umetrip.android.msky.app"));

        assertTrue(AppCompatibility.isPackerClassName("com.stub.StubApp"));
        assertTrue(AppCompatibility.isPackerClassName("com.secneo.apkwrapper.AW"));
        assertTrue(AppCompatibility.isPackerClassName("s.h.e.l.l.S"));
        assertFalse(AppCompatibility.isPackerClassName("android.app.Application"));
        assertFalse(AppCompatibility.isPackerClassName(null));

        assertTrue(AppCompatibility.isPackerLibraryName("libjiagu_64.so"));
        assertTrue(AppCompatibility.isPackerLibraryName("libDexHelper.so"));
        assertFalse(AppCompatibility.isPackerLibraryName("libc++_shared.so"));
        assertFalse(AppCompatibility.isPackerLibraryName("libnesec.so"));

        android.content.pm.ApplicationInfo packedInfo = new android.content.pm.ApplicationInfo();
        packedInfo.packageName = "com.umetrip.android.msky.app";
        packedInfo.className = "com.stub.StubApp";
        assertTrue(AppCompatibility.isPackedOrProtectedApp(packedInfo));

        android.content.pm.ApplicationInfo normalInfo = new android.content.pm.ApplicationInfo();
        normalInfo.packageName = "com.example.normal";
        normalInfo.className = "com.example.normal.App";
        assertFalse(AppCompatibility.isPackedOrProtectedApp(normalInfo));
    }

    @Test
    public void appCompatibility_metricsAndConfigClassification() {
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        dm.widthPixels = 810;
        dm.heightPixels = 1392;
        dm.densityDpi = 340;
        assertTrue(AppCompatibility.isModuleOverriddenMetrics(dm));
        assertTrue(AppCompatibility.isCoverSizedMetrics(dm));

        dm.widthPixels = 1208;
        dm.heightPixels = 1392;
        dm.densityDpi = 420;
        assertTrue(AppCompatibility.isModuleOverriddenMetrics(dm));
        assertTrue(AppCompatibility.isCoverSizedMetrics(dm));

        dm.widthPixels = 1208;
        dm.heightPixels = 1392;
        dm.densityDpi = 520;
        assertTrue(AppCompatibility.isModuleOverriddenMetrics(dm));
        assertTrue(AppCompatibility.isCoverSizedMetrics(dm));

        // Cover-scaled system metrics (370 dpi) and ProcessCompatController 0.8x bounds (1011x1740 @ 416 dpi)
        // are cover-sized (so restoreOverrides replaces them on unfold) but not module-overridden
        dm.densityDpi = 370;
        assertFalse(AppCompatibility.isModuleOverriddenMetrics(dm));
        assertTrue(AppCompatibility.isCoverSizedMetrics(dm));

        dm.widthPixels = 1011;
        dm.heightPixels = 1740;
        dm.densityDpi = 416;
        assertFalse(AppCompatibility.isModuleOverriddenMetrics(dm));
        assertTrue(AppCompatibility.isCoverSizedMetrics(dm));

        // Inner screen metrics (1224x2912 @ 460 dpi) are neither cover-sized nor module-overridden
        dm.widthPixels = 1224;
        dm.heightPixels = 2912;
        dm.densityDpi = 460;
        assertFalse(AppCompatibility.isModuleOverriddenMetrics(dm));
        assertFalse(AppCompatibility.isCoverSizedMetrics(dm));

        android.content.res.Configuration cfg = new android.content.res.Configuration();
        cfg.densityDpi = 420;
        cfg.screenWidthDp = 372;
        cfg.screenHeightDp = 530;
        assertTrue(AppCompatibility.isModuleOverriddenConfig(cfg));
        assertTrue(AppCompatibility.isCoverSizedConfig(cfg));

        cfg.densityDpi = 340;
        cfg.screenWidthDp = 372;
        cfg.screenHeightDp = 655;
        assertTrue(AppCompatibility.isModuleOverriddenConfig(cfg));
        assertTrue(AppCompatibility.isCoverSizedConfig(cfg));

        cfg.densityDpi = 520;
        cfg.screenWidthDp = 372;
        cfg.screenHeightDp = 428;
        assertTrue(AppCompatibility.isModuleOverriddenConfig(cfg));
        assertTrue(AppCompatibility.isCoverSizedConfig(cfg));

        // Inner screen configuration (1224x2912 @ 460 dpi -> ~425x1012 dp)
        cfg.densityDpi = 460;
        cfg.screenWidthDp = 425;
        cfg.screenHeightDp = 1012;
        assertFalse(AppCompatibility.isModuleOverriddenConfig(cfg));
        assertFalse(AppCompatibility.isCoverSizedConfig(cfg));
    }

    @Test
    public void appCompatibility_overrideAndRestorePreservesInnerScreenOnUnfold() {
        // 1. Cover-to-cover restoration (leaving native cover activity back to scaled cover activity)
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        dm.widthPixels = 1208;
        dm.heightPixels = 1392;
        dm.densityDpi = 370;
        dm.density = 370 / 160f;
        dm.scaledDensity = dm.density;

        AppCompatibility.overrideMetrics(dm, CoverDisplay.WIDTH, CoverDisplay.HEIGHT, CoverDisplay.DENSITY_DPI);
        assertEquals(520, dm.densityDpi);
        AppCompatibility.restoreOverrides(true);
        assertEquals(1208, dm.widthPixels);
        assertEquals(1392, dm.heightPixels);
        assertEquals(370, dm.densityDpi);

        // 2. Cover-to-inner unfold when Android has already updated dm in place to inner screen (1224x2912 @ 460 dpi)
        AppCompatibility.overrideMetrics(dm, CoverDisplay.WIDTH, CoverDisplay.HEIGHT, CoverDisplay.DENSITY_DPI);
        assertEquals(520, dm.densityDpi);
        dm.widthPixels = 1224;
        dm.heightPixels = 2912;
        dm.densityDpi = 460;
        dm.density = 460 / 160f;
        AppCompatibility.restoreOverrides(false);
        assertEquals(1224, dm.widthPixels);
        assertEquals(2912, dm.heightPixels);
        assertEquals(460, dm.densityDpi);

        // 3. Cover-to-inner unfold when getDisplayMetrics() hook runs after Android updates dm to inner screen
        // but before outerProcess flips to false: snapshot updates to inner screen and restores cleanly
        dm.widthPixels = 1208;
        dm.heightPixels = 1392;
        dm.densityDpi = 370;
        dm.density = 370 / 160f;
        AppCompatibility.overrideMetrics(dm, 810, 1392, 340);
        // Simulate Android updating dm to inner screen on unfold while imeCoverActive is still true
        dm.widthPixels = 1224;
        dm.heightPixels = 2912;
        dm.densityDpi = 460;
        dm.density = 460 / 160f;
        AppCompatibility.overrideMetrics(dm, 810, 1392, 340);
        assertEquals(810, dm.widthPixels);
        AppCompatibility.restoreOverrides(false);
        assertEquals(1224, dm.widthPixels);
        assertEquals(2912, dm.heightPixels);
        assertEquals(460, dm.densityDpi);
    }

    @Test
    public void coverContinuityWhitelist_allowsAllPackagesByDefault() {
        assertTrue(ModuleConfig.allowAllCoverApps());
        assertTrue(ModuleConfig.directOpenCoverNotifications());
        SystemUiEntry.CoverContinuityWhitelist list = new SystemUiEntry.CoverContinuityWhitelist(
                java.util.List.of("com.tencent.mm"));
        assertTrue(list.contains("com.tencent.mm"));
        assertTrue(list.contains("com.eg.android.AlipayGphone"));
        assertTrue(list.contains("com.xingin.xhs"));
    }

    @Test
    public void coverNotificationTop_compactsCoverHeaderAndHeadsUpOnlyOnOuterScreen() {
        // Cover notification header height (245px native) trims 65px top blank space -> 180px
        assertEquals(180f, CoverNotificationTop.adjustCombinedHeaderHeight(245f, true, true, false), 0.01f);
        // Control center header layout remains untouched (245px)
        assertEquals(245f, CoverNotificationTop.adjustCombinedHeaderHeight(245f, true, true, true), 0.01f);
        // Inner screen or disabled state remains untouched
        assertEquals(245f, CoverNotificationTop.adjustCombinedHeaderHeight(245f, true, false, false), 0.01f);
        assertEquals(245f, CoverNotificationTop.adjustCombinedHeaderHeight(245f, false, true, false), 0.01f);

        // Cover heads-up top inset clamps from 138px (114px status bar + padding) to 18px
        assertEquals(CoverGeometry.EDGE_INSET, CoverNotificationTop.adjustHeadsUpInset(138, true, true));
        assertEquals(138, CoverNotificationTop.adjustHeadsUpInset(138, true, false));
        assertEquals(138, CoverNotificationTop.adjustHeadsUpInset(138, false, true));

        // Live fold/rotation dimension check rejects inner screen and cover landscape
        assertTrue(CoverNotificationTop.isOuterPortraitMetrics(
                1208, 1392, android.content.res.Configuration.ORIENTATION_PORTRAIT));
        assertFalse(CoverNotificationTop.isOuterPortraitMetrics(
                1392, 1208, android.content.res.Configuration.ORIENTATION_LANDSCAPE));
        assertFalse(CoverNotificationTop.isOuterPortraitMetrics(
                1224, 2912, android.content.res.Configuration.ORIENTATION_PORTRAIT));
    }

    @Test
    public void panelMotion_pullDownSplitGatesAndContinuousDeltaX() {
        // Only starts from top status bar strip when neither panel is already expanded
        assertTrue(PanelMotion.shouldStartPullDownSplit(true, true, false, false, 12f));
        assertTrue(PanelMotion.shouldStartPullDownSplit(true, true, false, false, 114f));
        assertFalse(PanelMotion.shouldStartPullDownSplit(true, true, false, false, 115f));
        assertFalse(PanelMotion.shouldStartPullDownSplit(true, true, false, false, 520f));
        assertFalse(PanelMotion.shouldStartPullDownSplit(true, true, true, false, 20f));
        assertFalse(PanelMotion.shouldStartPullDownSplit(true, true, false, true, 20f));
        assertFalse(PanelMotion.shouldStartPullDownSplit(true, false, false, false, 20f));

        // Left 1/3 (< 402.67px) has zero artificial X shift
        assertEquals(0f, PanelMotion.computePullDownDeltaX(180f, 1208), 0.01f);
        assertEquals(0f, PanelMotion.computePullDownDeltaX(400f, 1208), 0.01f);

        // Middle-right [403..700] shifts smoothly into Control Center zone (>= 701px)
        float d420 = PanelMotion.computePullDownDeltaX(420f, 1208);
        assertEquals(701f, 420f + d420, 0.01f);
        float d600 = PanelMotion.computePullDownDeltaX(600f, 1208);
        assertEquals(701f, 600f + d600, 0.01f);

        // Far-right (>= 701px) is already in Control Center zone: zero pull-back offset!
        assertEquals(0f, PanelMotion.computePullDownDeltaX(850f, 1208), 0.01f);
        assertEquals(0f, PanelMotion.computePullDownDeltaX(1080f, 1208), 0.01f);

        // Landscape cover (1392px wide): threshold 464px, minControlX = round(1392*0.58) = 807px
        assertEquals(0f, PanelMotion.computePullDownDeltaX(320f, 1392), 0.01f);
        assertEquals(807f, 500f + PanelMotion.computePullDownDeltaX(500f, 1392), 0.01f);
        assertEquals(0f, PanelMotion.computePullDownDeltaX(1100f, 1392), 0.01f);
    }

    @Test
    public void systemBarMask_andModLogTagCoverage() {
        assertEquals(1208, SystemBarMask.coverTouchableTopWidth(android.view.Surface.ROTATION_0));
        assertEquals(1208, SystemBarMask.coverTouchableTopWidth(android.view.Surface.ROTATION_180));
        assertEquals(1392, SystemBarMask.coverTouchableTopWidth(android.view.Surface.ROTATION_90));
        assertEquals(1392, SystemBarMask.coverTouchableTopWidth(android.view.Surface.ROTATION_270));

        java.util.Set<String> tags = new java.util.HashSet<>(java.util.Arrays.asList(ModLog.LOGCAT_TAGS));
        assertTrue(tags.contains("MF2C.NotifTop:V"));
        assertTrue(tags.contains("MF2C.Panel:V"));
        assertTrue(tags.contains("MF2C.Gesture:V"));
        assertTrue(tags.contains("MF2C.Mask:V"));
        assertTrue(tags.contains("MF2C.WidgetFit:V"));
        assertEquals("*:S", ModLog.LOGCAT_TAGS[ModLog.LOGCAT_TAGS.length - 1]);
    }

    @Test
    public void voiceAssistCoverCutout_restoresOuterCutoutAndClearsCameraAndOrb() {
        assertEquals(398, CoverDisplay.CAMERA_CUTOUT_INSET);
        assertTrue(AppCompatibility.ADAPTED_APP_SCOPE.contains(AppCompatibility.VOICEASSIST_PKG));

        // Cutout bounds & safe insets match HyperOS @bind_right_cutout across all 4 rotations
        assertArrayEquals(new int[]{810, 664, 1208, 1392}, CoverDisplay.outerCutoutBounds(Surface.ROTATION_0));
        assertArrayEquals(new int[]{0, 0, 398, 0}, CoverDisplay.outerCutoutSafeInsets(Surface.ROTATION_0));

        assertArrayEquals(new int[]{0, 0, 398, 728}, CoverDisplay.outerCutoutBounds(Surface.ROTATION_180));
        assertArrayEquals(new int[]{398, 0, 0, 0}, CoverDisplay.outerCutoutSafeInsets(Surface.ROTATION_180));

        assertArrayEquals(new int[]{664, 0, 1392, 398}, CoverDisplay.outerCutoutBounds(Surface.ROTATION_90));
        assertArrayEquals(new int[]{0, 398, 0, 0}, CoverDisplay.outerCutoutSafeInsets(Surface.ROTATION_90));

        assertArrayEquals(new int[]{0, 810, 728, 1208}, CoverDisplay.outerCutoutBounds(Surface.ROTATION_270));
        assertArrayEquals(new int[]{0, 0, 0, 398}, CoverDisplay.outerCutoutSafeInsets(Surface.ROTATION_270));

        // Cutout exposure gate: active only for floating overlay on outer display when enabled
        assertTrue(AppCompatibility.shouldExposeVoiceAssistCoverCutout(true, true, false, true, true));
        assertFalse(AppCompatibility.shouldExposeVoiceAssistCoverCutout(true, false, false, true, true)); // inner display
        assertFalse(AppCompatibility.shouldExposeVoiceAssistCoverCutout(true, true, true, true, true));  // 810px compat Activity
        assertFalse(AppCompatibility.shouldExposeVoiceAssistCoverCutout(true, true, false, false, true)); // global off
        assertFalse(AppCompatibility.shouldExposeVoiceAssistCoverCutout(true, true, false, true, false)); // per-app off
        assertFalse(AppCompatibility.shouldExposeVoiceAssistCoverCutout(false, true, false, true, true)); // other package

        // Downstream Super XiaoAi capsule_ready (696px wide, 52px outer margin) placement check:
        int capsuleWidth = 696;
        int baseEdgePx = 52;
        int[] rot0Insets = CoverDisplay.outerCutoutSafeInsets(Surface.ROTATION_0);
        int rot0Left = Math.max(baseEdgePx, rot0Insets[0])
                + (CoverDisplay.WIDTH - Math.max(baseEdgePx, rot0Insets[0]) - Math.max(baseEdgePx, rot0Insets[2]) - capsuleWidth) / 2;
        int rot0Right = rot0Left + capsuleWidth;
        assertEquals(83, rot0Left);
        assertEquals(779, rot0Right);
        assertTrue(rot0Right < CoverDisplay.CAMERA_LEFT);          // clears [810..1208] camera column
        assertTrue(rot0Right < CoverGeometry.PANEL_CENTER_X - 88); // clears Status Orb [921..1097]

        int[] rot180Insets = CoverDisplay.outerCutoutSafeInsets(Surface.ROTATION_180);
        int rot180Left = Math.max(baseEdgePx, rot180Insets[0])
                + (CoverDisplay.WIDTH - Math.max(baseEdgePx, rot180Insets[0]) - Math.max(baseEdgePx, rot180Insets[2]) - capsuleWidth) / 2;
        int rot180Right = rot180Left + capsuleWidth;
        assertEquals(429, rot180Left);
        assertEquals(1125, rot180Right);
        assertTrue(rot180Left > CoverDisplay.CAMERA_CUTOUT_INSET); // clears [0..398] top-left camera
        assertTrue(rot180Right < CoverDisplay.WIDTH);
    }

    @Test
    public void appCompatibility_weakIdentityMapRestoresMoreThan64OverriddenMetricsAndConfigs() throws Exception {
        final int count = 100; // > old 64-entry hard cap
        android.util.DisplayMetrics[] metricsList = new android.util.DisplayMetrics[count];
        for (int i = 0; i < count; i++) {
            android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
            dm.widthPixels = 1208;
            dm.heightPixels = 1392;
            dm.densityDpi = 370;
            dm.density = 370 / 160f;
            dm.scaledDensity = dm.density * (1.0f + (i % 3) * 0.1f);
            metricsList[i] = dm;
            AppCompatibility.overrideMetrics(dm, 810, 1392, 340);
            assertEquals(810, dm.widthPixels);
            assertEquals(340, dm.densityDpi);
        }

        // Every single one of the 100 instances (including 65th..100th) must restore cleanly
        AppCompatibility.restoreOverrides(true);
        for (int i = 0; i < count; i++) {
            assertEquals("metrics[" + i + "] width", 1208, metricsList[i].widthPixels);
            assertEquals("metrics[" + i + "] height", 1392, metricsList[i].heightPixels);
            assertEquals("metrics[" + i + "] dpi", 370, metricsList[i].densityDpi);
        }

        // Also verify >64 Configuration snapshots are retained without silent cap truncation
        android.content.res.Configuration[] configs = new android.content.res.Configuration[count];
        for (int i = 0; i < count; i++) {
            android.content.res.Configuration cfg = new android.content.res.Configuration();
            cfg.densityDpi = 460;
            cfg.screenWidthDp = 425;
            cfg.screenHeightDp = 1012;
            configs[i] = cfg;
            AppCompatibility.rememberConfig(cfg);
        }
        java.lang.reflect.Field mapField = AppCompatibility.class.getDeclaredField("overriddenOriginals");
        mapField.setAccessible(true);
        Object weakMap = mapField.get(null);
        java.lang.reflect.Method snapshotMethod = weakMap.getClass().getDeclaredMethod("entriesSnapshot");
        snapshotMethod.setAccessible(true);
        java.util.List<?> entries = (java.util.List<?>) snapshotMethod.invoke(weakMap);
        java.util.Set<Object> keys = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (Object obj : entries) {
            java.util.Map.Entry<?, ?> entry = (java.util.Map.Entry<?, ?>) obj;
            keys.add(entry.getKey());
        }
        for (int i = 0; i < count; i++) {
            assertTrue("configs[" + i + "] must remain tracked beyond 64 entries", keys.contains(configs[i]));
        }
    }

    @Test
    public void launcherPullDown_rotationAwareDimensionsAndPortraitCameraColumn() {
        // Portrait rotations (0 and 180) keep 1208x1392 logical cover viewport
        assertEquals(1208, LauncherPullDown.logicalDisplayWidth(Surface.ROTATION_0));
        assertEquals(1392, LauncherPullDown.logicalDisplayHeight(Surface.ROTATION_0));
        assertEquals(1208, LauncherPullDown.logicalDisplayWidth(Surface.ROTATION_180));
        assertEquals(1392, LauncherPullDown.logicalDisplayHeight(Surface.ROTATION_180));

        // Landscape rotations (90 and 270) transpose logical cover viewport to 1392x1208
        assertEquals(1392, LauncherPullDown.logicalDisplayWidth(Surface.ROTATION_90));
        assertEquals(1208, LauncherPullDown.logicalDisplayHeight(Surface.ROTATION_90));
        assertEquals(1392, LauncherPullDown.logicalDisplayWidth(Surface.ROTATION_270));
        assertEquals(1208, LauncherPullDown.logicalDisplayHeight(Surface.ROTATION_270));

        // ROTATION_0: camera/widget column is right [810, 1208); left app grid [0, 810) is NOT camera column
        assertFalse(LauncherPullDown.isInPortraitCameraColumn(0f, Surface.ROTATION_0));
        assertFalse(LauncherPullDown.isInPortraitCameraColumn(400f, Surface.ROTATION_0));
        assertFalse(LauncherPullDown.isInPortraitCameraColumn(809.9f, Surface.ROTATION_0));
        assertTrue(LauncherPullDown.isInPortraitCameraColumn(810f, Surface.ROTATION_0));
        assertTrue(LauncherPullDown.isInPortraitCameraColumn(1150f, Surface.ROTATION_0));

        // ROTATION_180: camera/widget column is left [0, 398); right app grid [398, 1208) must NOT hijack list scroll
        assertTrue(LauncherPullDown.isInPortraitCameraColumn(0f, Surface.ROTATION_180));
        assertTrue(LauncherPullDown.isInPortraitCameraColumn(200f, Surface.ROTATION_180));
        assertTrue(LauncherPullDown.isInPortraitCameraColumn(397.9f, Surface.ROTATION_180));
        assertFalse(LauncherPullDown.isInPortraitCameraColumn(398f, Surface.ROTATION_180));
        assertFalse(LauncherPullDown.isInPortraitCameraColumn(810f, Surface.ROTATION_180));
        assertFalse(LauncherPullDown.isInPortraitCameraColumn(1150f, Surface.ROTATION_180));

        // Landscape rotations (90 and 270) have no portrait camera column shortcut
        assertFalse(LauncherPullDown.isInPortraitCameraColumn(100f, Surface.ROTATION_90));
        assertFalse(LauncherPullDown.isInPortraitCameraColumn(1000f, Surface.ROTATION_90));
        assertFalse(LauncherPullDown.isInPortraitCameraColumn(100f, Surface.ROTATION_270));
        assertFalse(LauncherPullDown.isInPortraitCameraColumn(1000f, Surface.ROTATION_270));
    }

    @Test
    public void pinnedAppsWidget_parseSerializeAndPackageRelevanceFiltering() throws Exception {
        try {
            // Order preservation, deduplication, FlipHome exclusion, whitespace trimming, and 4-app cap
            java.util.List<String> parsed = ModuleConfig.parsePinnedApps(
                    " com.tencent.mm , com.miui.fliphome, com.android.settings, com.tencent.mm, "
                            + "com.netease.cloudmusic, com.sankuai.meituan, com.xiaomi.shop ");
            assertEquals(
                    java.util.List.of(
                            "com.tencent.mm",
                            "com.android.settings",
                            "com.netease.cloudmusic",
                            "com.sankuai.meituan"),
                    parsed);
            assertEquals(
                    "com.tencent.mm,com.android.settings,com.netease.cloudmusic,com.sankuai.meituan",
                    ModuleConfig.serializePinnedApps(parsed));
            assertTrue(ModuleConfig.parsePinnedApps(null).isEmpty());
            assertTrue(ModuleConfig.parsePinnedApps(" , com.miui.fliphome , ").isEmpty());
            assertEquals("", ModuleConfig.serializePinnedApps(java.util.Collections.emptyList()));

            // Package relevance filtering for ACTION_PACKAGE_CHANGED spam suppression
            java.lang.reflect.Method isRelevant = PinnedAppsWidget.class.getDeclaredMethod(
                    "isPackageRelevantToWidget", String.class);
            isRelevant.setAccessible(true);

            ModuleConfig.overridePinnedWidget(true, "com.tencent.mm,com.android.settings");
            assertTrue(ModuleConfig.hasPinnedWidgetApps());
            assertEquals(Boolean.TRUE, isRelevant.invoke(null, "com.tencent.mm"));
            assertEquals(Boolean.TRUE, isRelevant.invoke(null, "com.android.settings"));
            assertEquals(Boolean.FALSE, isRelevant.invoke(null, "com.xiaomi.joyose"));
            assertEquals(Boolean.FALSE, isRelevant.invoke(null, ""));
            assertEquals(Boolean.FALSE, isRelevant.invoke(null, new Object[]{null}));
        } finally {
            ModuleConfig.overridePinnedWidget(false, "");
        }
    }

    @Test
    public void panelMotion_sequentialDualHookTouchStreamPreservesAndResetsState() throws Exception {
        Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
        java.lang.reflect.Field unsafeField = unsafeClass.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Object unsafe = unsafeField.get(null);
        android.view.MotionEvent dummyDownEvent =
                (android.view.MotionEvent) unsafeClass
                        .getMethod("allocateInstance", Class.class)
                        .invoke(unsafe, android.view.MotionEvent.class);

        java.lang.reflect.Field activeDownField = PanelMotion.class.getDeclaredField("activeRemapDownTime");
        java.lang.reflect.Field activeDeltaField = PanelMotion.class.getDeclaredField("activeRemapDeltaX");
        java.lang.reflect.Field activeWidthField = PanelMotion.class.getDeclaredField("activeRemapWidth");
        java.lang.reflect.Field finishedDownField = PanelMotion.class.getDeclaredField("finishedRemapDownTime");
        java.lang.reflect.Field finishedDeltaField = PanelMotion.class.getDeclaredField("finishedRemapDeltaX");
        activeDownField.setAccessible(true);
        activeDeltaField.setAccessible(true);
        activeWidthField.setAccessible(true);
        finishedDownField.setAccessible(true);
        finishedDeltaField.setAccessible(true);

        java.lang.reflect.Method handleStream = PanelMotion.class.getDeclaredMethod(
                "handlePullDownTouchStream",
                android.view.MotionEvent.class,
                android.view.View.class,
                String.class);
        handleStream.setAccessible(true);

        try {
            // 1. When NotificationShadeWindowView already armed activeRemap for downTime=0L,
            // a duplicate ACTION_DOWN (action=0, downTime=0L) reaching ControlCenterEventHandlerImpl
            // must preserve activeRemapDeltaX instead of wiping it back to 0f.
            activeDownField.setLong(null, 0L);
            activeDeltaField.setFloat(null, 181f);
            activeWidthField.setInt(null, CoverDisplay.WIDTH);
            finishedDownField.setLong(null, -1L);
            finishedDeltaField.setFloat(null, 0f);

            handleStream.invoke(null, dummyDownEvent, null, "ControlCenterEventHandlerImpl");
            assertEquals(0L, activeDownField.getLong(null));
            assertEquals(181f, activeDeltaField.getFloat(null), 0.01f);

            // 2. A fresh ACTION_DOWN with a new downTime clears stale active & finished remap state
            activeDownField.setLong(null, 999L);
            activeDeltaField.setFloat(null, 181f);
            finishedDownField.setLong(null, 888L);
            finishedDeltaField.setFloat(null, 181f);

            Object passthrough = handleStream.invoke(null, dummyDownEvent, null, "NotificationShadeWindowView");
            assertEquals(dummyDownEvent, passthrough);
            assertEquals(-1L, activeDownField.getLong(null));
            assertEquals(0f, activeDeltaField.getFloat(null), 0.01f);
            assertEquals(-1L, finishedDownField.getLong(null));
            assertEquals(0f, finishedDeltaField.getFloat(null), 0.01f);
        } finally {
            activeDownField.setLong(null, -1L);
            activeDeltaField.setFloat(null, 0f);
            finishedDownField.setLong(null, -1L);
            finishedDeltaField.setFloat(null, 0f);
        }
    }

    @Test
    public void weTypeVersionSupport_andObfuscatedMethodTableFor400To402Plus() {
        // Below 4.0.0 (58000) is outside supported WeType 4.x architecture
        assertFalse(AppCompatibility.isSupportedWeTypeM1Version(57999L));
        assertFalse(AppCompatibility.isWeTypeV401(57999L));
        assertFalse(AppCompatibility.isWeTypeV401OrLater(57999L));
        assertFalse(AppCompatibility.isWeTypeV402OrLater(57999L));

        // WeType 4.0.0 (58xxx)
        assertTrue(AppCompatibility.isSupportedWeTypeM1Version(58000L));
        assertTrue(AppCompatibility.isSupportedWeTypeM1Version(58999L));
        assertFalse(AppCompatibility.isWeTypeV401(58000L));
        assertFalse(AppCompatibility.isWeTypeV401(58999L));
        assertFalse(AppCompatibility.isWeTypeV401OrLater(58999L));
        assertFalse(AppCompatibility.isWeTypeV402OrLater(58999L));
        assertEquals("com.tencent.wetype.plugin.hld.utils.m1", AppCompatibility.weTypeUiUtilClassName(58500L));
        assertEquals("com.tencent.wetype.plugin.hld.utils.i1", AppCompatibility.weTypeHeightHelperClassName(58500L));
        assertEquals("h3", AppCompatibility.weTypeUpdateResourceLayoutMethod(58500L));
        assertEquals("j3", AppCompatibility.weTypeModeFlowMethod(58500L));
        assertEquals("e2", AppCompatibility.weTypeRebuildAllMethod(58500L));
        assertEquals("i2", AppCompatibility.weTypeResetDataCacheMethod(58500L));
        assertEquals("j0", AppCompatibility.weTypeDefaultBodyHeightMethod(58500L));
        assertEquals("F2", AppCompatibility.weTypeSelfDrawScaleMethod(58500L));
        assertArrayEquals(new String[]{"F2"}, AppCompatibility.weTypeSelfDrawScaleMethods(58500L));

        // WeType 4.0.1 (59201, 59xxx)
        assertTrue(AppCompatibility.isSupportedWeTypeM1Version(59000L));
        assertTrue(AppCompatibility.isSupportedWeTypeM1Version(59201L));
        assertTrue(AppCompatibility.isSupportedWeTypeM1Version(59999L));
        assertTrue(AppCompatibility.isWeTypeV401(59000L));
        assertTrue(AppCompatibility.isWeTypeV401(59201L));
        assertTrue(AppCompatibility.isWeTypeV401(59999L));
        assertTrue(AppCompatibility.isWeTypeV401OrLater(59201L));
        assertFalse(AppCompatibility.isWeTypeV402OrLater(59999L));
        assertEquals("com.tencent.wetype.plugin.hld.utils.m1", AppCompatibility.weTypeUiUtilClassName(59201L));
        assertEquals("com.tencent.wetype.plugin.hld.utils.i1", AppCompatibility.weTypeHeightHelperClassName(59201L));
        assertEquals("f3", AppCompatibility.weTypeUpdateResourceLayoutMethod(59201L));
        assertEquals("h3", AppCompatibility.weTypeModeFlowMethod(59201L));
        assertEquals("c2", AppCompatibility.weTypeRebuildAllMethod(59201L));
        assertEquals("g2", AppCompatibility.weTypeResetDataCacheMethod(59201L));
        assertEquals("k0", AppCompatibility.weTypeDefaultBodyHeightMethod(59201L));
        assertEquals("B2", AppCompatibility.weTypeSelfDrawScaleMethod(59201L));
        assertArrayEquals(new String[]{"B2"}, AppCompatibility.weTypeSelfDrawScaleMethods(59201L));

        // WeType 4.0.2 (60201, 60xxx) and 4.0.3+ (structural resolution)
        assertTrue(AppCompatibility.isSupportedWeTypeM1Version(60000L));
        assertTrue(AppCompatibility.isSupportedWeTypeM1Version(60201L));
        assertTrue(AppCompatibility.isSupportedWeTypeM1Version(61000L));
        assertFalse(AppCompatibility.isWeTypeV401(60000L));
        assertFalse(AppCompatibility.isWeTypeV401(60201L));
        assertTrue(AppCompatibility.isWeTypeV401OrLater(60201L));
        assertTrue(AppCompatibility.isWeTypeV402OrLater(60000L));
        assertTrue(AppCompatibility.isWeTypeV402OrLater(60201L));
        assertTrue(AppCompatibility.isWeTypeV402OrLater(61000L));
        assertEquals("com.tencent.wetype.plugin.hld.utils.l1", AppCompatibility.weTypeUiUtilClassName(60201L));
        assertEquals("com.tencent.wetype.plugin.hld.utils.h1", AppCompatibility.weTypeHeightHelperClassName(60201L));
        assertEquals("f3", AppCompatibility.weTypeUpdateResourceLayoutMethod(60201L));
        assertEquals("h3", AppCompatibility.weTypeModeFlowMethod(60201L));
        assertEquals("c2", AppCompatibility.weTypeRebuildAllMethod(60201L));
        assertEquals("g2", AppCompatibility.weTypeResetDataCacheMethod(60201L));
        assertEquals("k0", AppCompatibility.weTypeDefaultBodyHeightMethod(60201L));
        assertEquals("z2", AppCompatibility.weTypeSelfDrawScaleMethod(60201L));
        assertArrayEquals(new String[]{"z2", "y2"}, AppCompatibility.weTypeSelfDrawScaleMethods(60201L));

        android.view.ViewGroup fakeContainer = new android.widget.FrameLayout(null);
        android.view.View fakeRoot = new android.view.View(null);
        assertTrue(fakeRoot == AppCompatibility.weTypeResetInputViewArg(58100L, fakeContainer, fakeRoot));
        assertTrue(fakeContainer == AppCompatibility.weTypeResetInputViewArg(59201L, fakeContainer, fakeRoot));
        assertTrue(fakeContainer == AppCompatibility.weTypeResetInputViewArg(60201L, fakeContainer, fakeRoot));
        assertTrue(fakeContainer == AppCompatibility.weTypeResetInputViewArg(61000L, fakeContainer, fakeRoot));
    }

    @Test
    public void weTypeRotationResolution_rot0OverridesStaleRot180AndRestoresInnerScreen() {
        // Flipping from inverted cover (ROTATION_180 = 2, 1208px) back to upright cover (ROTATION_0 = 0, 810px):
        // live ROTATION_0 (0) must NOT be ignored by a > 0 check and must override stale currentImeRotation = 2
        int rotBackToUpright = AppCompatibility.resolveImeRotationForConfig(
                null, Surface.ROTATION_0, Surface.ROTATION_180);
        assertEquals(Surface.ROTATION_0, rotBackToUpright);
        assertEquals(810, CoverDisplay.coverImeWidth(rotBackToUpright));
        assertEquals(0, CoverDisplay.coverImeCandidateLeftInset(rotBackToUpright));
        assertTrue(CoverDisplay.isCoverImeWidth(810));
        assertTrue(CoverDisplay.isCoverImeWidth(1208));
        assertTrue(CoverDisplay.isCoverImeWidth(664));
        assertTrue(CoverDisplay.isCoverImeWidth(1392));
        assertFalse(CoverDisplay.isCoverImeWidth(1224));
        assertFalse(CoverDisplay.isCoverImeWidth(-1));

        // Inverting cover from ROTATION_0 (0) to ROTATION_180 (2): camera avoidance active (1208px wide, 398px left inset)
        int rotToInverted = AppCompatibility.resolveImeRotationForConfig(
                null, Surface.ROTATION_180, Surface.ROTATION_0);
        assertEquals(Surface.ROTATION_180, rotToInverted);
        assertEquals(1208, CoverDisplay.coverImeWidth(rotToInverted));
        assertEquals(398, CoverDisplay.coverImeCandidateLeftInset(rotToInverted));
        assertEquals(730, CoverDisplay.coverImeMaxHeight(rotToInverted));

        // Unavailable live rotation (-1) preserves valid current rotation including ROTATION_0 (0)
        assertEquals(Surface.ROTATION_0,
                AppCompatibility.resolveImeRotationForConfig(null, -1, Surface.ROTATION_0));
        assertEquals(Surface.ROTATION_180,
                AppCompatibility.resolveImeRotationForConfig(null, -1, Surface.ROTATION_180));
        assertEquals(Surface.ROTATION_0,
                AppCompatibility.resolveImeRotationForConfig(null, -1, -1));

        // Full Metrics + Configuration transition: Inner (1224x2912) -> ROTATION_180 (1208px) -> ROTATION_0 (810px) -> Inner
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        dm.widthPixels = 1224;
        dm.heightPixels = 2912;
        dm.densityDpi = 460;
        dm.density = 460 / 160f;
        dm.scaledDensity = dm.density;

        android.content.res.Configuration cfg = new android.content.res.Configuration();
        cfg.densityDpi = 460;
        cfg.screenWidthDp = 425;
        cfg.screenHeightDp = 1012;
        cfg.smallestScreenWidthDp = 425;
        cfg.orientation = android.content.res.Configuration.ORIENTATION_PORTRAIT;

        // Step 1: Cover inverted (ROTATION_180)
        AppCompatibility.overrideMetrics(dm,
                CoverDisplay.coverImeWidth(Surface.ROTATION_180),
                CoverDisplay.coverImeDisplayHeight(Surface.ROTATION_180),
                CoverDisplay.coverImeDensityDpi(Surface.ROTATION_180));
        AppCompatibility.adaptImeConfig(cfg, Surface.ROTATION_180);
        assertEquals(1208, dm.widthPixels);
        assertEquals(420, dm.densityDpi);
        assertEquals(420, cfg.densityDpi);
        assertEquals(372, cfg.screenWidthDp);
        assertEquals(530, cfg.screenHeightDp);

        // Step 2: Cover flipped upright back to ROTATION_0 (must shrink from 1208px to 810px safe column)
        AppCompatibility.overrideMetrics(dm,
                CoverDisplay.coverImeWidth(Surface.ROTATION_0),
                CoverDisplay.coverImeDisplayHeight(Surface.ROTATION_0),
                CoverDisplay.coverImeDensityDpi(Surface.ROTATION_0));
        AppCompatibility.adaptImeConfig(cfg, Surface.ROTATION_0);
        assertEquals(810, dm.widthPixels);
        assertEquals(340, dm.densityDpi);
        assertEquals(340, cfg.densityDpi);
        assertEquals(372, cfg.screenWidthDp);
        assertEquals(655, cfg.screenHeightDp);

        // Step 3: Unfold back to inner screen (must restore full 1224x2912 @ 460dpi without stale 810/1208 width)
        AppCompatibility.restoreOverrides(false);
        assertEquals(1224, dm.widthPixels);
        assertEquals(2912, dm.heightPixels);
        assertEquals(460, dm.densityDpi);
        assertEquals(460, cfg.densityDpi);
        assertEquals(425, cfg.screenWidthDp);
        assertEquals(1012, cfg.screenHeightDp);
    }

    @Test
    public void invertedCoverPullDown_middleThirdOpensNotificationsAndRightThirdOpensControlCenter() {
        final int w = CoverDisplay.WIDTH; // 1208

        // Upright cover (ROTATION_0): left 1/3 (< 402.67) notifications, right 2/3 (>= 402.67) Control Center
        assertEquals(w / 3f, CoverDisplay.controlCenterSplitX(w, Surface.ROTATION_0), 0.01f);
        assertFalse(CoverDisplay.isControlCenterPull(200f, w, Surface.ROTATION_0));
        assertFalse(CoverDisplay.isControlCenterPull(402f, w, Surface.ROTATION_0));
        assertTrue(CoverDisplay.isControlCenterPull(403f, w, Surface.ROTATION_0));
        assertTrue(CoverDisplay.isControlCenterPull(604f, w, Surface.ROTATION_0));
        assertEquals(298f, PanelMotion.computePullDownDeltaX(403f, w, Surface.ROTATION_0), 0.01f);

        // Inverted cover (ROTATION_180, camera occupies top-left [0..398]):
        // middle 1/3 [403..805] (and any left touch < 805.33) -> Notification Center, clamped into [459..749]
        // rightmost 1/3 (>= 805.33) -> Control Center, shifted to >= 906
        assertEquals((w * 2f) / 3f, CoverDisplay.controlCenterSplitX(w, Surface.ROTATION_180), 0.01f);
        assertFalse(CoverDisplay.isControlCenterPull(410f, w, Surface.ROTATION_180));
        assertFalse(CoverDisplay.isControlCenterPull(604f, w, Surface.ROTATION_180));
        assertFalse(CoverDisplay.isControlCenterPull(805f, w, Surface.ROTATION_180));
        assertTrue(CoverDisplay.isControlCenterPull(806f, w, Surface.ROTATION_180));
        assertTrue(CoverDisplay.isControlCenterPull(1100f, w, Surface.ROTATION_180));

        // Near camera edge (x = 410) shifts right to 459 (safe inside MiuiSystemUI [398..803] notification zone)
        assertEquals(49f, PanelMotion.computePullDownDeltaX(410f, w, Surface.ROTATION_180), 0.01f);
        // Center of middle 1/3 (x = 604) needs no horizontal shift
        assertEquals(0f, PanelMotion.computePullDownDeltaX(604f, w, Surface.ROTATION_180), 0.01f);
        // Near right edge of middle 1/3 (x = 800) shifts left to 749 (safely < 803 Control Center boundary)
        assertEquals(-51f, PanelMotion.computePullDownDeltaX(800f, w, Surface.ROTATION_180), 0.01f);
        // Rightmost 1/3 boundary (x = 806) shifts right to 906 (safely > 803 Control Center boundary)
        assertEquals(100f, PanelMotion.computePullDownDeltaX(806f, w, Surface.ROTATION_180), 0.01f);
        // Far right (x = 1050) needs no shift
        assertEquals(0f, PanelMotion.computePullDownDeltaX(1050f, w, Surface.ROTATION_180), 0.01f);
    }

    @Test
    public void voiceAssistCoverHalo_normalizesUprightAndInvertedLayoutParamsAndRestoresInner() {
        assertTrue(AppCompatibility.isVoiceAssistHaloWindowTitle("voice_assist_root"));
        assertTrue(AppCompatibility.isVoiceAssistHaloWindowTitle("voice_assist_gesture_line_handoff_effect"));
        assertFalse(AppCompatibility.isVoiceAssistHaloWindowTitle("com.miui.voiceassist/com.xiaomi.voiceassistant.tabhome.TabHomeActivity"));
        assertFalse(AppCompatibility.isVoiceAssistHaloWindowTitle(""));
        assertFalse(AppCompatibility.isVoiceAssistHaloWindowTitle(null));

        // Rotation-aware physical cover corner radii [TL, TR, BR, BL]:
        // Upright ROTATION_0 has 50px hinge at top, 130px outer bezel at bottom;
        // Inverted ROTATION_180 has 130px outer bezel at top, 50px hinge at bottom.
        assertArrayEquals(new int[]{50, 50, 130, 130}, CoverDisplay.outerCornerRadii(Surface.ROTATION_0));
        assertArrayEquals(new int[]{50, 130, 130, 50}, CoverDisplay.outerCornerRadii(Surface.ROTATION_90));
        assertArrayEquals(new int[]{130, 130, 50, 50}, CoverDisplay.outerCornerRadii(Surface.ROTATION_180));
        assertArrayEquals(new int[]{130, 50, 50, 130}, CoverDisplay.outerCornerRadii(Surface.ROTATION_270));
        assertEquals(0, CoverDisplay.outerCornerRadius(Surface.ROTATION_0, -1));
        assertEquals(0, CoverDisplay.outerCornerRadius(Surface.ROTATION_0, 4));

        assertTrue(AppCompatibility.isVoiceAssistFullscreenHaloWindow(
                2017, "voice_assist_root", "android.widget.FrameLayout"));
        assertTrue(AppCompatibility.isVoiceAssistFullscreenHaloWindow(
                android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                "",
                "com.xiaomi.voiceassistant.mainui.board.FloatViewRootLayout"));
        // Activity windows (< FIRST_SYSTEM_WINDOW) must never be treated as fullscreen halo overlays
        assertFalse(AppCompatibility.isVoiceAssistFullscreenHaloWindow(
                android.view.WindowManager.LayoutParams.TYPE_BASE_APPLICATION,
                "voice_assist_root",
                "com.xiaomi.voiceassistant.mainui.board.FloatViewRootLayout"));

        // Simulate stale inner-screen / ROTATION_0 LayoutParams (1224x2912, Gravity.TOP, SHORT_EDGES)
        android.view.WindowManager.LayoutParams lp = new android.view.WindowManager.LayoutParams();
        lp.type = 2017;
        lp.width = 1224;
        lp.height = 2912;
        lp.x = -199;
        lp.y = 0;
        lp.gravity = android.view.Gravity.TOP;
        lp.layoutInDisplayCutoutMode =
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;

        // Upright cover (ROTATION_0): snaps to 1208x1392, TOP|START, CUTOUT_MODE_ALWAYS
        assertTrue(AppCompatibility.normalizeVoiceAssistCoverHaloLayoutParams(lp, Surface.ROTATION_0));
        assertEquals(CoverDisplay.WIDTH, lp.width);
        assertEquals(CoverDisplay.HEIGHT, lp.height);
        assertEquals(0, lp.x);
        assertEquals(0, lp.y);
        assertEquals(android.view.Gravity.TOP | android.view.Gravity.START, lp.gravity);
        assertEquals(
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS,
                lp.layoutInDisplayCutoutMode);
        assertFalse(AppCompatibility.normalizeVoiceAssistCoverHaloLayoutParams(lp, Surface.ROTATION_0));

        // Inverted cover (ROTATION_180): keeps 1208x1392, TOP|START, CUTOUT_MODE_ALWAYS
        assertFalse(AppCompatibility.normalizeVoiceAssistCoverHaloLayoutParams(lp, Surface.ROTATION_180));
        assertEquals(CoverDisplay.WIDTH, lp.width);
        assertEquals(CoverDisplay.HEIGHT, lp.height);

        // Landscape cover (ROTATION_90): swaps to 1392x1208
        assertTrue(AppCompatibility.normalizeVoiceAssistCoverHaloLayoutParams(lp, Surface.ROTATION_90));
        assertEquals(CoverDisplay.HEIGHT, lp.width);
        assertEquals(CoverDisplay.WIDTH, lp.height);

        // Unfolding back to inner screen (1224x2912 at ROTATION_0): restores 1224x2912 stock params
        assertTrue(AppCompatibility.restoreVoiceAssistInnerHaloLayoutParams(lp, 1224, 2912, Surface.ROTATION_0));
        assertEquals(1224, lp.width);
        assertEquals(2912, lp.height);
        assertEquals(android.view.Gravity.TOP, lp.gravity);
        assertEquals(
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES,
                lp.layoutInDisplayCutoutMode);
        // Once restored to inner dimensions, repeated calls are no-ops
        assertFalse(AppCompatibility.restoreVoiceAssistInnerHaloLayoutParams(lp, 1224, 2912, Surface.ROTATION_0));
    }

    @Test
    public void weTypeInnerUnfoldSanitization_andSelfDrawKeyWidthStalenessDetection() {
        // 1. During HyperOS's ~50ms unfold transition before ActivityThread.updateSizeCompatBounds(null),
        // Display.getRealMetrics() can return cover-clamped 810x1392 @ 340dpi (or 0.8x 1011x1740 @ 416dpi)
        // even though Display.Mode already reports physical 1224x2912.
        android.util.DisplayMetrics clampedRot0 = new android.util.DisplayMetrics();
        clampedRot0.widthPixels = 810;
        clampedRot0.heightPixels = 1392;
        clampedRot0.densityDpi = 340;
        clampedRot0.density = 340 / 160f;
        clampedRot0.scaledDensity = clampedRot0.density * 1.1f;

        assertTrue(AppCompatibility.sanitizeInnerRealMetrics(
                clampedRot0, 1224, 2912, Surface.ROTATION_0, 520));
        assertEquals(1224, clampedRot0.widthPixels);
        assertEquals(2912, clampedRot0.heightPixels);
        assertEquals(520, clampedRot0.densityDpi);
        assertEquals(520 / 160f, clampedRot0.density, 0.001f);
        assertEquals((520 / 160f) * 1.1f, clampedRot0.scaledDensity, 0.001f);

        // Landscape inner screen (ROTATION_90) synthesizes 2912x1224
        android.util.DisplayMetrics clampedCompat = new android.util.DisplayMetrics();
        clampedCompat.widthPixels = 1011;
        clampedCompat.heightPixels = 1740;
        clampedCompat.densityDpi = 416;
        clampedCompat.density = 416 / 160f;
        clampedCompat.scaledDensity = clampedCompat.density;

        assertTrue(AppCompatibility.sanitizeInnerRealMetrics(
                clampedCompat, 1224, 2912, Surface.ROTATION_90, 520));
        assertEquals(2912, clampedCompat.widthPixels);
        assertEquals(1224, clampedCompat.heightPixels);
        assertEquals(520, clampedCompat.densityDpi);

        // Valid inner metrics (including custom user DPI like 460) must be left untouched
        android.util.DisplayMetrics healthyInner = new android.util.DisplayMetrics();
        healthyInner.widthPixels = 1224;
        healthyInner.heightPixels = 2912;
        healthyInner.densityDpi = 460;
        healthyInner.density = 460 / 160f;
        healthyInner.scaledDensity = healthyInner.density;
        assertFalse(AppCompatibility.sanitizeInnerRealMetrics(
                healthyInner, 1224, 2912, Surface.ROTATION_0, 520));
        assertEquals(460, healthyInner.densityDpi);

        // 2. Full-row self-draw keyboard class filter (includes Qwerty/T9/Number/Symbol, excludes S11EmojiKeyboard & HandWrite)
        assertTrue(AppCompatibility.isFullRowWeTypeSelfDrawKeyboardClass(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S2ChineseQwertyKeyboard"));
        assertTrue(AppCompatibility.isFullRowWeTypeSelfDrawKeyboardClass(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S1ChineseT9Keyboard"));
        assertTrue(AppCompatibility.isFullRowWeTypeSelfDrawKeyboardClass(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S3EnglishQwertyKeyboard"));
        assertTrue(AppCompatibility.isFullRowWeTypeSelfDrawKeyboardClass(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S4NumberKeyboard"));
        assertFalse(AppCompatibility.isFullRowWeTypeSelfDrawKeyboardClass(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S11EmojiKeyboard"));
        assertFalse(AppCompatibility.isFullRowWeTypeSelfDrawKeyboardClass(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.HandWriteFullScreenKeyboard"));
        assertFalse(AppCompatibility.isFullRowWeTypeSelfDrawKeyboardClass(
                "com.tencent.wetype.plugin.hld.symbol.ImeSymbolKeyboardView"));

        // 3. Laid-out key row width (selfdraw.o.N) vs expected keyboard width (m1.I0):
        // Stale 810px keys inside 1224px inner keyboard -> stale
        assertTrue(AppCompatibility.isWeTypeLaidOutKeyWidthStale(806, 1224));
        assertTrue(AppCompatibility.isWeTypeLaidOutKeyWidthStale(810, 1208));
        assertTrue(AppCompatibility.isWeTypeLaidOutKeyWidthStale(1204, 810));
        // Healthy inner full-width (rounding diff <= 24px) -> not stale
        assertFalse(AppCompatibility.isWeTypeLaidOutKeyWidthStale(1208, 1224));
        assertFalse(AppCompatibility.isWeTypeLaidOutKeyWidthStale(1224, 1224));
        // Healthy one-handed mode on inner screen (both m1.I0 and o.N shrink together) -> not stale
        assertFalse(AppCompatibility.isWeTypeLaidOutKeyWidthStale(952, 960));
        // Healthy cover ROTATION_0 and ROTATION_180 -> not stale
        assertFalse(AppCompatibility.isWeTypeLaidOutKeyWidthStale(802, 810));
        assertFalse(AppCompatibility.isWeTypeLaidOutKeyWidthStale(1196, 1208));
    }

    @Test
    public void quickActionsWidget_fourGridSlotParsingSerializationAndValidation() {
        try {
            // 1. Default 4-grid order: Home, Recents, Lock, Back
            assertEquals(
                    java.util.List.of("home", "recents", "lock", "back"),
                    ModuleConfig.parseQuickActionSlots(null));
            assertEquals(
                    java.util.List.of("home", "recents", "lock", "back"),
                    ModuleConfig.parseQuickActionSlots(""));
            assertEquals(
                    "home,recents,lock,back",
                    ModuleConfig.serializeQuickActionSlots(null));

            // 2. Custom slots including controls & app:<pkg>, with whitespace normalization
            java.util.List<String> custom = ModuleConfig.parseQuickActionSlots(
                    " back , torch , app: com.tencent.mm , control_center , screenshot ");
            assertEquals(
                    java.util.List.of("back", "torch", "app:com.tencent.mm", "control_center"),
                    custom);
            assertEquals(
                    "back,torch,app:com.tencent.mm,control_center",
                    ModuleConfig.serializeQuickActionSlots(custom));

            // 3. Invalid tokens fall back per-slot to default [home, recents, lock, back]
            assertEquals(
                    java.util.List.of("notifications", "recents", "ringer", "back"),
                    ModuleConfig.parseQuickActionSlots("notifications,invalid_action,ringer,app:com.miui.fliphome"));
            assertTrue(ModuleConfig.isValidQuickActionToken("home"));
            assertTrue(ModuleConfig.isValidQuickActionToken("recents"));
            assertTrue(ModuleConfig.isValidQuickActionToken("lock"));
            assertTrue(ModuleConfig.isValidQuickActionToken("back"));
            assertTrue(ModuleConfig.isValidQuickActionToken("screenshot"));
            assertTrue(ModuleConfig.isValidQuickActionToken("app:com.android.settings"));
            assertFalse(ModuleConfig.isValidQuickActionToken("app:"));
            assertFalse(ModuleConfig.isValidQuickActionToken("app:nopackagedot"));
            assertFalse(ModuleConfig.isValidQuickActionToken("app:com.miui.fliphome"));
            assertFalse(ModuleConfig.isValidQuickActionToken("app:com.bad pkg"));

            // 4. Live override & package relevance filtering
            ModuleConfig.overrideQuickWidget(true, "home,app:com.tencent.mm,lock,back");
            assertTrue(ModuleConfig.quickWidgetEnabled());
            assertTrue(QuickActionsWidget.isPackageRelevantToQuickWidget("com.tencent.mm"));
            assertFalse(QuickActionsWidget.isPackageRelevantToQuickWidget("com.xiaomi.joyose"));

            ModuleConfig.overrideQuickWidget(false, "home,app:com.tencent.mm,lock,back");
            assertFalse(ModuleConfig.quickWidgetEnabled());
            assertFalse(QuickActionsWidget.isPackageRelevantToQuickWidget("com.tencent.mm"));

            // 5. Logcat tag registration
            assertTrue(java.util.Arrays.asList(ModLog.LOGCAT_TAGS).contains("MF2C.QuickWidget:V"));
            assertTrue(java.util.Arrays.asList(ModLog.LOGCAT_TAGS).contains("MF2C.LauncherApps:V"));
        } finally {
            ModuleConfig.clearQuickWidgetOverrides();
        }
    }

    @Test
    public void foldContinuity_modesAndSelectedPackageParsing() {
        try {
            assertEquals(ModuleConfig.FOLD_CONT_SYSTEM, ModuleConfig.clampFoldContinuityMode(-1));
            assertEquals(ModuleConfig.FOLD_CONT_SYSTEM, ModuleConfig.clampFoldContinuityMode(0));
            assertEquals(ModuleConfig.FOLD_CONT_SELECTED, ModuleConfig.clampFoldContinuityMode(1));
            assertEquals(ModuleConfig.FOLD_CONT_ALL, ModuleConfig.clampFoldContinuityMode(2));
            assertEquals(ModuleConfig.FOLD_CONT_SYSTEM, ModuleConfig.clampFoldContinuityMode(99));

            // Launchers are stripped from fold-continuity selected lists
            java.util.Set<String> parsed = ModuleConfig.parsePackageSet(
                    " com.autonavi.minimap , com.miui.fliphome , com.tencent.mm , com.miui.home , com.autonavi.minimap ");
            assertEquals(java.util.Set.of("com.autonavi.minimap", "com.tencent.mm"), parsed);
            assertEquals(
                    "com.autonavi.minimap,com.tencent.mm",
                    ModuleConfig.serializePackageList(java.util.List.of(
                            "com.autonavi.minimap", "com.miui.home", "com.tencent.mm", "com.miui.fliphome")));

            ModuleConfig.overrideFoldContinuity(
                    ModuleConfig.FOLD_CONT_SELECTED,
                    "com.autonavi.minimap,com.tencent.mm",
                    true);
            assertEquals(ModuleConfig.FOLD_CONT_SELECTED, ModuleConfig.foldContinuityMode());
            assertTrue(ModuleConfig.isFoldContinuityApp("com.autonavi.minimap"));
            assertTrue(ModuleConfig.isFoldContinuityApp("com.tencent.mm"));
            assertFalse(ModuleConfig.isFoldContinuityApp("com.miui.fliphome"));
            assertFalse(ModuleConfig.isFoldContinuityApp("com.example.other"));
            assertTrue(ModuleConfig.foldPocketGuardEnabled());

            ModuleConfig.overrideFoldContinuity(99, "", false);
            assertEquals(ModuleConfig.FOLD_CONT_SYSTEM, ModuleConfig.foldContinuityMode());
            assertFalse(ModuleConfig.foldPocketGuardEnabled());
        } finally {
            ModuleConfig.clearFoldContinuityOverrides();
        }
    }

    @Test
    public void launcherUnlockAndGestures_doubleTapWindowAndOrbActionTokens() {
        try {
            // 1. Eligible cover launcher packages exclude both launchers
            assertTrue(CoverLauncherApps.isEligibleOuterLauncherPackage("com.google.android.googlequicksearchbox"));
            assertTrue(CoverLauncherApps.isEligibleOuterLauncherPackage("com.xiaomi.scanner"));
            assertFalse(CoverLauncherApps.isEligibleOuterLauncherPackage("com.miui.fliphome"));
            assertFalse(CoverLauncherApps.isEligibleOuterLauncherPackage("com.miui.home"));
            assertFalse(CoverLauncherApps.isEligibleOuterLauncherPackage(""));
            assertFalse(CoverLauncherApps.isEligibleOuterLauncherPackage(null));

            // 2. Double-tap empty space window checks (timing & spatial slop)
            assertTrue(LauncherPullDown.isWithinDoubleTapWindow(1000L, 1180L, 200f, 300f, 212f, 316f, 300L, 80f));
            assertFalse(LauncherPullDown.isWithinDoubleTapWindow(0L, 1180L, 200f, 300f, 200f, 300f, 300L, 80f));
            assertFalse(LauncherPullDown.isWithinDoubleTapWindow(1000L, 1000L, 200f, 300f, 200f, 300f, 300L, 80f));
            assertFalse(LauncherPullDown.isWithinDoubleTapWindow(1000L, 1450L, 200f, 300f, 200f, 300f, 300L, 80f));
            assertFalse(LauncherPullDown.isWithinDoubleTapWindow(1000L, 1150L, 200f, 300f, 350f, 300f, 300L, 80f));

            // 3. StatusOrb tap / long-press token validation & normalization
            assertTrue(ModuleConfig.isValidOrbActionToken("none"));
            assertTrue(ModuleConfig.isValidOrbActionToken("torch"));
            assertTrue(ModuleConfig.isValidOrbActionToken("lock"));
            assertTrue(ModuleConfig.isValidOrbActionToken("app:com.tencent.mm"));
            assertFalse(ModuleConfig.isValidOrbActionToken("app:com.miui.fliphome"));
            assertFalse(ModuleConfig.isValidOrbActionToken("unknown_action"));
            assertEquals("none", ModuleConfig.normalizeOrbActionToken(null));
            assertEquals("none", ModuleConfig.normalizeOrbActionToken("invalid"));
            assertEquals("app:com.tencent.mm", ModuleConfig.normalizeOrbActionToken(" app: com.tencent.mm "));

            ModuleConfig.overrideOrbActions("none", "none");
            assertFalse(ModuleConfig.hasOrbInteraction());

            ModuleConfig.overrideOrbActions("torch", "lock");
            assertTrue(ModuleConfig.hasOrbInteraction());
            assertEquals("torch", ModuleConfig.orbTapAction());
            assertEquals("lock", ModuleConfig.orbLongPressAction());
        } finally {
            ModuleConfig.clearOrbOverrides();
        }
    }

    @Test
    public void universalCoverIme_scalingMathAndInnerUnfoldSanitization() {
        try {
            // Baseline 100% matches existing constants exactly
            assertEquals(340, CoverDisplay.coverImeDensityDpi(Surface.ROTATION_0, 100));
            assertEquals(420, CoverDisplay.coverImeDensityDpi(Surface.ROTATION_180, 100));
            assertEquals(730, CoverDisplay.coverImeMaxHeight(Surface.ROTATION_180, 100));
            assertEquals(662, CoverDisplay.coverImeMinTop(Surface.ROTATION_180, 100));
            assertEquals(398, CoverDisplay.coverImeCandidateLeftInset(Surface.ROTATION_180, -1));

            // Custom 85% density scale & 90% max height & 260px inset
            ModuleConfig.overrideImeTuning(85, 90, 260);
            assertEquals(85, ModuleConfig.imeDpiScalePercent());
            assertEquals(90, ModuleConfig.imeMaxHeightPercent());
            assertEquals(260, ModuleConfig.imeTopInsetPx());

            int rot0Dpi85 = CoverDisplay.coverImeDensityDpi(Surface.ROTATION_0, 85);
            int rot180Dpi85 = CoverDisplay.coverImeDensityDpi(Surface.ROTATION_180, 85);
            assertEquals(289, rot0Dpi85);
            assertEquals(357, rot180Dpi85);
            assertEquals(657, CoverDisplay.coverImeMaxHeight(Surface.ROTATION_180, 90));
            assertEquals(1392 - 657, CoverDisplay.coverImeMinTop(Surface.ROTATION_180, 90));
            assertEquals(260, CoverDisplay.coverImeCandidateLeftInset(Surface.ROTATION_180, 260));
            assertEquals(0, CoverDisplay.coverImeCandidateLeftInset(Surface.ROTATION_0, 260));
            assertEquals(0, CoverDisplay.coverImeCandidateLeftInset(Surface.ROTATION_180, 0));

            // Clamping bounds
            ModuleConfig.overrideImeTuning(10, 200, 999);
            assertEquals(ModuleConfig.MIN_IME_DPI_SCALE_PERCENT, ModuleConfig.imeDpiScalePercent());
            assertEquals(ModuleConfig.MAX_IME_MAX_HEIGHT_PERCENT, ModuleConfig.imeMaxHeightPercent());
            assertEquals(ModuleConfig.MAX_IME_TOP_INSET_PX, ModuleConfig.imeTopInsetPx());

            // Unfolding from a custom-scaled cover IME DPI restores true inner metrics
            ModuleConfig.overrideImeTuning(85, 100, -1);
            android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
            dm.widthPixels = CoverDisplay.coverImeWidth(Surface.ROTATION_180);
            dm.heightPixels = CoverDisplay.coverImeDisplayHeight(Surface.ROTATION_180);
            dm.densityDpi = rot180Dpi85;
            assertTrue(AppCompatibility.isModuleOverriddenMetrics(dm));
            assertTrue(AppCompatibility.sanitizeInnerRealMetrics(dm, 1224, 2912, Surface.ROTATION_0, 520));
            assertEquals(1224, dm.widthPixels);
            assertEquals(2912, dm.heightPixels);
            assertEquals(520, dm.densityDpi);
        } finally {
            ModuleConfig.clearImeTuningOverrides();
        }
    }

    @Test
    public void perAppCoverRules_jsonRoundTripMergeValidationAndLookup() {
        try {
            // 1. Target package validation & rule clamping
            assertTrue(ModuleConfig.isValidRuleTargetPackage("tv.danmaku.bili"));
            assertTrue(ModuleConfig.isValidRuleTargetPackage("com.tencent.mm"));
            assertFalse(ModuleConfig.isValidRuleTargetPackage("android"));
            assertFalse(ModuleConfig.isValidRuleTargetPackage("system"));
            assertFalse(ModuleConfig.isValidRuleTargetPackage("com.android.systemui"));
            assertFalse(ModuleConfig.isValidRuleTargetPackage("com.miui.fliphome"));
            assertFalse(ModuleConfig.isValidRuleTargetPackage("com.miui.home"));
            assertFalse(ModuleConfig.isValidRuleTargetPackage(BuildConfig.APPLICATION_ID));
            assertFalse(ModuleConfig.isValidRuleTargetPackage("bad pkg name"));

            ModuleConfig.PerAppRule clamped = ModuleConfig.PerAppRule.of(500, 99, 20);
            assertEquals(ModuleConfig.MAX_TOP_GAP_PX, clamped.topGapPx());
            assertEquals(ModuleConfig.WIDTH_MODE_DEFAULT, clamped.widthMode());
            assertEquals(ModuleConfig.MIN_SCALE_PERCENT, clamped.scalePercent());
            assertTrue(ModuleConfig.PerAppRule.DEFAULT.isDefault());

            // 2. Pure-Java JSON serialize / parse round-trip (pretty & compact), stripping default rules & invalid pkgs
            Map<String, ModuleConfig.PerAppRule> input = new HashMap<>();
            input.put("tv.danmaku.bili", ModuleConfig.PerAppRule.of(0, ModuleConfig.WIDTH_MODE_FULL, 85));
            input.put("com.tencent.mm", ModuleConfig.PerAppRule.of(30, ModuleConfig.WIDTH_MODE_SAFE_COLUMN, 75));
            input.put("com.ignored.default", ModuleConfig.PerAppRule.DEFAULT);
            input.put("com.miui.fliphome", ModuleConfig.PerAppRule.of(0, 1, 80));

            String pretty = ModuleConfig.serializePerAppRulesJson(input, true);
            assertTrue(pretty.contains("mixflip2cover.rules.v1"));
            assertFalse(pretty.contains("com.ignored.default"));
            assertFalse(pretty.contains("com.miui.fliphome"));

            Map<String, ModuleConfig.PerAppRule> parsed = ModuleConfig.parsePerAppRulesJsonStrict(pretty);
            assertEquals(2, parsed.size());
            assertEquals(new ModuleConfig.PerAppRule(0, ModuleConfig.WIDTH_MODE_FULL, 85), parsed.get("tv.danmaku.bili"));
            assertEquals(new ModuleConfig.PerAppRule(30, ModuleConfig.WIDTH_MODE_SAFE_COLUMN, 75), parsed.get("com.tencent.mm"));

            // 3. Merge vs Replace semantics
            Map<String, ModuleConfig.PerAppRule> incoming = Map.of(
                    "com.tencent.mm", ModuleConfig.PerAppRule.DEFAULT,
                    "com.eg.android.AlipayGphone", ModuleConfig.PerAppRule.of(60, ModuleConfig.WIDTH_MODE_SAFE_COLUMN, 0));
            Map<String, ModuleConfig.PerAppRule> merged = ModuleConfig.mergePerAppRules(parsed, incoming, false);
            assertEquals(2, merged.size());
            assertFalse(merged.containsKey("com.tencent.mm"));
            assertTrue(merged.containsKey("tv.danmaku.bili"));
            assertEquals(60, merged.get("com.eg.android.AlipayGphone").topGapPx());

            Map<String, ModuleConfig.PerAppRule> replaced = ModuleConfig.mergePerAppRules(parsed, incoming, true);
            assertEquals(1, replaced.size());
            assertTrue(replaced.containsKey("com.eg.android.AlipayGphone"));

            // 4. Cached runtime lookup & effective top-gap fallback
            ModuleConfig.overridePerAppRules(ModuleConfig.serializePerAppRulesJson(merged, false));
            assertEquals(0, ModuleConfig.effectiveAppTopGapPx("tv.danmaku.bili", 30));
            assertEquals(60, ModuleConfig.effectiveAppTopGapPx("com.eg.android.AlipayGphone", 30));
            assertEquals(30, ModuleConfig.effectiveAppTopGapPx("com.example.unconfigured", 30));

            // 5. Strict parser rejects malformed JSON while safe parser returns empty map
            assertTrue(ModuleConfig.parsePerAppRulesJson("{not valid json").isEmpty());
            boolean threw = false;
            try {
                ModuleConfig.parsePerAppRulesJsonStrict("{not valid json");
            } catch (IllegalArgumentException expected) {
                threw = true;
            }
            assertTrue(threw);
        } finally {
            ModuleConfig.clearPerAppRuleOverrides();
        }
    }

    @Test
    public void imeVirtualDisplayIsNonCoverAndDetectsStaleCoverCache() {
        // Default display (0) with outer cover dimensions 1208x1392 is the cover display.
        assertFalse(AppCompatibility.isNonCoverDisplayDimensions(0, 1208, 1392));
        assertFalse(AppCompatibility.isNonCoverDisplayDimensions(0, 1392, 1208));
        // Default display (0) unfolded inner screen (1224x2912) is non-cover.
        assertTrue(AppCompatibility.isNonCoverDisplayDimensions(0, 1224, 2912));
        // Mirror VirtualDisplay (e.g. Display #40 Sam:IPhone 1168x2168) is always non-cover,
        // even if its dimensions ever happened to match cover dimensions.
        assertTrue(AppCompatibility.isNonCoverDisplayDimensions(40, 1168, 2168));
        assertTrue(AppCompatibility.isNonCoverDisplayDimensions(40, 1208, 1392));

        // WeType width cache staleness checks when moving from cover screen -> VirtualDisplay #40 (1168px) or inner (1224px).
        assertTrue(AppCompatibility.isImeWidthCacheStaleForDisplay(810, 1168));
        assertTrue(AppCompatibility.isImeWidthCacheStaleForDisplay(1208, 1168));
        assertTrue(AppCompatibility.isImeWidthCacheStaleForDisplay(1392, 1168));
        assertTrue(AppCompatibility.isImeWidthCacheStaleForDisplay(1224, 1168));
        assertTrue(AppCompatibility.isImeWidthCacheStaleForDisplay(1168, 1224));
        assertFalse(AppCompatibility.isImeWidthCacheStaleForDisplay(1168, 1168));
        assertTrue(AppCompatibility.isImeWidthCacheStaleForDisplay(810, 1224));
        assertTrue(AppCompatibility.isImeWidthCacheStaleForDisplay(1208, 1224));
        assertFalse(AppCompatibility.isImeWidthCacheStaleForDisplay(1224, 1224));
        assertFalse(AppCompatibility.isImeWidthCacheStaleForDisplay(0, 1168));

        // Laid-out self-draw key row width staleness catches 56px unfolded->virtual overflow (1224 vs 1168)
        assertTrue(AppCompatibility.isWeTypeLaidOutKeyWidthStale(1220, 1168));
        assertFalse(AppCompatibility.isWeTypeLaidOutKeyWidthStale(1160, 1168));

        // Metrics & Configuration mismatch checks between unfolded Display #0 (1224x2912 @ 520dpi)
        // and mirror VirtualDisplay #49 (1168x2168 @ 496dpi), while tolerating normal system-bar height insets.
        android.util.DisplayMetrics innerReal = new android.util.DisplayMetrics();
        innerReal.widthPixels = 1224;
        innerReal.heightPixels = 2912;
        innerReal.densityDpi = 520;
        innerReal.density = 520 / 160f;

        android.util.DisplayMetrics mirrorReal = new android.util.DisplayMetrics();
        mirrorReal.widthPixels = 1168;
        mirrorReal.heightPixels = 2168;
        mirrorReal.densityDpi = 496;
        mirrorReal.density = 496 / 160f;

        android.util.DisplayMetrics innerAppDm = new android.util.DisplayMetrics();
        innerAppDm.widthPixels = 1224;
        innerAppDm.heightPixels = 2701;
        innerAppDm.densityDpi = 520;

        android.util.DisplayMetrics mirrorAppDm = new android.util.DisplayMetrics();
        mirrorAppDm.widthPixels = 1168;
        mirrorAppDm.heightPixels = 2103;
        mirrorAppDm.densityDpi = 496;

        assertTrue(AppCompatibility.isMetricsMismatchedForTarget(innerReal, mirrorReal));
        assertTrue(AppCompatibility.isMetricsMismatchedForTarget(mirrorReal, innerReal));
        assertFalse(AppCompatibility.isMetricsMismatchedForTarget(mirrorAppDm, mirrorReal));
        assertFalse(AppCompatibility.isMetricsMismatchedForTarget(innerAppDm, innerReal));

        android.content.res.Configuration innerCfg = new android.content.res.Configuration();
        innerCfg.densityDpi = 520;
        innerCfg.screenWidthDp = 377;
        innerCfg.screenHeightDp = 896;

        android.content.res.Configuration innerAppCfg = new android.content.res.Configuration();
        innerAppCfg.densityDpi = 520;
        innerAppCfg.screenWidthDp = 377;
        innerAppCfg.screenHeightDp = 831;

        android.content.res.Configuration mirrorCfg = new android.content.res.Configuration();
        mirrorCfg.densityDpi = 496;
        mirrorCfg.screenWidthDp = 377;
        mirrorCfg.screenHeightDp = 699;

        assertTrue(AppCompatibility.isConfigMismatchedForTarget(innerCfg, mirrorReal));
        assertFalse(AppCompatibility.isConfigMismatchedForTarget(mirrorCfg, mirrorReal));
        assertTrue(AppCompatibility.isConfigMismatchedForTarget(mirrorCfg, innerReal));
        assertFalse(AppCompatibility.isConfigMismatchedForTarget(innerAppCfg, innerReal));
    }

    @Test
    public void coverImeGuard_mirrorVirtualDisplayDetectionAndContainerConstraintGate() {
        assertFalse(CoverImeGuard.hasActiveMirrorVirtualDisplay(null));

        // Built-in default (0) and secondary internal (1) displays never trigger mirror bypass
        assertFalse(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                0, android.view.Display.STATE_ON, CoverImeGuard.DISPLAY_TYPE_INTERNAL,
                "local:4630946219955703955", "Display id 0", 1224, 2912));
        assertFalse(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                1, android.view.Display.STATE_ON, CoverImeGuard.DISPLAY_TYPE_INTERNAL,
                "local:4630946219955703956", "Display id 1", 1208, 1392));

        // OFF or internal displays on id > 1 never trigger mirror bypass
        assertFalse(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                46, android.view.Display.STATE_OFF, CoverImeGuard.DISPLAY_TYPE_VIRTUAL,
                "virtual:com.xiaomi.mirror,1000,Sam:IPhone,0", "Display id 46", 1168, 2168));
        assertFalse(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                2, android.view.Display.STATE_ON, CoverImeGuard.DISPLAY_TYPE_INTERNAL,
                "local:2", "Display id 2", 1920, 1080));

        // Screen recorders, MediaProjection, scrcpy, and generic unnamed virtual displays must NOT disable cover IME
        assertFalse(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                46, android.view.Display.STATE_ON, CoverImeGuard.DISPLAY_TYPE_VIRTUAL,
                "virtual:com.miui.screenrecorder,1000,ScreenRecorder,0", "Display id 46", 1168, 2168));
        assertFalse(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                47, android.view.Display.STATE_ON, CoverImeGuard.DISPLAY_TYPE_VIRTUAL,
                "virtual:com.example.cast,1000,MediaProjection,0", "Display id 47", 1920, 1080));
        assertFalse(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                48, android.view.Display.STATE_ON, CoverImeGuard.DISPLAY_TYPE_VIRTUAL,
                null, "Display id 48 scrcpy", 1208, 1392));
        assertFalse(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                49, android.view.Display.STATE_ON, CoverImeGuard.DISPLAY_TYPE_VIRTUAL,
                null, null, 1168, 2168));
        assertFalse(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                49, android.view.Display.STATE_ON, -1,
                null, "Display id 49", 1168, 2168));

        // Known interactive HyperOS mirror / cast / carlink / synergy virtual displays DO trigger mirror bypass
        assertTrue(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                46, android.view.Display.STATE_ON, CoverImeGuard.DISPLAY_TYPE_VIRTUAL,
                "virtual:com.xiaomi.mirror,1000,Sam:IPhone,0", null, 800, 600));
        assertTrue(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                49, android.view.Display.STATE_ON, -1,
                null, "Display id 49: uniqueId \"virtual:com.xiaomi.mirror,1000\"", 800, 600));
        assertTrue(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                50, android.view.Display.STATE_ON, CoverImeGuard.DISPLAY_TYPE_VIRTUAL,
                "virtual:com.miui.carlink,1000,CarLink,0", "Display id 50", 1920, 720));
        assertTrue(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                51, android.view.Display.STATE_ON, CoverImeGuard.DISPLAY_TYPE_VIRTUAL,
                "virtual:com.milink.service,1000,MiLink,0", "Display id 51", 1280, 720));
        assertTrue(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                52, android.view.Display.STATE_ON, CoverImeGuard.DISPLAY_TYPE_VIRTUAL,
                null, "Display id 52 miui.synergy", 1080, 1920));

        // Small non-virtual display does not falsely disable cover IME container constraints
        assertFalse(CoverImeGuard.isMirrorOrVirtualDisplayDescriptor(
                2, android.view.Display.STATE_ON, 0, "overlay:1", "Display id 2", 800, 600));

        // FEATURE_IME_PLACEHOLDER constraint gate: releases 810x1392 whenever mirror VirtualDisplay is active
        assertTrue(CoverImeGuard.shouldConstrainImeContainer(true, true, false));
        assertFalse(CoverImeGuard.shouldConstrainImeContainer(true, true, true));
        assertFalse(CoverImeGuard.shouldConstrainImeContainer(true, false, false));
        assertFalse(CoverImeGuard.shouldConstrainImeContainer(false, true, false));
    }

    @Test
    public void moduleConfig_newQuickActionTokensDualAppTargetsAndSnapshotCache() {
        try {
            // 4 new Option C Quick Action / Orb tokens
            for (String tok : java.util.List.of(
                    ModuleConfig.QA_ROTATION_LOCK,
                    ModuleConfig.QA_MEDIA_PLAY_PAUSE,
                    ModuleConfig.QA_BRIGHTNESS,
                    ModuleConfig.QA_SCAN)) {
                assertTrue("quick action token valid: " + tok, ModuleConfig.isValidQuickActionToken(tok));
                assertTrue("orb action token valid: " + tok, ModuleConfig.isValidOrbActionToken(tok));
                assertEquals(tok, ModuleConfig.normalizeQuickActionToken(" " + tok + " ", ModuleConfig.QA_HOME));
                assertEquals(tok, ModuleConfig.normalizeOrbActionToken(" " + tok + " "));
            }
            java.util.List<String> slots = ModuleConfig.parseQuickActionSlots(
                    "rotation_lock,media_play_pause,brightness,scan");
            assertEquals(
                    java.util.List.of("rotation_lock", "media_play_pause", "brightness", "scan"),
                    slots);
            assertEquals("rotation_lock,media_play_pause,brightness,scan",
                    ModuleConfig.serializeQuickActionSlots(slots));

            // Dual-App (u999) target formatting, extraction & normalization
            assertEquals("com.tencent.mm", ModuleConfig.formatAppTarget("com.tencent.mm", 0));
            assertEquals("com.tencent.mm", ModuleConfig.formatAppTarget("com.tencent.mm", -5));
            assertEquals("com.tencent.mm#999", ModuleConfig.formatAppTarget("com.tencent.mm", 999));
            assertEquals("com.tencent.mm", ModuleConfig.extractAppTargetPackage("com.tencent.mm#999"));
            assertEquals("com.tencent.mm", ModuleConfig.extractAppTargetPackage("app:com.tencent.mm#999"));
            assertEquals(999, ModuleConfig.extractAppTargetUserId("com.tencent.mm#999"));
            assertEquals(999, ModuleConfig.extractAppTargetUserId("app:com.tencent.mm#999"));
            assertEquals(0, ModuleConfig.extractAppTargetUserId("com.tencent.mm"));
            assertEquals(0, ModuleConfig.extractAppTargetUserId("com.tencent.mm#0"));
            assertEquals(0, ModuleConfig.extractAppTargetUserId("com.tencent.mm#abc"));

            assertEquals(
                    "com.tencent.mm,com.tencent.mm#999,com.tencent.mobileqq#999",
                    ModuleConfig.normalizePinnedWidgetApps(
                            " com.tencent.mm , com.tencent.mm#999, com.miui.fliphome, com.tencent.mm#999, "
                                    + "com.tencent.mobileqq#999, bad#0, bad#abc "));
            assertTrue(ModuleConfig.isValidQuickActionToken("app:com.tencent.mm#999"));
            assertFalse(ModuleConfig.isValidQuickActionToken("app:com.tencent.mm#0"));
            assertFalse(ModuleConfig.isValidQuickActionToken("app:com.miui.fliphome#999"));
            assertEquals(
                    "app:com.tencent.mm#999",
                    ModuleConfig.normalizeQuickActionToken(" app: com.tencent.mm#999 ", ModuleConfig.QA_HOME));

            // overrideUnlockLauncherApps refreshes the volatile ConfigSnapshot immediately
            ModuleConfig.overrideUnlockLauncherApps(false);
            assertFalse(ModuleConfig.unlockLauncherApps());
            ModuleConfig.overrideUnlockLauncherApps(true);
            assertTrue(ModuleConfig.unlockLauncherApps());
        } finally {
            ModuleConfig.clearUnlockLauncherAppsOverride();
        }
    }

    @Test
    public void coverDisplay_rot270ImeDensityAndCustomScale() {
        assertEquals(340, CoverDisplay.coverImeDensityDpi(Surface.ROTATION_270));
        assertEquals(340, CoverDisplay.coverImeDensityDpi(Surface.ROTATION_270, 100));
        assertEquals(289, CoverDisplay.coverImeDensityDpi(Surface.ROTATION_270, 85));
        assertEquals(420, CoverDisplay.coverImeDensityDpi(Surface.ROTATION_90));
        assertEquals(504, CoverDisplay.coverImeDensityDpi(Surface.ROTATION_180, 120));
    }

    @Test
    public void coverDisplay_nextCoverBrightnessLevelCyclesFor4095And255Scales() {
        final int auto = android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;
        final int manual = android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL;

        // bixi 4096-level backlight (maxVal = 4095): AUTO -> ~20% (819) -> ~55% (2252) -> ~90% (3686) -> AUTO (-1)
        int bixiLow = CoverDisplay.nextCoverBrightnessLevel(auto, 0, 4095);
        assertEquals(819, bixiLow);
        int bixiMed = CoverDisplay.nextCoverBrightnessLevel(manual, bixiLow, 4095);
        assertEquals(2252, bixiMed);
        int bixiHigh = CoverDisplay.nextCoverBrightnessLevel(manual, bixiMed, 4095);
        assertEquals(3686, bixiHigh);
        assertEquals(-1, CoverDisplay.nextCoverBrightnessLevel(manual, bixiHigh, 4095));
        // Threshold boundaries around 37% (1515) and 72% (2948)
        assertEquals(2252, CoverDisplay.nextCoverBrightnessLevel(manual, 1514, 4095));
        assertEquals(3686, CoverDisplay.nextCoverBrightnessLevel(manual, 1515, 4095));
        assertEquals(3686, CoverDisplay.nextCoverBrightnessLevel(manual, 2947, 4095));
        assertEquals(-1, CoverDisplay.nextCoverBrightnessLevel(manual, 2948, 4095));

        // Legacy 8-bit panel (maxVal = 255): AUTO -> ~20% (51) -> ~55% (140) -> ~90% (230) -> AUTO (-1)
        int legLow = CoverDisplay.nextCoverBrightnessLevel(auto, 0, 255);
        assertEquals(51, legLow);
        int legMed = CoverDisplay.nextCoverBrightnessLevel(manual, legLow, 255);
        assertEquals(140, legMed);
        int legHigh = CoverDisplay.nextCoverBrightnessLevel(manual, legMed, 255);
        assertEquals(230, legHigh);
        assertEquals(-1, CoverDisplay.nextCoverBrightnessLevel(manual, legHigh, 255));

        // Sub-255 maxVal safely clamps to 255 floor; JVM fallback maxScreenBrightnessInt >= 255
        assertEquals(51, CoverDisplay.nextCoverBrightnessLevel(auto, 0, 0));
        assertEquals(51, CoverDisplay.nextCoverBrightnessLevel(auto, 0, 100));
        assertTrue(CoverDisplay.maxScreenBrightnessInt() >= 255);
    }

    @Test
    public void modLog_hookHealthAndClearTimestampFiltering() {
        ModLog.recordHookHealth("z_test_hook", "ok");
        ModLog.recordHookHealth("a_test_hook", "degraded");
        ModLog.recordHookHealth("", "ignored");
        ModLog.recordHookHealth(null, "ignored");
        String health = ModLog.formatHookHealthSummary();
        assertTrue(health.contains("a_test_hook=degraded"));
        assertTrue(health.contains("z_test_hook=ok"));
        assertTrue(health.indexOf("a_test_hook=degraded") < health.indexOf("z_test_hook=ok"));

        // Timestamp-based logcat clear filter (replaces global logcat -c)
        String marker = "06-15 12:30:00.500";
        assertTrue(ModLog.isLogcatLineAtOrAfter("06-15 12:30:00.500  1000  1000 I MF2C: exact", marker));
        assertTrue(ModLog.isLogcatLineAtOrAfter("06-15 12:30:01.000  1000  1000 I MF2C: after", marker));
        assertFalse(ModLog.isLogcatLineAtOrAfter("06-15 12:29:59.999  1000  1000 I MF2C: before", marker));
        assertFalse(ModLog.isLogcatLineAtOrAfter("short", marker));
        assertFalse(ModLog.isLogcatLineAtOrAfter(null, marker));
        assertTrue(ModLog.isLogcatLineAtOrAfter("any line", null));

        // Year rollover (Dec -> Jan)
        assertTrue(ModLog.isLogcatLineAtOrAfter("01-01 00:00:00.001  1000  1000 I MF2C: newyear", "12-31 23:59:59.900"));
        assertFalse(ModLog.isLogcatLineAtOrAfter("12-31 23:59:59.900  1000  1000 I MF2C: oldyear", "01-01 00:00:00.001"));
    }

    @Test
    public void mainActivity_diagnosticRedactionHelpers() {
        // System, core, built-in deep-compat & module packages stay readable
        assertTrue(MainActivity.isPublicDiagnosticPackage("system"));
        assertTrue(MainActivity.isPublicDiagnosticPackage("android"));
        assertTrue(MainActivity.isPublicDiagnosticPackage("com.android.systemui"));
        assertTrue(MainActivity.isPublicDiagnosticPackage("com.miui.fliphome"));
        assertTrue(MainActivity.isPublicDiagnosticPackage("com.miui.voiceassist"));
        assertTrue(MainActivity.isPublicDiagnosticPackage("com.tencent.mm"));
        assertTrue(MainActivity.isPublicDiagnosticPackage("com.tencent.mm#999"));
        assertTrue(MainActivity.isPublicDiagnosticPackage("com.tencent.wetype"));
        assertTrue(MainActivity.isPublicDiagnosticPackage("com.android.settings"));
        assertTrue(MainActivity.isPublicDiagnosticPackage(BuildConfig.APPLICATION_ID));

        // Personal 3rd-party packages are redacted
        assertFalse(MainActivity.isPublicDiagnosticPackage("com.personal.bank"));
        assertFalse(MainActivity.isPublicDiagnosticPackage("com.personal.bank#999"));
        assertFalse(MainActivity.isPublicDiagnosticPackage("com.example.diary"));

        java.util.List<String> scopes = java.util.List.of(
                "system", "com.android.systemui", "com.tencent.mm", "com.personal.bank", "com.example.diary");
        assertEquals(
                "[system, com.android.systemui, com.tencent.mm, <redacted:2>]",
                MainActivity.formatDiagnosticPackageList(scopes, true));
        assertEquals(scopes.toString(), MainActivity.formatDiagnosticPackageList(scopes, false));

        // Action tokens & lists (preserving Dual-App indicator while masking package name)
        assertEquals("rotation_lock", MainActivity.formatDiagnosticActionToken("rotation_lock", true));
        assertEquals("app:com.tencent.mm#999", MainActivity.formatDiagnosticActionToken("app:com.tencent.mm#999", true));
        assertEquals("app:<redacted>", MainActivity.formatDiagnosticActionToken("app:com.personal.bank", true));
        assertEquals("app:<redacted>#999", MainActivity.formatDiagnosticActionToken("app:com.personal.bank#999", true));
        assertEquals(
                "[home, app:com.tencent.mm, app:<redacted>, scan]",
                MainActivity.formatDiagnosticActionList(
                        java.util.List.of("home", "app:com.tencent.mm", "app:com.personal.bank", "scan"),
                        true));

        // Runtime log line redaction masks personal packages without altering public tags
        String redactedLine = MainActivity.redactDiagnosticLogLine(
                "06-15 12:00:00.000 I/MF2C.Compat: pkg=com.personal.bank dual=com.personal.bank.sub sys=com.android.systemui",
                java.util.List.of("com.personal.bank.sub", "com.personal.bank"));
        assertEquals(
                "06-15 12:00:00.000 I/MF2C.Compat: pkg=<redacted-pkg> dual=<redacted-pkg> sys=com.android.systemui",
                redactedLine);
    }

    public static final class OverloadSample {
        public String handle(String v) { return "str:" + v; }
        public String handle(Integer v) { return "intObj:" + v; }
        public String handle(int v) { return "intPrim:" + v; }
    }

    @Test
    public void coverGeometry_findMethodOverloadSafeCache() throws Exception {
        java.lang.reflect.Method mStr = CoverGeometry.findMethod(OverloadSample.class, "handle", String.class);
        java.lang.reflect.Method mIntObj = CoverGeometry.findMethod(OverloadSample.class, "handle", Integer.class);
        java.lang.reflect.Method mIntPrim = CoverGeometry.findMethod(OverloadSample.class, "handle", int.class);
        java.lang.reflect.Method mMissing = CoverGeometry.findMethod(OverloadSample.class, "handle", Long.class);

        assertNotNull(mStr);
        assertNotNull(mIntObj);
        assertNotNull(mIntPrim);
        assertNull(mMissing);

        OverloadSample sample = new OverloadSample();
        assertEquals("str:hi", mStr.invoke(sample, "hi"));
        assertEquals("intObj:7", mIntObj.invoke(sample, Integer.valueOf(7)));
        assertEquals("intPrim:9", mIntPrim.invoke(sample, 9));
    }

    @Test
    public void coverResourceOverlay_staticMultiConfigPolicyAndUserDiffing() {
        // Overlay enablement depends only on runtime + feature switches, never fold state
        assertTrue(CoverResourceOverlay.shouldOverlayBeEnabled(true, true, true));
        assertFalse(CoverResourceOverlay.shouldOverlayBeEnabled(false, true, true));
        assertFalse(CoverResourceOverlay.shouldOverlayBeEnabled(true, false, true));
        assertFalse(CoverResourceOverlay.shouldOverlayBeEnabled(true, true, false));

        // All 4 status-bar dimens and all 4 inner-screen qualifiers are distinct and present
        assertEquals(4, CoverResourceOverlay.STATUS_BAR_DIMEN_RESOURCES.length);
        assertEquals(4, CoverResourceOverlay.INNER_SCREEN_CONFIGS.length);
        java.util.Set<String> uniqueConfigs = new java.util.HashSet<>(
                java.util.Arrays.asList(CoverResourceOverlay.INNER_SCREEN_CONFIGS));
        assertEquals(4, uniqueConfigs.size());
        assertTrue(uniqueConfigs.contains("w320dp-h720dp"));
        assertTrue(uniqueConfigs.contains("w720dp-h320dp"));
        assertTrue(uniqueConfigs.contains("h720dp"));
        assertTrue(uniqueConfigs.contains("w720dp"));

        // Cover-screen configs (native, rotated, BoundsCompat 0.8x/0.7x/0.65x, WeChat, IME) all resolve to 30 px
        assertEquals(CoverResourceOverlay.COVER_APP_STATUS_BAR_PX, CoverResourceOverlay.resolveStaticOverlayPx(372, 428));
        assertEquals(CoverResourceOverlay.COVER_APP_STATUS_BAR_PX, CoverResourceOverlay.resolveStaticOverlayPx(428, 372));
        assertEquals(CoverResourceOverlay.COVER_APP_STATUS_BAR_PX, CoverResourceOverlay.resolveStaticOverlayPx(249, 428));
        assertEquals(CoverResourceOverlay.COVER_APP_STATUS_BAR_PX, CoverResourceOverlay.resolveStaticOverlayPx(311, 535));
        assertEquals(CoverResourceOverlay.COVER_APP_STATUS_BAR_PX, CoverResourceOverlay.resolveStaticOverlayPx(356, 612));
        assertEquals(CoverResourceOverlay.COVER_APP_STATUS_BAR_PX, CoverResourceOverlay.resolveStaticOverlayPx(383, 659));
        assertEquals(CoverResourceOverlay.COVER_APP_STATUS_BAR_PX, CoverResourceOverlay.resolveStaticOverlayPx(372, 655));

        // Unfolded inner-screen configs (portrait, landscape, small/large/extreme DPI) all resolve to 146 px
        assertEquals(CoverResourceOverlay.NATIVE_INNER_STATUS_BAR_PX, CoverResourceOverlay.resolveStaticOverlayPx(377, 896));
        assertEquals(CoverResourceOverlay.NATIVE_INNER_STATUS_BAR_PX, CoverResourceOverlay.resolveStaticOverlayPx(896, 377));
        assertEquals(CoverResourceOverlay.NATIVE_INNER_STATUS_BAR_PX, CoverResourceOverlay.resolveStaticOverlayPx(445, 1059));
        assertEquals(CoverResourceOverlay.NATIVE_INNER_STATUS_BAR_PX, CoverResourceOverlay.resolveStaticOverlayPx(326, 776));
        assertEquals(CoverResourceOverlay.NATIVE_INNER_STATUS_BAR_PX, CoverResourceOverlay.resolveStaticOverlayPx(306, 728));

        // User diffing never re-notifies already-enabled user 0 when Dual Apps u999 starts later
        java.util.Set<Integer> u0Enabled = java.util.Set.of(0);
        assertEquals(
                java.util.List.of(999),
                CoverResourceOverlay.selectUsersNeedingUpdate(new int[]{0, 999}, u0Enabled, true));
        assertEquals(
                java.util.List.of(),
                CoverResourceOverlay.selectUsersNeedingUpdate(new int[]{0, 999}, java.util.Set.of(0, 999), true));
        assertEquals(
                java.util.List.of(0),
                CoverResourceOverlay.selectUsersNeedingUpdate(new int[]{0, 999}, u0Enabled, false));

        // Cache fast-path detects newly started users and setting flips without touching OMS on fold/unfold
        assertTrue(CoverResourceOverlay.allUsersMatchCache(new int[]{0}, u0Enabled, Boolean.TRUE, true));
        assertFalse(CoverResourceOverlay.allUsersMatchCache(new int[]{0, 999}, u0Enabled, Boolean.TRUE, true));
        assertFalse(CoverResourceOverlay.allUsersMatchCache(new int[]{0}, u0Enabled, Boolean.TRUE, false));
        assertTrue(CoverResourceOverlay.allUsersMatchCache(new int[]{0, 999}, java.util.Set.of(), Boolean.FALSE, false));
        assertFalse(CoverResourceOverlay.allUsersMatchCache(new int[]{0}, u0Enabled, null, true));
    }
}
