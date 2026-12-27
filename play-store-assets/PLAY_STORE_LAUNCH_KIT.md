# EtherLink — Google Play Store Launch & Closed Testing Kit

> **Account Type:** Personal Google Play Console Account (post-Nov 2023)
> **Package Name (`applicationId`):** `com.mohan.etherlink` (`versionCode = 1`, `versionName = "1.0"`, Key Alias: `upload`)
> **Mandatory Gate:** 12+ opted-in testers continuously active for **14 consecutive days** on **Closed Testing** before Production access unlocks.

---

## 1. Ready-to-Paste Play Store Listing Copy

- **App Name (max 30 chars):**
  `EtherLink: USB Ethernet Tool` *(28 chars)*
  *(Alternative: `EtherLink`)*

- **Short Description (max 80 chars):**
  `Monitor USB Ethernet links, run diagnostics, test speed & share hotspot.` *(72 chars)*

- **Full Description (Play Console — paste directly):**
```text
EtherLink is a native Android utility built for users who connect to the internet over a USB-C / OTG Ethernet (RJ45) adapter.

KEY FEATURES
• Live USB Ethernet Link Monitor: View real-time interface name, link validation state, IPv4/IPv6 addresses, gateway, and DNS details at a glance.
• Network Diagnostics: Run step-by-step checks for adapter detection, IP/gateway config, DNS resolution, gateway TCP reachability, HTTP/HTTPS connectivity, and TCP latency & jitter.
• Speed Testing: Measure download/upload throughput, latency, jitter, and packet loss bound directly to your Ethernet interface (using Cloudflare speed test or your own custom HTTPS endpoint).
• Guided Hotspot Sharing: Quick step-by-step launcher to Android's native Wi-Fi Hotspot / tethering settings (transparently respecting non-root Android permissions).
• Connection & Test History: Review past Ethernet connect/disconnect events, speed tests, and diagnostic runs — stored 100% locally on your device.
• Optional Live Monitoring Notification: Enable a persistent status notification with disconnect alerts and an instant Stop action.

PRIVACY & HONEST DESIGN
• Zero accounts, zero ads, zero analytics, and zero developer servers.
• All logs and preferences stay locally on your phone (Room + DataStore).
• Network binding applies only to EtherLink operations and does not override Android's system-wide default route.
```

- **Category:** `Tools`
- **Tags / Keywords:** Network tools, Ethernet, Speed test, Diagnostics, USB OTG

---

## 2. Store Graphics Checklist
Already generated inside `play-store-assets/`:
- [x] **App Icon (512 × 512 PNG):** `play_store_icon_512.png`
- [x] **Feature Graphic (1024 × 500 PNG):** `play_store_feature_1024x500.png`
- [ ] **Phone Screenshots (minimum 2, recommended 4–6, 9:16 PNG/JPG):** Capture on your Android phone after installing the build:
  1. Home Dashboard (showing Ethernet status card + quick actions)
  2. Live Monitor screen
  3. Diagnostics report screen
  4. Speed Test results screen
  5. Sharing Guide / Settings screen

---

## 3. Privacy Policy (Required URL)
A ready-to-host file is in `play-store-assets/privacy_policy.html`.
- Replace `[YOUR_SUPPORT_EMAIL@example.com]` with your real email address.
- **Fastest Free Hosting:** Commit `privacy_policy.html` to your GitHub repo (`docs/privacy-policy.html` or enable **GitHub Pages** on `mohanmurmurguy-tech/Ether-link`) → paste the `https://mohanmurmurguy-tech.github.io/...` URL in Play Console → **App content → Privacy policy**.

---

## 4. Play Console App Content — Exact Answers

### Data Safety Form
- Does your app collect or share any of the required user data types? → **No**
  *(All history is stored locally on device; Cloudflare speed test receives only the standard transient HTTP request IP required to serve the bandwidth test, with no developer collection or sharing.)*

### Ads
- Does your app contain ads? → **No**

### App Access
- All functionality available without special access? → **Yes** *(no login required).*

### Content Rating (IARC)
- Category: **Utility, Productivity, Communication, or Other**
- Answer **No** to violence, gambling, user-generated content, location sharing, and in-app purchases → **Everyone (PEGI 3 / Rated for 3+)**.

### Target Audience
- Target age group: **13+** or **18+** *(avoid under-13 to skip Families Policy review overhead).*

### Foreground Service Declaration (`FOREGROUND_SERVICE_DATA_SYNC`) — IMPORTANT!
Play Console asks why `NetworkMonitoringService` uses `dataSync`. Paste this clear explanation:
> *"EtherLink optionally runs a user-initiated foreground service when the user explicitly turns on 'Continuous Live Monitoring' to continuously monitor their physical USB Ethernet adapter link state and send an immediate disconnect alert. A persistent low-priority notification displays the live Ethernet status and includes a prominent 'Stop' action button so the user can terminate monitoring anytime."*
*(Play Console may ask for a short 15–30s screen recording showing: tap Live Monitor → persistent notification appears → tap Stop → notification stops.)*

### Keystore Backup Rule (CRITICAL!)
- **NEVER commit `my-upload-key.jks` or passwords to GitHub!**
- Keep a backup of `my-upload-key.jks` + password + alias (`upload`) in your **private** Google Drive / password manager.
- Enable **Google Play App Signing** when creating the release — Google protects your final distribution key even if an upload key is lost.

---

## 5. 12 Testers × 14 Days Closed Testing Plan

1. **Create Closed Testing Track** → upload signed `app-release.aab` → roll out to Closed Testing (Alpha).
2. **Add 15–18 testers** (buffer above 12 in case someone opts out!) — your MSc CS batchmates/friends/family Gmail IDs.
3. **Copy-paste invite message for WhatsApp/Telegram:**
   > *"Hey! I built an Android app called **EtherLink** (USB Ethernet monitor, diagnostics & speed test) and I need 12+ testers for Google Play's 14-day closed test. Can you tap this link, join as a tester, install the app, and keep it installed for 14 days (open it 2–3 times)? Huge help! Link: [YOUR_OPT_IN_URL]"*
4. **During Days 1–14:**
   - Have testers open the app at least 2–3 times and leave brief feedback (e.g., UI, speed test, diagnostics).
   - Push **at least 1 small update** (`versionCode = 2`) if you fix any tester feedback — Play reviewers love seeing active iteration!
5. **After Day 14:** Apply for **Production Access** in Play Console Dashboard (usually approved in 2–7 days!).
