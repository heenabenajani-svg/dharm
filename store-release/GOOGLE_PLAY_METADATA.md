# Google Play Store Release Metadata — Sangam

- **App Title (<= 30 chars):** `Sangam`
- **Package Name:** `com.aistudio.pulsedev.vnqrxt`
- **Short Description (<= 80 chars):**
  `Social feed, reels, stories, live chat, WebRTC calls & offline ML Kit scanner.`
- **Full Description:**
  Sangam brings social sharing, real-time messaging, and smart productivity together in one pure-AMOLED app across ChatLine, Snapgram, and Skygram — connected live with the Sangam Web App.

  Key Features:
  • Real Google Sign-In & live cloud sync across Android and Web
  • Posts, Reels, Stories, Status notes, likes, comments & notifications
  • User discovery, friend requests & private 1:1 / group conversations
  • Native WebRTC voice & video engine plus India +91 calling via system dialer
  • Offline CameraX Smart Lens Scanner with ML Kit (UPI QR, English/Hindi OCR, Face & Object tags)
  • Media3 ExoPlayer hardware-accelerated video & audio playback
  • India GST & UPI quote generator, App Lock PIN, full JSON backup/restore
  • English, Gujarati & Hindi localization

## Permissions & Play Policy Check
- Zero broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO` omitted — uses zero-permission Photo Picker & SAF).
- Zero `CALL_PHONE` permission (uses `ACTION_DIAL`).
- Runtime permissions requested only when tapping Camera Scanner or Microphone/Voice Note.
- Privacy Policy: Host `store-release/privacy-policy.html` on Netlify and submit that HTTPS URL in Play Console.
- Data Safety: Declare Account Info (Google Sign-In), User Content (messages/posts), and Crash/Diagnostics only as applicable.
