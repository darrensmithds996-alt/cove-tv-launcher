# Cove TV

Cove TV is a small, offline Android TV home-screen replacement for the TCL
50P7L. It shows a Favorites row and an All Apps grid, opens apps with the
remote, and lets you manage favorites and app order from each app's options
menu. Favorites and ordering are saved locally on the TV.

The launcher does not need network access and does not disable, remove, or
modify any factory apps or background services. Keep the existing Google TV
launcher installed so it remains available as a fallback.

## Build and install

With JDK 17 and Android SDK Platform 35 / Build Tools 35.0.0 installed, build
the debug APK from this directory:

```powershell
.\gradlew.bat assembleDebug
```

Install it over ADB:

```powershell
adb connect 192.168.1.172:5555
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```

Press Home on the TV and select **Cove TV** to try it. To restore the original
home screen over ADB, run:

```powershell
adb shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity
```

## Preview on a laptop

Use the Android TV emulator included with Android Studio:

1. In Android Studio, open **Tools > Device Manager** and create a virtual
   device from the **TV** category. Download its suggested Android TV system
   image if prompted, then start the virtual device.
2. Open this project in Android Studio, select the running emulator as the
   target device, then click **Run** to build and launch the app. Alternatively,
   from this project directory with JDK 17 configured, install it with:

   ```powershell
   .\gradlew.bat installDebug
   ```

3. Open **Cove TV** from the emulator's app list. Use the keyboard arrow keys
   to navigate and Enter to select. Hold Enter on an app to open its options.

## Remote controls

- Select **Profiles** in the top-left corner to open Google TV's account
  chooser.
- D-pad: move between app cards.
- OK: open the focused app.
- Hold OK: open the app options, including favorites, ordering, and app info.
- In the options menu, move apps earlier/later or to either end of the All Apps
  grid. Favorite apps also have separate ordering controls for the Favorites
  row.

The launcher only queries apps exposed as Android TV or standard launcher
activities. It does not collect usage data or contact a server.
