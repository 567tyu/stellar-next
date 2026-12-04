# stellar

An ADB-only fork of [Shizuku](https://github.com/RikkaApps/Shizuku) (through
[rushiranpise/Shizuku-Next](https://github.com/rushiranpise/Shizuku-Next), Apache-2.0), with a
Material 3 interface built to match the look of the Zayu mask manager (SukiSU Ultra):

- Product name `stellar`, package name kept as `moe.shizuku.privileged.api` for API compatibility.
- ADB/Shizuku as the only backend in the UI; a root/`su` server can still be used as a fallback.
- Home: full-width accent status card with transport tag, version line and decorative rings, two
  equal stat tiles under it, spec-sheet style device facts.
- Lists use the segmented column (accent group title, separate rounded segments, 2dp gaps).
- Bottom bar: a floating pill whose current tab grows its label.
- ADB permission dialog: headline, what is being asked, the requesting app, remember/single-shot
  choice, deny/allow.
- Palette generated from the `#FF9CA8` seed; shapes 8/12/18/24/32dp.

## Build

```bash
./gradlew :manager:assembleDebug
```

Requires JDK 21 and an Android SDK with platform 36. The APK lands in
`manager/build/outputs/apk/debug/`.

## Licence

Apache-2.0, inherited from Shizuku and Shizuku-Next. See `LICENSE`.
