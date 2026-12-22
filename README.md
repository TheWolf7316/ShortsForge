# ShortsForge (Android)

Android app built with **Kotlin**, **Jetpack Compose (Material 3)**, **Android Media3 Transformer**, **Google Play Services Auth**, and **YouTube Data API v3** that converts long-form videos (**15+ minutes**) into vertical 9:16 YouTube Shorts, generates high-retention titles and trending hashtags, and uploads them directly to your connected YouTube accounts/handles.

## Features

- **One-Tap YouTube Account Connection**: Tap **Connect YouTube Account** in the **Handles** tab to sign in with Google via `AuthorizationClient`, automatically fetch your real `@handle` (`channels.list?mine=true`), and authorize Shorts uploads. Repeat for additional Google accounts or Brand Channels.
- **15-Minute Minimum Validation**: Verifies the selected video is at least `15:00` long using `MediaMetadataRetriever`.
- **On-Device 9:16 Vertical Export**: Trims and center-crops each clip to `1080×1920` (9:16) MP4 directly on Android using **Media3 Transformer**.
- **High-Retention Titles & Trending Hashtags**: Uses **Gemini 2.5 Flash** (`RetentionAiService`) to generate curiosity-gap titles (<60 chars), descriptions, and niche trending hashtags (always including `#Shorts`). Includes an offline local fallback template planner.
- **Direct Publishing**: Uploads vertical Shorts directly via the **YouTube Data API v3 resumable upload** protocol.

## One-Time Google Cloud Setup (Required for Sign-In)

1. Create a project in [Google Cloud Console](https://console.cloud.google.com/).
2. Enable **YouTube Data API v3**.
3. Configure the **OAuth consent screen** (External → add your Gmail as a Test User, and add scopes `https://www.googleapis.com/auth/youtube.upload` and `https://www.googleapis.com/auth/youtube.readonly`).
4. Go to **Credentials → Create Credentials → OAuth client ID → Android**:
   - Package name: `com.shortsforge.app`
   - SHA-1 fingerprint: run `./gradlew signingReport` in Android Studio to copy your debug SHA-1.
5. Open the project in **Android Studio**, sync Gradle, and run on your device. Tap **Handles → Connect YouTube Account**.

## Enabling AI Titles & Hashtags (Gemini API)

1. Get an API key from [Google AI Studio](https://aistudio.google.com/).
2. Paste it in the **Settings** tab inside ShortsForge.

## Styles & ShortsForge Pro ($10/month Subscription)

- **20 Animated Text Styles** (10 Free + 10 Pro) with a live animated Compose preview (`Pop Bounce`, `Typewriter`, `Slide Up`, `Hormozi Slam`, `Viral Impact Shake`, `Cyber Glitch RGB`, `Tokyo Neon Pulse`, `3D Flip Reveal`, and more).
- **30 Shorts Visual Styles** (10 Free + 20 Pro) spanning Retention, Cinema, Layout, Color, Energy, and Brand presets.
- **Google Play Billing ($10/month)**: Configure subscription product ID `shortsforge_pro_monthly` priced at **$10.00/month** in **Google Play Console → Monetize → Subscriptions**. A **Test Unlock** button is included in the paywall dialog so you can preview all Pro styles locally before publishing.

## Build APK from Your Phone (GitHub Actions — No PC Needed)

This project includes `.github/workflows/build-apk.yml` so GitHub builds your APK in the cloud for free:

1. Create a free account/repo on [github.com](https://github.com) from your phone browser.
2. Upload the unzipped `ShortsForgeAndroid` files into the repository root (make sure `.github/workflows/build-apk.yml` is included).
3. Open the **Actions** tab → click **Build ShortsForge APK** → **Run workflow** (or it runs automatically on push).
4. Once green (~3–5 min), tap the workflow run and download **ShortsForge-debug-apk** (`app-debug.apk`) directly to your phone and install it.

## Auto-Synced Speech Captions

Toggle **Auto-Sync Fonts to Speech** in the **Styles** tab. `SpeechCaptionSyncService` aligns animated text styles word-by-word with Speaker 1 / Speaker 2 cadence (enhanced with your Gemini API key when set) and can export `.srt` captions for YouTube or video burn-in.
