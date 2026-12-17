# Christmas Morning — Sony 55" 4K Android TV App (with OTA Auto-Updates)

## What's Inside
- **Instant Offline Launch (< 1s):** All 9 Luke 2:4–14 1995 SNES pixel scenes, walking sprites, live Central Florida weather, and 3-carol lo-fi music are bundled inside `app/src/main/assets/index.html`.
- **Over-the-Air (OTA) Auto-Updates:** Whenever you want to update any day (e.g., Day 19), you **never** need to rebuild or reinstall the APK. Just replace `docs/index.html`, bump `"version"` in `docs/version.json`, and push to GitHub — your Sony TV silently downloads the update and refreshes automatically.
- **Sony Remote Controls:**
  - `Left / Right`: Preview any day (Dec 16–25)
  - `OK / Enter`: Open/Close Morning Thought
  - `Up`: Next Christmas Carol (Joy to the World / Hark! The Herald / Silent Night)
  - `Down`: Toggle Lo-Fi Beat On/Off
  - `Back`: Close modal or snap back to Today

## Step 1: Set Up OTA Updates (Optional, 2 Minutes)
1. Create a public GitHub repo named `christmas-morning-tv` and push this folder to it.
2. In GitHub: **Settings → Pages → Source: Deploy from a branch → `main` / `/docs`**.
3. In `app/src/main/java/com/javier/christmastv/MainActivity.kt`, replace `YOUR_GITHUB_USERNAME` with your GitHub username.

## Step 2: Build the APK (2 Ways)
- **Option A — Zero-Install Cloud Build (Fastest):** Push this folder to GitHub, open the **Actions** tab, and download `ChristmasMorningTV-APK` (`app-debug.apk`).
- **Option B — Local Android Studio / Gradle (Windows):** Open this folder in Android Studio and click **Build → Build APK(s)** (or run `gradle assembleDebug`).

## Step 3: Install on Your Sony TV (Once)
1. On your Sony TV: **Settings → System → About → click Android TV OS Build 7 times** to unlock Developer Options, then enable **USB Debugging / Network Debugging**.
2. From Windows PowerShell:
   ```powershell
   adb connect <SONY_TV_IP>:5555
   adb install -r app-debug.apk
   ```
   *(Or copy `app-debug.apk` to a USB drive / use "Send Files to TV".)*

## Step 4: Push Future Updates Anytime (No Reinstall!)
1. Drop your updated `index.html` into `docs/index.html`.
2. Increment `"version": 2` (then `3`, etc.) in `docs/version.json`.
3. Push to GitHub — your Sony TV checks on startup and every 60 minutes, downloads the new build, and reloads automatically.

## Step 5: 6:50 AM Mon–Fri Auto-Wake
- **Google Home Routine:** Create a Household Routine at **6:50 AM Mon–Fri** → Turn on Sony TV → Custom Command: `"Open Christmas Morning on Sony TV"`.
- **Or Windows Task Scheduler:** Edit your TV's IP in `wake_sony_tv_650am.bat` and schedule it for **6:50 AM Mon–Fri**.
