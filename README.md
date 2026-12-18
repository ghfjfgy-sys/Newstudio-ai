# MimicSpace

**Application ID:** `com.aistudio.mimicspace.kvnqzx`  
**Namespace:** `com.example`

## Building Locally or via GitHub Actions

1. Before building locally after cloning from GitHub, decode the debug keystore once:
   ```bash
   base64 -d debug.keystore.base64 > debug.keystore
   ```
2. Build and run unit tests:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```
3. Pushing to `main` / `master` automatically triggers `.github/workflows/android-build.yml` to run all Robolectric tests and build `mimicspace-debug-apk` as a downloadable artifact.
