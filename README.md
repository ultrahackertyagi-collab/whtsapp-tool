# Bulk WA Sender

**100% Free, Open-Source Android Bulk WhatsApp Sender** using Android Accessibility Service — **no API keys, no servers, no subscriptions**.

- **App Name:** `Bulk WA Sender`
- **Package ID:** `com.kptyagi.bulkwhatsapp`
- **Supports:** WhatsApp (`com.whatsapp`) & WhatsApp Business (`com.whatsapp.w4b`)

## Features
- **CSV Import & Manual Paste:** Import `.csv` files (auto-detects `phone` / `name` headers) or paste numbers one per line (`9876543210,Rahul`).
- **Auto Country Code Normalization:** Automatically prepends your default country code (default `91`) to 10-digit numbers.
- **Personalized Messages:** Use `{name}` placeholder in your message draft.
- **Accessibility Auto-Sender:** Automatically taps the **Send** button inside WhatsApp / WhatsApp Business only when a campaign is actively running.
- **Safe Random Delay:** Configurable min/max delay (default `8–15s`) between messages to reduce the risk of account restrictions.
- **Campaign Controls:** Start, Pause, Resume, Stop, and live progress tracking (`Pending` / `Sending` / `Sent` / `Failed`).
- **100% Local & Private:** Everything runs directly on your device.

## How to Build APK
1. Open this folder in **Android Studio**.
2. Wait for Gradle Sync to finish.
3. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Install the generated `.apk` on your Android phone (Android 7.0+).

## How to Use
1. Open **Bulk WA Sender** and tap **Enable** on the Accessibility Service card.
2. Turn on **Bulk WA Auto-Sender** in Android Accessibility Settings.
3. Select **WhatsApp** or **WhatsApp Business**.
4. Import your `.csv` file or paste contacts.
5. Draft your message (use `{name}` if needed) and tap **Start Campaign**.
6. Keep the screen unlocked while sending.

## Disclaimer
Use responsibly and only message contacts who have consented to receive messages from you. Excessive automated messaging can violate WhatsApp's Terms of Service and lead to temporary or permanent account bans.
