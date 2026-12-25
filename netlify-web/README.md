# Dharm — Synchronized Netlify Web App & Android Guide

This web app mirrors the exact **Android `PulseDevTheme` / `StudioChrome`** design system (`7 themes`, `6 wallpaper textures`, `Space Grotesk` / `Plus Jakarta Sans` / `JetBrains Mono` local fonts, **6-tab navigation**: `Chats`, `Reels`, `Studio`, `Updates`, `CRM`, `Hub`, and spinning Dharm AI orb) and connects to the **exact same Firebase project and Firestore database** as `dharm.apk` in the project root.

## Deploy to Netlify (2 minutes)
1. Go to **https://app.netlify.com/drop**
2. Drag and drop this entire **`netlify-web/`** folder.
3. Copy your deployed domain (e.g. `your-site.netlify.app`).
4. In Firebase Console → **Authentication → Settings → Authorized domains**, add `your-site.netlify.app` so Google Sign-In works live.
- All SPA routes (`/`, `/chats`, `/reels`, `/studio`, `/updates`, `/crm`, `/hub`) are protected via `netlify.toml`, `_redirects`, and `404.html`.

## Build the Android APK Locally (if needed)
From the project root:
```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```
The signed debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk` and copied right to the root as `dharm.apk`.

## Included Modules (Zero YouTube)
- **Chats**: Folder tabs (`All`, `Deals`, `Team`, `Unread`), search, stories strip, live audio/video call overlay, group creator with member picker, and India `+91` dialer.
- **Reels**: Posts, Reels, Stories & Status with filters, likes, comments, share, and local photo preview.
- **Studio**: Dharm AI prompt/template generator (live Gemini runs on Android via Firebase AI Logic + App Check), HTML5 Canvas Photo Filter & Rotate Editor, India GST (`0–28%`, CGST/SGST) & `upi://pay` quote generator, and Smart Lens QR/`+91` extractor.
- **Updates**: Status, Call History (`All`/`Missed`/`Audio`/`Video`) + CSV export + Redial, Channels & Starred items.
- **CRM**: Unified customer directory, Add Customer modal, outreach templates, Discover & friend requests.
- **Hub**: Executive KPIs, Sprint Tasks Board, Business Deals Board, 7 Android themes, 6 textures, Party Burst animation, EN/GU/HI languages, SHA-256 App Lock PIN, full JSON backup export/restore & Privacy Policy.
