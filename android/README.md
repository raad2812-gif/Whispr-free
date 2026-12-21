# Whispr Bubble (Android)

A floating mic bubble that works over any app. Tap it, talk, tap again, and the cleaned text is typed where your cursor is. 100% free: uses your phone's built-in speech recognizer. Optional AI polish uses your own free Groq key.

## Install (about 3 minutes)

1. On your phone, open: https://github.com/raad2812-gif/Whispr-free/releases/latest/download/WhisprBubble.apk
2. Open the downloaded file. If Android asks, allow your browser to **Install unknown apps**, go back, and tap Install.
   (Play Protect may warn that the app is unknown. Tap "More details" then "Install anyway". It is unknown because it is your own app, not from the Play Store.)
3. Open **Whispr Bubble** and do the 3 steps on screen:
   - **Microphone**: tap Allow.
   - **Display over other apps**: turn it on for Whispr Bubble, then press back.
   - **Typing helper (accessibility)**: Accessibility > Installed apps (or Downloaded apps) > Whispr Bubble typing > On.
     If it says **Restricted setting**: in the app tap "Open app info", tap the 3 dots (top right), "Allow restricted settings", then try again.
4. Tap **Start bubble**.

## Use

- Tap a text box in any app, tap the bubble (it turns red), talk, tap again (spinner, then text appears).
- Drag the bubble to move it. Long-press it to turn it off.
- It keeps listening until you tap the bubble again, even with the screen off. With the screen off, use the **Stop** button in the notification (lock screen or pull-down), and the text is typed into the box you had open (or copied, if Android blocks typing while locked).
- Say "comma", "period", "question mark", "new line", "new paragraph", or "scratch that".

## Why the accessibility permission?

Android has no other way for an app to type into another app's text box. The typing helper only looks at the box that has your cursor, only right after you tap the bubble, and saves nothing. If you leave it off, the text is copied instead and you paste it yourself.

## Updating

Download and install the newest APK the same way. It installs over the old one and keeps your settings.

## Building

GitHub Actions builds the APK on every push that touches `android/` (see `.github/workflows/android.yml`). No Android Studio needed.
