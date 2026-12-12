# Liquid AppOps

A modern Android 13+ AppOps permission manager built with **Jetpack Compose** and **Liquid Glass** (real-time `RenderEffect` background blur + aurora gradients + refractive glass borders), powered by Root (`su` / KernelSU).

Developed by **S.Maki**.

## Features

- **Liquid Glass UI**: Dynamic aurora background (`LiquidAuroraBackground`) paired with real-time blurred translucent glass cards (`LiquidGlassCard` via Haze) and specular edge highlights.
- **Root AppOps Engine**: Direct execution via `su -c "cmd appops get/set ..."` supporting `allow`, `foreground`, `ignore`, and `deny` modes.
- **Android 13 & MIUI Support**: Built-in Chinese semantic dictionary for 50+ operations including `READ_CLIPBOARD`, `READ_MEDIA_IMAGES`, `POST_NOTIFICATION`, `RUN_ANY_IN_BACKGROUND`, and MIUI-specific ops (`MIUI_AUTO_START`, MIUI Virtual Permissions).
- **One-Click Privacy Hardening**: Batch-ignore clipboard reading, unrestricted background execution, wake locks, and device identifier access.

## Build Requirements

- JDK 17+
- Android SDK (API 34, Build-Tools 34.0.0)
- Gradle 8.7+

Create a `local.properties` file in the root directory pointing to your Android SDK:

```properties
sdk.dir=D\:\\AndroidDev\\sdk
```

Then run:

```bash
gradle assembleDebug
```
