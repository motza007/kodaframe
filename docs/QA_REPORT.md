# KodaFrame — Release Verification & QA Report (`docs/QA_REPORT.md`)

- **App ID:** `com.pmdeveloper.kodaframe` (v1.0.0, `targetSdk 36`)
- **Signing Keystore:** `kodaframe-release-upload.jks` (`alias: upload_key`, SHA-256 `5E:20:C2:AC:F6:2C:40:B6:A4:F9:61:BA:9F:47:68:9D:3D:5F:67:AB:5D:72:A7:58:92:9F:36:AD:29:17:41:3A`)

## Checks & Measured Results
1. **Pure-Java Unit Suite (`HostKodaLogicTest`):** `4 / 4 PASSED` (EXIF spec formatter, custom caption override vs camera model fallback, free vs Pro frame/film gate check, 20-element `ColorMatrix` arrays for all presets).
2. **Release Build & Verification (`gradle.bat assembleRelease bundleRelease`):**
   - `BUILD SUCCESSFUL` in 1m 48s (R8 minified + resource shrinking + Google Play Billing `8.0.0` `ProductType.INAPP` + AdMob Rewarded + UMP + `ic_app_logo_3d` + adaptive mipmaps).
   - `release_out/kodaframe-release.aab`: 4,086,528 bytes (`jarsigner -verify` exit 0).
   - `release_out/kodaframe-release.apk`: 2,295,672 bytes (`zipalign -c -P 16 4` exit 0, `apksigner verify` exit 0).
3. **Real-Device Install & Launch Check (`220333QAG`, `adb-fae1903e-lAK3vV._adb-tls-connect._tcp`):**
   - `adb install -r release_out/kodaframe-release.apk`: `Performing Streamed Install` -> `Success`.
   - `adb shell am start -n com.pmdeveloper.kodaframe/.MainActivity`: Started cleanly with zero app crashes in `logcat`.
4. **Visual Assets Inspection:** Inspected [icon_512.png](file:///C:/Users/pmand/Documents/Codex/kodaframe/playstore_assets/icon_512.png) and [screen_01_th.png](file:///C:/Users/pmand/Documents/Codex/kodaframe/playstore_assets/screen_01_th.png) — warm cream & amber frosted Polaroid lens icon (zero text/digits) and clean gallery preview without watermarks.
