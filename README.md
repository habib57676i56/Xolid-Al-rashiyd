# خُطَب | Khutab — Islamic Scholars, Lectures & Khateeb Studio

**خُطَب | Khutab** is a Kotlin + Jetpack Compose + Material 3 Android platform for Friday khutbahs, Islamic lectures, scholars, preachers, educational videos, intelligent AI sermon tools, and a professional workspace for Imams and Khateebs.

---

## Core Architecture & Features

### 1. Primary Featured Scholar & Scholars Directory
- **Primary Priority**: **Sheikh Khalid Al-Rashed (`الشيخ خالد بن محمد الراشد`)** is featured prominently at the top of the Home Screen (`khalid_al_rashed`) and in the Scholars Directory.
- **Zero-Fabrication Policy**: No fabricated biographies, Hadith citations, or lecture URLs are bundled. Admins manage all scholars, photos, biographies, categories, playlists, official links, verified social profiles, YouTube videos, audio URLs, and external lecture links dynamically via Firestore without shipping a new APK.

### 2. Home Screen (10 Modules)
1. Featured **Sheikh Khalid Al-Rashed** Hero Showcase
2. Featured Scholars & Preachers Carousel
3. Latest Khutbahs
4. Latest Islamic Videos
5. Popular Audio Lectures
6. Islamic Topics & Categories
7. AI Sermon Assistant Shortcut
8. Post-Prayer Sermon Generator Shortcut
9. Continue Listening (cross-device Firestore playback progress resume)
10. Personal Favorites

### 3. Media Player & Offline Library
- **Media3 ExoPlayer** + foreground `MediaSessionService` (`KhutabPlaybackService`) for audio/video streaming, background audio playback, speed controls (`0.75x`–`2.0x`), and video resolution constraints (`Auto`, `1080p`, `720p`, `480p`, `360p`).
- **YouTube Integration** via privacy-enhanced embedded playback (`youtube-nocookie.com`) and "Open in YouTube App" fallback.
- **Offline Downloads** cached locally in Room (`KhutabDatabase`) and app-private storage (`filesDir/offline_media`).

### 4. Intelligent Islamic AI (Firebase AI Logic)
- Powered by **Firebase AI Logic** (`Firebase.ai`) and protected by **Firebase App Check** (no hardcoded API keys in APK).
- Supports 10 workflows: lecture summarization, Arabic transcription, lesson extraction, structured two-part Friday Khutbah drafts, post-prayer reminders, Quran/Hadith reference extraction, topic suggestions, educational Q&A, Telegram post formatting, and 90-second reminders.
- Supports English, Modern Standard Arabic (Fusha), Bilingual Arabic/English, Gulf, Egyptian, Levantine, and Maghrebi dialects.
- Enforces an explicit non-fatwa & human-verification banner and clearly labels AI drafts separately from original scholar content.

### 5. Khateeb Professional Workspace
- Two-part Friday khutbah & post-prayer editor with verification status tracking.
- Large Arabic teleprompter (`Amiri` serif font) with adjustable font size, auto-scroll speed, and countdown/elapsed sermon timer.
- Microphone recording (`RECORD_AUDIO` runtime permission) with Gemini Arabic audio transcription.
- Personal cloud-synced sermon archive, weekly preaching planner, and **PDF + DOCX export** via Android `FileProvider`.

### 6. Admin Dashboard & Security
- **Primary Administrator**: `habiybullohy@gmail.com` (authenticated via Google Sign-In + Jetpack `CredentialManager` with `email_verified == true` enforcement in `firestore.rules` — no hardcoded passwords or secrets in the APK).
- Admins can add/edit/hide/delete scholars, lectures, categories, playlists, announcements, verified religious sources, review content/accuracy reports, assign roles (`USER`, `KHATEEB`, `ADMIN`), and configure AI safety settings.

---

## Firebase & Security Rules Setup

1. Ensure `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` match your Firebase project (`firestore_database_id`, `recaptcha_site_key`, `default_web_client_id`).
2. Deploy Firestore security rules:
   ```bash
   firebase deploy --only firestore:rules
   ```
3. Run the local security rules verification suite:
   ```bash
   npx firebase emulators:exec --only firestore "node --test firestore.test.js"
   ```
4. Sign in with `habiybullohy@gmail.com` using Google Sign-In on the Auth screen to automatically unlock the **Admin** tab and seed the initial **Sheikh Khalid Al-Rashed** profile and core Islamic categories.

---

## GitHub Actions Automated APK Build

The workflow file `.github/workflows/build-apk.yml` automatically builds APKs on every push to `main`, version tag push (`v*`), or manual `workflow_dispatch`.

- **Debug APK**: Always built (`./gradlew assembleDebug`) using an auto-generated ephemeral CI `debug.keystore` if absent, and uploaded as the `khutab-debug-apk` artifact.
- **Release APK (Signing Secrets)**: Add the following two repository secrets under **Settings → Secrets and variables → Actions** to build a signed release APK:
  - `STORE_PASSWORD`: Keystore password (6+ characters)
  - `KEY_PASSWORD`: Key password (6+ characters, alias `upload`)
  - `KEYSTORE_BASE64` *(Optional)*: Base64-encoded `.jks` upload keystore (`base64 -w 0 my-upload-key.jks`). If omitted, CI generates a valid `.jks` keystore using `STORE_PASSWORD` and `KEY_PASSWORD`.
- **GitHub Releases**: Triggered automatically when pushing a tag (e.g., `git tag v1.0.0 && git push origin v1.0.0`) or manually running the workflow with `create_release = true`.
