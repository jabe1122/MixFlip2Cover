package io.github.jabe1122.mixflip2cover;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.UserHandle;
import android.os.UserManager;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Display;
import android.view.DisplayCutout;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import io.github.libxposed.api.XposedModule;

/**
 * Configuration-qualified FabricatedOverlay for @android:dimen/status_bar_height* on the MIX Flip 2 cover screen.
 *
 * Why a single persistent multi-config FabricatedOverlay instead of fold-state toggling:
 * 1. Toggling an "android"-targeted RRO via OverlayManagerService.setEnabled() on every fold/unfold broadcasts
 *    ApplicationInfo updates and CONFIG_ASSETS_PATHS to every running process on the device, causing a ~150 ms
 *    system_server android.fg stall and forcing Tencent Tinker-patched apps (WeChat, WeChat Input Method, etc.)
 *    to self-terminate (SIGKILL) and cold-restart on every fold/unfold transition.
 * 2. On MIX Flip 2 (bixi), all cover-screen configurations (native 372x428 dp, BoundsCompat 0.8x 311x535 dp,
 *    0.7x 356x612 dp, 0.65x 383x659 dp, and cover IME 372x655 dp) stay strictly below 720 dp on both axes,
 *    while the unfolded inner display (1224x2912 -> 377x896 dp at 520 dpi; 306x728 dp even at 640 dpi) always
 *    reaches >= 720 dp on its long axis. Mirrors Xiaomi's stock DevicesAndroidOverlay (w320dp-h720dp /
 *    w720dp-h320dp) plus h720dp / w720dp so default "" supplies 30 px on the cover screen and >= 720 dp
 *    qualifiers supply the native 146 px on the inner screen with zero OMS commits on fold/unfold.
 * 3. A positive cover value (30 px instead of 0) prevents third-party ImmersionBar / StatusBarUtil / QMUI SDKs
 *    from falling back to `dp2px(25)` when they read a status-bar height <= 0.
 * 4. Core system processes (system_server, SystemUI, the cover launcher) are guarded in memory by
 *    {@link #installCoreResourceGuard} so they keep the native 114 px cover status-bar geometry.
 *
 * Persistence safety: the overlay is owned by "android" and would otherwise survive removal of this module. It is
 * therefore unregistered on every shutdown/reboot ({@link #removeAll}) and on the explicit "restore system"
 * request, and registered once after boot only while the module is active.
 */
final class CoverResourceOverlay {
    private static final String TAG = "MF2C.Overlay";
    private static final String OWNING_PACKAGE = "android";
    private static final String TARGET_PACKAGE = "android";
    static final String OVERLAY_NAME = "mixflip2cover_statusbar";
    /** Overlay names/owners used by pre-release builds; removed on first sync. */
    private static final String[][] LEGACY_OVERLAYS = {
            {"flipduo_cover_statusbar_v1", "android"},
            {"flipduo_cover_statusbar_v1", "com.android.systemui"},
    };
    static final String[] STATUS_BAR_DIMEN_RESOURCES = {
            "android:dimen/status_bar_height",
            "android:dimen/status_bar_height_default",
            "android:dimen/status_bar_height_portrait",
            "android:dimen/status_bar_height_landscape"
    };
    /** Minimum dp along either axis that identifies the unfolded inner display (matching DevicesAndroidOverlay). */
    static final int INNER_SCREEN_MIN_DP = 720;
    /**
     * Configuration qualifiers mapped to {@link #NATIVE_INNER_STATUS_BAR_PX} inside the static FabricatedOverlay.
     * Includes both Xiaomi's stock w320dp-h720dp / w720dp-h320dp and h720dp / w720dp so extreme accessibility
     * densities (e.g. 640 dpi -> 306x728 dp) also resolve 146 px while cover configs (<= 659 dp) fall through to "".
     */
    static final String[] INNER_SCREEN_CONFIGS = {
            "h720dp",
            "w720dp",
            "w320dp-h720dp",
            "w720dp-h320dp"
    };

    static final int NATIVE_COVER_STATUS_BAR_PX = 114;
    static final int NATIVE_INNER_STATUS_BAR_PX = 146;
    static final int COVER_APP_STATUS_BAR_PX = 30;
    /** Max patched px returned by the 30 px FabricatedOverlay (including BoundsCompat scaling). */
    static final int CORE_GUARD_MAX_PATCHED_PX = 48;
    /** Any display whose longer edge reaches this size is the inner panel (2912 px); the cover panel is 1392 px. */
    private static final int INNER_DISPLAY_MIN_LONG_EDGE = 2000;

    /** Lock-free bounded cache of resource-id -> "is a status bar height dimen" decisions. */
    private static final int STATUS_HEIGHT_CACHE_MAX = 2048;
    private static final ConcurrentHashMap<Long, Boolean> statusHeightIdCache = new ConcurrentHashMap<>(256);
    private static volatile boolean dmgProbed;
    private static volatile Object dmgInstance;
    private static volatile Method dmgGetDisplayInfoMethod;
    private static volatile Method dmgGetRealDisplayMethod;
    private static volatile Field diLogicalWidthField;
    private static volatile Field diLogicalHeightField;
    private static volatile Context observedContext;
    private static final Set<Integer> previouslyEnabledUsers = new LinkedHashSet<>();
    private static final Set<Integer> syncedUsers = new LinkedHashSet<>();
    private static Boolean lastCommittedEnabled;
    private static boolean observing;
    private static boolean valueRegisteredThisBoot;
    private static boolean legacyCleaned;
    private static boolean syncedOnce;
    private static volatile boolean lastFoldedState;
    private static volatile boolean shuttingDown;
    private static volatile boolean uninstalled;

    private CoverResourceOverlay() {}

    static void installCoreResourceGuard(XposedModule module) {
        try {
            for (String name : new String[]{"getDimensionPixelSize", "getDimensionPixelOffset"}) {
                module.hook(Resources.class.getDeclaredMethod(name, int.class)).intercept(chain -> {
                    Object res = chain.proceed();
                    try {
                        if (res instanceof Integer val && val <= CORE_GUARD_MAX_PATCHED_PX) {
                            Resources r = (Resources) chain.getThisObject();
                            int id = (Integer) chain.getArg(0);
                            if (isStatusHeightResource(r, id)) {
                                return Integer.valueOf(nativeStatusBarPx(r));
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                    return res;
                });
            }

            module.hook(Resources.class.getDeclaredMethod("getDimension", int.class)).intercept(chain -> {
                Object res = chain.proceed();
                try {
                    if (res instanceof Float val && val <= CORE_GUARD_MAX_PATCHED_PX + 0.5f) {
                        Resources r = (Resources) chain.getThisObject();
                        int id = (Integer) chain.getArg(0);
                        if (isStatusHeightResource(r, id)) {
                            return Float.valueOf((float) nativeStatusBarPx(r));
                        }
                    }
                } catch (Throwable ignored) {
                }
                return res;
            });

            module.hook(Resources.class.getDeclaredMethod("getValue", int.class, TypedValue.class, boolean.class)).intercept(chain -> {
                Object res = chain.proceed();
                try {
                    TypedValue out = (TypedValue) chain.getArg(1);
                    if (out != null && out.type == TypedValue.TYPE_DIMENSION) {
                        Resources r = (Resources) chain.getThisObject();
                        if (out.data == 0 || isPatchedDimenPx(out.data, r)) {
                            int id = (Integer) chain.getArg(0);
                            if (isStatusHeightResource(r, id)) {
                                int px = nativeStatusBarPx(r);
                                out.data = (px << TypedValue.COMPLEX_MANTISSA_SHIFT) | TypedValue.COMPLEX_UNIT_PX;
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
                return res;
            });
        } catch (Throwable t) {
            Log.w(TAG, "core resource guard unavailable", t);
        }

        try {
            Class<?> sbu = Class.forName("com.android.internal.policy.SystemBarUtils");
            try {
                Method m1 = sbu.getDeclaredMethod("getStatusBarHeight", Resources.class, DisplayCutout.class);
                module.hook(m1).intercept(chain -> {
                    Object res = chain.proceed();
                    try {
                        if (res instanceof Integer val && val <= CORE_GUARD_MAX_PATCHED_PX) {
                            return Integer.valueOf(nativeStatusBarPx((Resources) chain.getArg(0)));
                        }
                    } catch (Throwable ignored) {
                    }
                    return res;
                });
            } catch (NoSuchMethodException ignored) {
            }
            try {
                Method m2 = sbu.getDeclaredMethod("getStatusBarHeightForRotation", Context.class, int.class);
                module.hook(m2).intercept(chain -> {
                    Object res = chain.proceed();
                    try {
                        if (res instanceof Integer val && val <= CORE_GUARD_MAX_PATCHED_PX) {
                            Context c = (Context) chain.getArg(0);
                            return Integer.valueOf(nativeStatusBarPx(c == null ? null : c.getResources()));
                        }
                    } catch (Throwable ignored) {
                    }
                    return res;
                });
            } catch (NoSuchMethodException ignored) {
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean isPatchedDimenPx(int data, Resources r) {
        DisplayMetrics dm = r != null ? r.getDisplayMetrics() : null;
        float px = dm != null ? TypedValue.complexToDimension(data, dm) : TypedValue.complexToFloat(data);
        return px <= CORE_GUARD_MAX_PATCHED_PX + 0.5f;
    }

    private static void ensureDmgReflection() {
        if (dmgProbed) return;
        dmgProbed = true;
        try {
            Class<?> dmgClass = Class.forName("android.hardware.display.DisplayManagerGlobal");
            Object inst = dmgClass.getDeclaredMethod("getInstance").invoke(null);
            dmgInstance = inst;
            if (inst != null) {
                Method getInfo = dmgClass.getDeclaredMethod("getDisplayInfo", int.class);
                getInfo.setAccessible(true);
                dmgGetDisplayInfoMethod = getInfo;
                Method getReal = dmgClass.getDeclaredMethod("getRealDisplay", int.class);
                getReal.setAccessible(true);
                dmgGetRealDisplayMethod = getReal;
            }
            Class<?> diClass = Class.forName("android.view.DisplayInfo");
            Field fw = diClass.getDeclaredField("logicalWidth");
            fw.setAccessible(true);
            diLogicalWidthField = fw;
            Field fh = diClass.getDeclaredField("logicalHeight");
            fh.setAccessible(true);
            diLogicalHeightField = fh;
        } catch (Throwable ignored) {
        }
    }

    private static int nativeStatusBarPx(Resources r) {
        try {
            if (r != null) {
                DisplayMetrics dm = r.getDisplayMetrics();
                if (dm != null && Math.max(dm.widthPixels, dm.heightPixels) >= INNER_DISPLAY_MIN_LONG_EDGE) {
                    return NATIVE_INNER_STATUS_BAR_PX;
                }
            }
            Display d = resolveDefaultDisplay(null);
            if (d != null && !CoverDisplay.isOuterDisplay(d)) {
                return NATIVE_INNER_STATUS_BAR_PX;
            }
        } catch (Throwable ignored) {
        }
        return NATIVE_COVER_STATUS_BAR_PX;
    }

    /**
     * system_server only: registers the static multi-config overlay once at boot, tracks module setting changes,
     * and enables newly started secondary profiles (e.g. Dual Apps u999 / Work Profile u10) without touching user 0.
     */
    static synchronized void observe(Context context) {
        if (android.os.Process.myUid() != 1000) return;
        if (context != null) observedContext = context;
        if (observing) return;
        observing = true;
        try {
            if (context != null) {
                IntentFilter userFilter = new IntentFilter();
                userFilter.addAction("android.intent.action.USER_STARTED");
                userFilter.addAction(Intent.ACTION_USER_UNLOCKED);
                context.registerReceiver(new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context c, Intent intent) {
                        syncForFoldState(lastFoldedState);
                    }
                }, userFilter, null, new Handler(Looper.getMainLooper()), Context.RECEIVER_NOT_EXPORTED);
            }
        } catch (Throwable ignored) {
        }
        lastFoldedState = isDefaultDisplayOuter(context);
        ModuleConfig.addListener(() -> syncForFoldState(lastFoldedState));
        syncForFoldState(lastFoldedState);
    }

    static synchronized void sync(Context context) {
        if (shuttingDown || uninstalled || android.os.Process.myUid() != 1000) return;
        if (context != null) observedContext = context;
        boolean folded = isDefaultDisplayOuter(context);
        if (folded == lastFoldedState && syncedOnce) return;
        syncForFoldState(folded);
    }

    static boolean isDefaultDisplayOuter(Context context) {
        boolean imeClamped = false;
        try {
            ensureDmgReflection();
            Object dmg = dmgInstance;
            Method getInfo = dmgGetDisplayInfoMethod;
            Field fw = diLogicalWidthField;
            Field fh = diLogicalHeightField;
            if (dmg != null && getInfo != null && fw != null && fh != null) {
                Object info = getInfo.invoke(dmg, Display.DEFAULT_DISPLAY);
                if (info != null) {
                    int w = fw.getInt(info);
                    int h = fh.getInt(info);
                    if (CoverDisplay.isOuterDimensions(w, h)) return true;
                    imeClamped = (w == CoverDisplay.CAMERA_LEFT && h == CoverDisplay.HEIGHT)
                            || (w == CoverDisplay.HEIGHT && h == CoverDisplay.CAMERA_LEFT);
                    if (w > 0 && h > 0 && !imeClamped) return false;
                }
            }
        } catch (Throwable ignored) {
        }
        Display d = resolveDefaultDisplay(context);
        return d != null ? CoverDisplay.isOuterDisplay(d) : imeClamped;
    }

    /** Overlay manager handles resolved once per process. */
    private static final class Om {
        Object service;
        Class<?> fabClass, idClass, txBuilderClass, txClass;
        Constructor<?> fabCtor;
        Method setOwningPkg, setResDimen, getId, getOverlayInfo, registerFab, unregisterFab, setEnabled, buildTx, commit;

        static Om get() throws ReflectiveOperationException {
            Class<?> smClass = Class.forName("android.os.ServiceManager");
            IBinder binder = (IBinder) smClass.getDeclaredMethod("getService", String.class).invoke(null, "overlay");
            if (binder == null) return null;
            Om o = new Om();
            o.service = Class.forName("android.content.om.IOverlayManager$Stub")
                    .getDeclaredMethod("asInterface", IBinder.class).invoke(null, binder);
            if (o.service == null) return null;
            o.fabClass = Class.forName("android.content.om.FabricatedOverlay");
            o.idClass = Class.forName("android.content.om.OverlayIdentifier");
            o.txBuilderClass = Class.forName("android.content.om.OverlayManagerTransaction$Builder");
            o.txClass = Class.forName("android.content.om.OverlayManagerTransaction");
            o.fabCtor = o.fabClass.getDeclaredConstructor(String.class, String.class);
            o.setOwningPkg = o.fabClass.getDeclaredMethod("setOwningPackage", String.class);
            o.setResDimen = o.fabClass.getDeclaredMethod("setResourceValue", String.class, float.class, int.class, String.class);
            o.getId = o.fabClass.getDeclaredMethod("getIdentifier");
            o.getOverlayInfo = o.service.getClass().getMethod("getOverlayInfoByIdentifier", o.idClass, int.class);
            o.registerFab = o.txBuilderClass.getDeclaredMethod("registerFabricatedOverlay", o.fabClass);
            o.unregisterFab = o.txBuilderClass.getDeclaredMethod("unregisterFabricatedOverlay", o.idClass);
            o.setEnabled = o.txBuilderClass.getDeclaredMethod("setEnabled", o.idClass, boolean.class, int.class);
            o.buildTx = o.txBuilderClass.getDeclaredMethod("build");
            o.commit = o.service.getClass().getMethod("commit", o.txClass);
            return o;
        }

        Object identifier(String name, String owner) throws ReflectiveOperationException {
            Object fab = fabCtor.newInstance(name, TARGET_PACKAGE);
            setOwningPkg.invoke(fab, owner);
            return getId.invoke(fab);
        }

        Object info(Object id, int user) throws ReflectiveOperationException {
            return getOverlayInfo.invoke(service, id, user);
        }
    }

    /**
     * Users whose overlay state is managed: user 0, current foreground user, all running profile users
     * (including HyperOS Dual Apps u999 / Work Profile u10), plus any previously enabled users so switching
     * away while folded still disables them on unfold.
     */
    private static int[] managedUsers() {
        LinkedHashSet<Integer> users = new LinkedHashSet<>();
        users.add(0);
        try {
            Object current = android.app.ActivityManager.class.getMethod("getCurrentUser").invoke(null);
            if (current instanceof Integer cur && cur >= 0) users.add(cur);
        } catch (Throwable ignored) {
        }
        try {
            Object ams = android.app.ActivityManager.class.getMethod("getService").invoke(null);
            if (ams != null) {
                Object running = ams.getClass().getMethod("getRunningUserIds").invoke(ams);
                if (running instanceof int[] ids) {
                    for (int id : ids) {
                        if (id >= 0) users.add(id);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        Context ctx = observedContext;
        if (ctx != null) {
            try {
                UserManager um = ctx.getSystemService(UserManager.class);
                if (um != null) {
                    List<UserHandle> profiles = um.getUserProfiles();
                    if (profiles != null) {
                        for (UserHandle uh : profiles) {
                            if (uh == null) continue;
                            try {
                                int uid = (Integer) UserHandle.class.getMethod("getIdentifier").invoke(uh);
                                if (uid >= 0 && um.isUserRunning(uh)) users.add(uid);
                            } catch (Throwable ignored) {
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        users.addAll(previouslyEnabledUsers);
        int[] out = new int[users.size()];
        int i = 0;
        for (int u : users) out[i++] = u;
        return out;
    }

    /**
     * Overlay state depends solely on module settings, NEVER on fold state, so fold/unfold transitions never
     * commit an OverlayManagerService transaction or trigger ApplicationInfo/CONFIG_ASSETS_PATHS broadcasts.
     */
    static boolean shouldOverlayBeEnabled(
            boolean runtimeActive, boolean immersiveEnabled, boolean universalCompatEnabled) {
        return runtimeActive && immersiveEnabled && universalCompatEnabled;
    }

    /** Returns only users whose current overlay enablement differs from {@code targetEnabled}. */
    static List<Integer> selectUsersNeedingUpdate(
            int[] users, Set<Integer> currentlyEnabledUsers, boolean targetEnabled) {
        ArrayList<Integer> out = new ArrayList<>();
        if (users == null) return out;
        for (int user : users) {
            boolean enabled = currentlyEnabledUsers != null && currentlyEnabledUsers.contains(user);
            if (enabled != targetEnabled) {
                out.add(user);
            }
        }
        return out;
    }

    /** Fast-path check: true when cached OMS state already matches {@code targetEnabled} for all {@code users}. */
    static boolean allUsersMatchCache(
            int[] users, Set<Integer> cachedEnabledUsers, Boolean cachedEnabled, boolean targetEnabled) {
        if (cachedEnabled == null || cachedEnabled.booleanValue() != targetEnabled || users == null) {
            return false;
        }
        if (!targetEnabled) {
            return cachedEnabledUsers == null || cachedEnabledUsers.isEmpty();
        }
        if (cachedEnabledUsers == null) return false;
        for (int user : users) {
            if (!cachedEnabledUsers.contains(user)) return false;
        }
        return true;
    }

    /** Models static qualifier matching of {@link #INNER_SCREEN_CONFIGS} vs the default "" entry. */
    static int resolveStaticOverlayPx(int widthDp, int heightDp) {
        if (widthDp >= INNER_SCREEN_MIN_DP || heightDp >= INNER_SCREEN_MIN_DP) {
            return NATIVE_INNER_STATUS_BAR_PX;
        }
        return COVER_APP_STATUS_BAR_PX;
    }

    static synchronized void syncForFoldState(boolean coverFolded) {
        if (shuttingDown || uninstalled || android.os.Process.myUid() != 1000) return;
        lastFoldedState = coverFolded;
        syncedOnce = true;
        boolean shouldEnable = shouldOverlayBeEnabled(
                FrameworkRuntime.active(),
                ModuleConfig.immersiveEnabled(),
                ModuleConfig.universalCompatEnabled());
        int[] users = managedUsers();
        // Fast path: once registered and enabled for all running users, fold/unfold is a zero-IPC no-op.
        if ((!shouldEnable || valueRegisteredThisBoot) && legacyCleaned
                && allUsersMatchCache(users, syncedUsers, lastCommittedEnabled, shouldEnable)) {
            return;
        }
        try {
            Om om = Om.get();
            if (om == null) return;
            Object identifier = om.identifier(OVERLAY_NAME, OWNING_PACKAGE);

            boolean registered = false;
            Set<Integer> currentlyEnabled = new LinkedHashSet<>();
            List<Integer> reachableUsers = new ArrayList<>(users.length);
            for (int user : users) {
                Object info;
                try {
                    info = om.info(identifier, user);
                } catch (Throwable ignored) {
                    continue;
                }
                reachableUsers.add(user);
                if (info != null) {
                    registered = true;
                    if (Boolean.TRUE.equals(info.getClass().getMethod("isEnabled").invoke(info))) {
                        currentlyEnabled.add(user);
                    }
                }
            }
            int[] reachableArray = new int[reachableUsers.size()];
            for (int i = 0; i < reachableUsers.size(); i++) reachableArray[i] = reachableUsers.get(i);

            List<Integer> usersToChange = selectUsersNeedingUpdate(reachableArray, currentlyEnabled, shouldEnable);
            boolean needRegister = shouldEnable && !valueRegisteredThisBoot;
            boolean needLegacyCheck = !legacyCleaned;
            if (!needRegister && !needLegacyCheck && usersToChange.isEmpty()) {
                lastCommittedEnabled = shouldEnable;
                syncedUsers.clear();
                if (shouldEnable) {
                    syncedUsers.addAll(currentlyEnabled);
                    previouslyEnabledUsers.addAll(currentlyEnabled);
                } else {
                    previouslyEnabledUsers.clear();
                }
                return;
            }
            if (!shouldEnable && !registered && legacyCleaned) {
                lastCommittedEnabled = Boolean.FALSE;
                syncedUsers.clear();
                previouslyEnabledUsers.clear();
                return;
            }

            Object builder = om.txBuilderClass.getDeclaredConstructor().newInstance();
            boolean txHasOps = false;
            boolean didLegacyClean = false;
            boolean didRegister = false;
            if (needLegacyCheck) {
                for (String[] legacy : LEGACY_OVERLAYS) {
                    try {
                        Object legacyId = om.identifier(legacy[0], legacy[1]);
                        if (om.info(legacyId, 0) != null) {
                            om.unregisterFab.invoke(builder, legacyId);
                            txHasOps = true;
                        }
                    } catch (Throwable ignored) {
                    }
                }
                didLegacyClean = true;
            }
            if (needRegister) {
                Object fab = om.fabCtor.newInstance(OVERLAY_NAME, TARGET_PACKAGE);
                om.setOwningPkg.invoke(fab, OWNING_PACKAGE);
                for (String resName : STATUS_BAR_DIMEN_RESOURCES) {
                    // Cover screen & BoundsCompat (< 720 dp on both axes) match default "" -> 30 px.
                    om.setResDimen.invoke(fab, resName, (float) COVER_APP_STATUS_BAR_PX, TypedValue.COMPLEX_UNIT_PX, null);
                    // Unfolded inner screen (>= 720 dp on long axis) matches INNER_SCREEN_CONFIGS -> 146 px.
                    for (String innerConfig : INNER_SCREEN_CONFIGS) {
                        om.setResDimen.invoke(
                                fab, resName, (float) NATIVE_INNER_STATUS_BAR_PX, TypedValue.COMPLEX_UNIT_PX, innerConfig);
                    }
                }
                om.registerFab.invoke(builder, fab);
                txHasOps = true;
                didRegister = true;
                registered = true;
            }
            if (registered) {
                // On initial registration this boot, enable for all reachable users. Afterwards, only touch
                // users whose enablement actually changed so starting a secondary profile (e.g. Dual Apps u999)
                // never re-broadcasts ApplicationInfo updates to user 0.
                List<Integer> targetUsers = didRegister ? reachableUsers : usersToChange;
                for (int user : targetUsers) {
                    try {
                        om.setEnabled.invoke(builder, identifier, shouldEnable, user);
                        txHasOps = true;
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (txHasOps) {
                om.commit.invoke(om.service, om.buildTx.invoke(builder));
            }
            // Latch state ONLY after commit succeeds so transient early-boot failures retry on next sync.
            if (didLegacyClean) legacyCleaned = true;
            if (didRegister) valueRegisteredThisBoot = true;
            lastCommittedEnabled = shouldEnable;
            syncedUsers.clear();
            if (shouldEnable) {
                for (int user : reachableUsers) {
                    syncedUsers.add(user);
                    previouslyEnabledUsers.add(user);
                }
            } else {
                previouslyEnabledUsers.clear();
            }
            if (txHasOps) {
                ModLog.i(TAG, "status bar overlay synced enabled=" + shouldEnable
                        + " registered=" + didRegister
                        + " users=" + (didRegister ? reachableUsers.size() : usersToChange.size()));
            }
        } catch (Throwable t) {
            Log.w(TAG, "status bar overlay sync skipped", t);
        }
    }

    static synchronized void onShutdown() {
        shuttingDown = true;
        removeAll();
    }

    static synchronized void setUninstalled(boolean removed) {
        uninstalled = removed;
        if (removed) {
            removeAll();
        }
    }

    /**
     * Unregisters this module's overlay (and pre-release leftovers). Called on shutdown/reboot and when the user
     * requests "restore system defaults", so nothing persists once the module is disabled or uninstalled.
     */
    static synchronized void removeAll() {
        if (android.os.Process.myUid() != 1000) return;
        try {
            Om om = Om.get();
            if (om == null) return;
            Object builder = om.txBuilderClass.getDeclaredConstructor().newInstance();
            boolean any = false;
            Object id = om.identifier(OVERLAY_NAME, OWNING_PACKAGE);
            if (om.info(id, 0) != null) {
                om.unregisterFab.invoke(builder, id);
                any = true;
            }
            for (String[] legacy : LEGACY_OVERLAYS) {
                Object legacyId = om.identifier(legacy[0], legacy[1]);
                if (om.info(legacyId, 0) != null) {
                    om.unregisterFab.invoke(builder, legacyId);
                    any = true;
                }
            }
            if (any) om.commit.invoke(om.service, om.buildTx.invoke(builder));
            valueRegisteredThisBoot = false;
            lastCommittedEnabled = null;
            syncedUsers.clear();
            previouslyEnabledUsers.clear();
            Log.i(TAG, "status bar overlay removed");
        } catch (Throwable t) {
            Log.w(TAG, "status bar overlay removal failed", t);
        }
    }

    private static Display resolveDefaultDisplay(Context context) {
        try {
            if (context != null) {
                DisplayManager dm = context.getSystemService(DisplayManager.class);
                if (dm != null) {
                    Display d = dm.getDisplay(Display.DEFAULT_DISPLAY);
                    if (d != null) return d;
                }
            }
            ensureDmgReflection();
            Object dmg = dmgInstance;
            Method getReal = dmgGetRealDisplayMethod;
            if (dmg != null && getReal != null) {
                return (Display) getReal.invoke(dmg, Display.DEFAULT_DISPLAY);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    static boolean isStatusHeightResource(Resources r, int id) {
        if (id == 0 || r == null) return false;
        long cacheKey = ((id >>> 24) == 0x01)
                ? (id & 0xffffffffL)
                : ((((long) System.identityHashCode(r)) << 32) | (id & 0xffffffffL));
        Boolean cached = statusHeightIdCache.get(cacheKey);
        if (cached != null) return cached;
        try {
            String entry = r.getResourceEntryName(id);
            boolean match = entry != null && (entry.equals("status_bar_height")
                    || entry.startsWith("status_bar_height_")
                    || entry.equals("all_in_one_status_bar_height")
                    || entry.equals("miui_status_bar_height"));
            if (statusHeightIdCache.size() >= STATUS_HEIGHT_CACHE_MAX) {
                statusHeightIdCache.clear();
            }
            statusHeightIdCache.put(cacheKey, match);
            return match;
        } catch (Throwable e) {
            return false;
        }
    }
}
