# Batch Renamer by Qercity

A free, fully offline Android app built with Kotlin and Jetpack Compose for renaming multiple files safely at once using Android's Storage Access Framework.

## Features

- **Offline & Private**: No `INTERNET` permission, no ads, no accounts, no tracking, and no all-files storage access.
- **Storage Access Framework Picker**: Pick a folder (with optional **Include subfolders** toggle) or select multiple individual files.
- **Combine & Reorder Rules**:
  - **New Name** (replace the full base name while keeping extensions, with optional built-in numbering)
  - **Prefix** & **Suffix**
  - **Find & Replace** (literal or regex, optional case sensitivity)
  - **Auto Numbering** (start, step, padding digits, separator, position)
  - **Case Change** (`UPPER`, `lower`, `Title Case`)
  - **Remove Characters** (custom set, digits, spaces, symbols, or brackets)
  - **Trim Spaces** (edges, collapse repeated spaces, optional separator replacement)
  - **Insert Date** (file modified date or today, customizable format)
  - **Change Extension** (set new extension or lowercase existing extension)
- **Live Preview & Validation**: Preview `old name -> new name` before making changes, blocking empty names, invalid characters, invalid regex, duplicates, and collisions with unselected files.
- **Safe Two-Phase Swaps**: Handles name swaps and chained shifts using temporary names without overwriting or deleting files.
- **History & Undo**: Stores local batch history and lets you undo any recent batch whose files remain accessible.
- **Saved Presets**: Save and reuse custom rule stacks locally on the device.
- **Light & Dark Themes**: Light mode default with remembered dark mode toggle and bundled Nunito and Inter fonts.

## App Details

- **Package Name**: `com.alqercity.batchrenamer`
- **Version**: `1` (`versionCode = 1`)
- **Min SDK**: `24` (Android 7.0)

## Building in Android Studio

1. Extract this repository and open the root folder in **Android Studio**.
2. Wait for Gradle sync to finish.
3. Run the app on a device/emulator, or run tests with:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
4. To create a signed release APK, open **Build > Generate Signed App Bundle / APK...** and choose your own upload keystore.
