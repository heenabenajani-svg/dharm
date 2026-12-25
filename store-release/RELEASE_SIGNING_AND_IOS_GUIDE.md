# Android Release Signing & Optional Backend Extras

## 1. Upload Key & Play App Signing
AI Studio debug builds (`dharm.apk`) are signed with `debug.keystore` for direct sideloading and testing. For Google Play Store publication:
1. Generate an upload keystore locally on your computer:
   `keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload`
2. Set `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` as environment variables (never commit passwords or `.jks` files to Git).
3. Run `./gradlew :app:bundleRelease` to produce a signed `.aab` for Google Play Console.
4. Register the new release SHA-1 & SHA-256 fingerprints in Firebase Console → Project Settings so Google Sign-In works on Play Store builds.

## 2. Optional Cloud Extras (Manual Firebase Console)
The provisioned backend already includes **Firestore Enterprise**, **Google Sign-In Auth**, **App Check**, and **Firebase AI Logic (Gemini)**. If you later want cloud-hosted binary file uploads or push notifications:
- Enable **Firebase Storage** in Firebase Console for direct photo/video binary uploads (currently posts accept HTTPS media URLs and local attachments).
- Enable **Firebase Cloud Messaging (FCM)** for background push notifications.
- Note: Add your deployed Netlify domain under **Firebase Console → Authentication → Settings → Authorized domains**.
