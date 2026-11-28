Gyropad Android app
1. Install Android Studio, then File > Open and choose this folder.
2. Let Gradle sync (accept any "update Gradle / plugin" prompts).
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
   The file is app/build/outputs/apk/debug/app-debug.apk. Copy it to your phone and install it
   (allow "install unknown apps" for your file manager). Or plug in the phone and press Run.
4. On the laptop run gyropad_app.py. On the phone open Gyropad, type the laptop's address, tap Connect.
Back button returns to the address screen.

No Android Studio? Build in the cloud with GitHub (free, browser only):
1. Make a free GitHub account and create a new repository.
2. Upload everything inside this folder (including the .github folder) to the repository root.
3. Open the Actions tab > "Build APK" > Run workflow. Wait a few minutes.
4. Open the finished run, download "gyropad-apk" at the bottom, unzip it, and install app-debug.apk on your phone.
