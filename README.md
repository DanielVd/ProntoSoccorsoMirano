# Pronto Soccorso Mirano

Independent Android app displaying emergency department patient counts by triage category in Mirano, Italy.

## Features

- Five triage categories with patients receiving care and waiting.
- Manual and automatic refresh every five minutes while active.
- Last valid data cache and stale-data indication.
- Light and dark themes.

Data is informational and does not indicate waiting times. For emergencies, call 112.

## Build

Requires JDK 17 and Android SDK 36. Minimum supported Android version: 9 (API 28).

```sh
./gradlew assembleDebug testDebugUnitTest bundleRelease
```

Release signing is performed separately. Signing keys and local build configuration are not included.

## Privacy

[Privacy policy](https://www.danielvedovato.it/privacy-policy-pronto-soccorso-mirano/)
