# Sift

An Android app that checks whether your email has been in data breaches, then gives you a step-by-step plan to fix it. Everything is stored on the phone. There are no accounts and no servers.

## What's in v0.1

| Area | Free | Premium ($2.99/mo or $23.99/yr, 3-day trial) |
|---|---|---|
| Email breach check | 1 email, count only | Unlimited emails, full details, daily monitoring and alerts |
| Fix-it plan | — | Personal tasks generated from what was exposed |
| Phone security checkup | ✓ | ✓ |
| "Has this service been breached?" | ✓ | ✓ |
| Password leak check (k-anonymity) | — | ✓ |
| Data broker search and opt-out guides | — | ✓ with 90-day re-check reminders |
| Account inventory (2FA / unique password) | — | ✓ |
| Monthly security report notification | — | ✓ |

Change what's free or paid in `Features.kt`.

## Tech

Kotlin, Jetpack Compose (Material 3), WorkManager for the daily check, Google Play Billing 7, OkHttp, kotlinx.serialization. Min Android 8.0 (API 26), target API 35.

```
app/src/main/java/com/anthwil/sift/
  Features.kt          free vs paid switches
  data/                AppState model + on-device JSON store
  net/Apis.kt          XposedOrNot + Pwned Passwords clients
  logic/               FixPlan, Score, DeviceCheck, Brokers
  work/MonitorWorker   daily re-check, alerts, monthly report
  billing/             Play subscriptions
  ui/                  screens
```

## Building

- **From your phone:** push to GitHub. The workflow in `.github/workflows/build.yml` builds a debug APK on every push to `main`. Download it from the run's **Artifacts** section.
- **On a PC:** open the folder in Android Studio and press Run.

In debug builds, Premium → **Developer unlock** turns on paid features without a purchase.

## Before launch checklist

1. **XposedOrNot plan:** the free API is for personal/low-volume use. Subscribe to xonAPI+ (from $5/mo) and update `XonApi` in `net/Apis.kt` with the Plus endpoint and API key.
2. **Play Console subscription:** product id `premium`, base plans `monthly` ($2.99) and `yearly` ($23.99), each with a 3-day free-trial offer.
3. **Privacy policy:** host one and link it in Settings and the Play listing. Data safety form: emails are shared with XposedOrNot for breach lookups. Nothing is collected by the developer.
4. **Verify broker URLs and steps** in `logic/Brokers.kt`; these sites change often.
5. **Closed testing:** new personal Play developer accounts must run a closed test (about 12 testers for 14 days) before going to production.
6. **Release signing:** create an upload keystore (never commit it) and build `assembleRelease` / `bundleRelease`.
7. Pick the final app name and icon.

Breach data from [XposedOrNot](https://xposedornot.com). Password checks use [Have I Been Pwned's Pwned Passwords](https://haveibeenpwned.com/Passwords).

Font: Nunito by Vernon Adams et al., SIL Open Font License 1.1 (https://openfontlicense.org).
