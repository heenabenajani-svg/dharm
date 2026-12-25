# Apple App Store Metadata & iOS Publication Guide — Sangam

- **App Name:** `Sangam`
- **Subtitle (<= 30 chars):** `Social, Chat, Reels & Scanner`
- **Primary Category:** Social Networking
- **Secondary Category:** Productivity
- **Privacy Policy URL:** Host `store-release/privacy-policy.html` via Netlify HTTPS.
- **Privacy Nutrition Labels:** Contact Info (Email, private), User Content (Posts/Messages/Comments), Identifiers (User ID).

## Building for iOS (Requires macOS + Xcode)
An `.ipa` binary cannot be compiled on Linux without macOS and Xcode. The included **`netlify-web/`** Progressive Web App works immediately on iPhone/iPad Safari ("Add to Home Screen") connected to the exact same Firebase backend. To publish to the Apple App Store:
1. Wrap `netlify-web/` with **Capacitor** (`@capacitor/ios`) or build a **Kotlin Multiplatform / SwiftUI** shell targeting the same Firebase project `gen-lang-client-0267724034`.
2. Add `NSCameraUsageDescription` and `NSMicrophoneUsageDescription` in `Info.plist`.
3. Configure Apple Developer signing & Archive in Xcode on a Mac (or CI service such as Codemagic / GitHub Actions macOS runner).
