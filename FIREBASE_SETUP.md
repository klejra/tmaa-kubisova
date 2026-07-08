# Divido — Firebase / Firestore setup guide

Your app now has three new features for the project requirements:

1. **Currency exchange API (Retrofit)** — converts a group's total between EUR and CZK using live European Central Bank rates. Works immediately, no setup needed.
2. **Notifications** — fires a status-bar notification when you add an expense. Works immediately (you'll be asked for notification permission the first time you open a group).
3. **Cloud backup/sync (Firestore)** — backs a group up to the cloud and restores it on another device with a share code. **This one needs the one-time Firebase setup below**, because Firestore requires a `google-services.json` file that only you can generate from your own Google account.

> ⚠️ **Important:** Until you complete the steps below and add `google-services.json`, the project **will not build** — the `google-services` Gradle plugin fails when that file is missing. The whole setup takes about 10 minutes.

---

## Step 1 — Create a Firebase project

1. Go to https://console.firebase.google.com/ and sign in with any Google account.
2. Click **Add project** (or **Create a project**).
3. Give it a name, e.g. `Divido`. Click **Continue**.
4. On the Google Analytics step, you can **turn it off** (not needed). Click **Create project** and wait for it to finish.

## Step 2 — Register your Android app in the project

1. On the project home page, click the **Android** icon (to add an Android app).
2. For **Android package name**, enter exactly:

   ```
   com.example.divido
   ```

   This must match the `applicationId` in `app/build.gradle.kts` — it already does.
3. App nickname and the SHA-1 field are optional — leave them blank.
4. Click **Register app**.

## Step 3 — Download `google-services.json`

1. Firebase will offer a **Download google-services.json** button. Download it.
2. Put the file here in your project (the app module folder):

   ```
   Divido/app/google-services.json
   ```

   It goes directly inside the `app` folder, next to `build.gradle.kts`. **Do not** rename it.
3. Back in the Firebase wizard, click **Next** through the remaining steps (the Gradle changes it mentions are already done in this project) and then **Continue to console**.

## Step 4 — Turn on Cloud Firestore

1. In the left panel under **Product categories**, click **Databases and storage**. (In older versions of the console this was under a "Build" menu — Google renamed it.)
2. Find **Firestore** (Cloud Firestore) on that page and click **Create database**.
3. If asked to choose an edition, pick **Standard edition** (it's the free-tier option and works on the Spark/no-cost plan).
4. Choose a location (any is fine; `eur3 (europe-west)` is closest to you). Note: the location is permanent, but that doesn't matter for a school project.
5. For security rules, choose **Start in test mode**. This lets the app read/write while you develop.

   > Test mode allows open access for 30 days, which is perfect for a school demo. If you keep working past that, you can extend it in the **Rules** tab by setting the date further into the future.
6. Click **Create**.

## Step 5 — Build and run

1. Back in Android Studio, click **Sync Project with Gradle Files** (the elephant icon, or the banner).
2. Build and run as usual.
3. To test the cloud feature: open a group → top-right **⋮ menu → Back up to cloud**. You'll get a 6-character code (e.g. `K7QP9X`). On the group list screen, tap the **cloud-download icon**, enter that code, and the group is restored.

---

## How each feature maps to the project requirements

| Requirement | Where it lives | What it does |
|---|---|---|
| MVVM + feature-first | `feature/*/{data,ui}`, `core/` | Already structured this way |
| Room local database | `core/database`, `feature/*/data/local` | Groups, members, expenses |
| Cloud Firestore | `core/cloud/CloudSyncRepository.kt` | Group backup + restore by code |
| API communication | `core/network/` (Retrofit) | Live EUR↔CZK exchange rate |
| Jetpack Compose | all `ui/` screens | Entire UI |
| Notifications | `core/notifications/ExpenseNotifier.kt` | Notify when an expense is added |
| Best practices | throughout | Repository pattern, StateFlow, coroutines on Dispatchers.IO |

## Troubleshooting

- **Build error: "File google-services.json is missing"** — you haven't done Steps 1–3 yet, or the file is in the wrong folder. It must be at `app/google-services.json`.
- **Cloud backup says "PERMISSION_DENIED"** — Firestore isn't in test mode, or the 30-day test window expired. Go to Firestore → Rules and extend the date.
- **Conversion says it can't reach the service** — check the emulator/phone has internet. The exchange-rate API needs no key but does need a connection.
- **No notification appears** — make sure you allowed the notification permission prompt. On Android 13+, if you denied it, enable it in the phone's app settings under Notifications.
