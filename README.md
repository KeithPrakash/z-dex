# AirDesk 0.2 (untested)
1. Upload everything (including .github) to a private GitHub repository.
2. Actions > Build APK > Run workflow, download the APK and install it.
3. Tap Connect wireless display, pick your TV or monitor, return, allow the taskbar, then tap Open desktop.
Floating windows (optional, may not work on HyperOS), from a computer:
  adb shell settings put global enable_freeform_support 1
  then restart the phone.
