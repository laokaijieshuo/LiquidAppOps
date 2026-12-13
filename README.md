# Liquid AppOps

A modern Android 13+ AppOps permission manager built with **Jetpack Compose** and **Liquid Glass**
(real-time background blur + aurora gradients + refractive glass borders + a full motion system),
powered by Root (`su` / KernelSU).

Developed by **S.Maki**.

## Features

- **Liquid Glass UI**: Dynamic aurora background (`LiquidWallpaperBackground`) paired with real-time
  blurred translucent glass cards (`LiquidGlassCard` via Haze) and specular edge highlights.
- **Custom Wallpaper**: Pick any photo from the gallery as the app background, plus 4 built-in
  themes, a dim layer and a blur-radius slider — everything saved across launches.
- **Motion System** (`ui/theme/LiquidMotion.kt`):
  - Staggered list entrance (fade + rise, 28 ms per row, capped at 9 steps)
  - "Liquid press" feedback — cards and pills compress with a spring rebound instead of a ripple
  - Sliding glass indicator in the bottom nav (Canvas, interpolated tab position and tint)
  - Animated screen push/pop (`AnimatedContent` + slide + fade + scale)
  - Sheen sweep across the key glass surfaces (top bar, nav pill, appearance sheet)
  - Animated search-field focus glow, animated counts, animated pills and op-mode selectors
  - Shimmer skeleton while the app list loads
  - Haptic tick on mode / tab changes
  - Global on/off switch in the appearance sheet for people who dislike motion
- **Root AppOps Engine**: Direct execution via `su -c "cmd appops get/set ..."` supporting `allow`,
  `foreground`, `ignore`, and `deny` modes.
- **Android 13 & MIUI Support**: Built-in Chinese semantic dictionary for 50+ operations including
  `READ_CLIPBOARD`, `READ_MEDIA_IMAGES`, `POST_NOTIFICATION`, `RUN_ANY_IN_BACKGROUND`, and
  MIUI-specific ops (`MIUI_AUTO_START`, MIUI Virtual Permissions).
- **Behavior Monitor**: Timeline of AppOps accesses, background-runner ranking and a TCP probe,
  driven by a foreground service.
- **One-Click Privacy Hardening**: Batch-ignore clipboard reading, unrestricted background
  execution, wake locks, and device identifier access.

## Build Requirements

- JDK 17+
- Android SDK (API 34, Build-Tools 34.0.0)
- Gradle 8.7+

`local.properties` must point at the SDK:

```properties
sdk.dir=D\:\\AndroidDev\\sdk
```

Then run:

```bash
gradle assembleRelease   # signed with the debug keystore, sideload-ready
gradle assembleDebug     # debug build
```

Output: `app/build/outputs/apk/release/app-release.apk`.

## Install

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

Grant root to **Liquid AppOps** in KernelSU / Magisk on first launch, then tap the `无 SU` chip in
the top bar to re-check.
