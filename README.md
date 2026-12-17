# NINJA X MD

**NINJA X MD** is a standalone, cyber-themed Android application built with **Kotlin + Jetpack Compose + Material 3**, powered by **Google Gemini AI (via Firebase AI Logic)**, with independent salted PBKDF2 username/password authentication, a converted bot Command Center, real Music & Video inspection tools, native Image/Sticker/QR/PDF utilities, a Download Manager, an Admin Console, a GitHub Releases update checker, a working GitHub Actions APK build workflow, and a companion Node.js/Express/MongoDB backend (`backend/`).

> **Important Architectural Notes**
> - **Android Client**: Built natively in **Kotlin & Jetpack Compose** (`app/`) so it compiles cleanly with Gradle and runs natively on Android devices and emulators without WhatsApp or Google Login dependencies.
> - **Gemini AI Engine**: The Android app routes all 21 Gemini AI features (including Sinhala Unicode, Code Gen/Debug, Translation, and Vision/OCR) directly through **Firebase AI Logic (`Firebase.ai`) + Firebase App Check**, requiring zero client-side API keys.
> - **No WhatsApp Bridge**: All Baileys/WhatsApp QR pairing, session, group, newsletter, and channel dependencies have been completely removed.
> - **Email Password Recovery**: An external SMTP/email delivery service is not bundled; the Forgot Password screen transparently reports configuration status rather than simulating fake OTPs.
> - **Media & Platform Compliance**: Music search and 30s audio previews use the real iTunes Search API. YouTube/social URL tools inspect real OpenGraph & oEmbed metadata while respecting copyright/DRM restrictions (no unauthorized stream ripping).

---

## 1. Android Project Installation & Local Build

1. Ensure **JDK 21** and **Android SDK 36** are installed (or use the GitHub Actions workflow without any local setup).
2. If `debug.keystore` is not present in a fresh clone, restore it first (or it will be matched to the Firebase debug SHA-1):
   ```bash
   tr -d '\r\n' < debug.keystore.base64 | base64 --decode > debug.keystore
   ```
3. Open the project in Android Studio or run from CLI:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ./gradlew :app:assembleDebug
   ```
4. Output APK location:
   `app/build/outputs/apk/debug/app-debug.apk`

---

## 2. Gemini AI Configuration (Firebase AI Logic)

- The Android app uses `Firebase.ai` with `gemini-4-hydrogen` (default, `ThinkingLevel.LOW`) and automatic failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`), plus `gemini-3.8-flash`.
- Firebase App Check is wired in `MainActivity.onCreate()` via `configureAppCheck(this, intent)` before Compose UI or ViewModels.
- If using the optional Node.js companion backend (`backend/`), set `GEMINI_API_KEY` and `GEMINI_MODEL=gemini-4-hydrogen` in `backend/.env` (never commit `.env` to GitHub).

---

## 3. Optional Companion Backend & MongoDB Atlas Setup

1. Create a free cluster in **MongoDB Atlas**, create a database user, and copy your `MONGODB_URI`.
2. Configure environment variables:
   ```bash
   cd backend
   cp .env.example .env
   # Fill in MONGODB_URI, JWT_SECRET, GEMINI_API_KEY, GEMINI_MODEL, APP_ORIGIN
   npm install
   npm start
   ```
3. Deploy `backend/` to Render, Railway, Cloud Run, or Fly.io over HTTPS, then enter the HTTPS URL in the Android app under **Settings -> Optional Node.js Backend HTTPS URL** and tap **Test Backend /api/health**.

---

## 4. GitHub Repository, Actions APK Build & Release Updates

1. Push this repository to GitHub (`main` branch).
2. `.github/workflows/android.yml` runs automatically on push or via **Actions -> NINJA X MD Android CI & APK Build -> Run workflow**, running unit tests and uploading `ninja-x-md-debug-apk`.
3. For signed **Release APKs**, add repository secrets in **GitHub -> Settings -> Secrets and variables -> Actions**:
   - `KEYSTORE_BASE64`: base64-encoded `.jks` keystore
   - `STORE_PASSWORD`: keystore password
   - `KEY_PASSWORD`: key alias (`upload`) password
4. Publish a **GitHub Release** (e.g., `v1.1.0`) with the `.apk` attached as a release asset.
5. In the app's **Settings** or **Update Checker**, set your `owner/repo` slug — NINJA X MD will fetch the latest release metadata, compare SemVer versions, display release notes, and download the APK into the Download Manager.
