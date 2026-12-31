# Security Audit Report — SURVIVAL WORLD

**Date**: 2026-12-30  
**Scope**: Android client (`com.aistudio.survivalworld.xkqrzb`), Firebase Auth integration, `firestore.rules`, `SurvivalRepository.kt`, deep-link handling, localization hygiene.

## 1. Authentication & Session Security
- **Google Sign-In via Credential Manager**: Uses `GetSignInWithGoogleOption` / `GetGoogleIdOption` and exchanges the Google ID token via `Firebase.auth.signInWithCredential(...)`.
- **No Anonymous Auth**: Zero occurrences of `signInAnonymously()` anywhere in `app/src/main/`.
- **Clean Sign-Out Lifecycle**: `SurvivalViewModel.cleanupBeforeSignOut(...)` flushes player state, marks presence offline, and cancels active Firestore listener coroutines before calling `CredentialManager.clearCredentialState(...)` and `Firebase.auth.signOut()`.
- **Reactive Auth Gate**: `MainActivity` gates all game/social screens behind a reactive `FirebaseAuth.AuthStateListener` and scopes `SurvivalViewModel` via `key(user.uid)`.

## 2. Firestore Zero-Trust Rules (`firestore.rules`)
- **Default Deny**: No wildcard allow rules exist; every path is explicitly governed.
- **PII Isolation**: User email (`users/{uid}/private/account`) and save state (`users/{uid}/saves/main`) are readable/writable strictly by `request.auth.uid == uid`. Public directory (`player_directory/{uid}`) exposes only non-PII fields (`nickname`, `playerCode`, `bio`, `onlineStatus`, `activeWorldId`).
- **Base Ownership**: Base structures under `worlds/{worldId}/base_pieces/{pieceId}` enforce `ownerUid == request.auth.uid` on updates and deletes, preventing griefing or door unlocking by other players.
- **Atomic One-Time Death Bag Claims**: `SurvivalRepository.claimDeathBag(...)` uses a Firestore transaction checking `claimed == false` on `worlds/{worldId}/death_bags/{bagId}`, and `firestore.rules` enforces `existing().claimed == false && incoming().claimed == true` with immutable `items` and `ownerUid`, preventing loot duplication.
- **Timestamp Integrity**: Rules validate timestamps with `<= request.time` (avoiding brittle exact equality `== request.time`).
- **Schema & Enum Validation**: Character `direction`, `animState`, `languageCode`, and string lengths are bounded in rules. Russian (`"ru"`) is explicitly disallowed in the allowed `languageCode` set.
- **Verification & Deployment**: All **8/8** security rules tests in `firestore.test.js` passed against the local Firestore emulator (`127.0.0.1:8085`), and `firestore.rules` have been deployed to the project database via `fax.DeployRules`.

## 3. Input Validation & Deep-Link Sanitization
- Deep links (`survivalworld://join?code=XXXXXX`) strip non-alphanumeric characters, uppercase, and strictly require length `6` before triggering any lobby query.
- Nickname (`<= 24` chars) and bio (`<= 160` chars) are bounded in both UI and Firestore rules.
- No dynamic code loading, WebViews, or raw HTML rendering are used anywhere in the app.

## 4. Secrets & Configuration Hygiene
- Zero hardcoded API keys, OAuth secrets, or server credentials in Kotlin source code.
- Named Firestore database ID is resolved from generated `firebase_applet_config.xml` (`R.string.firestore_database_id`), never hardcoded parameterless defaults.
- Existing `debug.keystore` and Gradle `signingConfigs` remain untouched.

## 5. Known Limitations & Recommendations
- **Client-side combat/inventory ticks**: Because this environment runs serverless Firestore without a custom Node.js game server, zombie damage, crafting consumption, and inventory pickup calculations run on the client before persisting to Firestore. For competitive/public release, move crafting/combat authority to a Cloud Function or dedicated Colyseus server (see `DEPLOYMENT.md`).
- **Physical multi-device testing**: Automated verification covered local JVM/Robolectric tests, Firestore emulator rules tests, and APK compilation. Live multi-device testing on two physical Android devices (Google Sign-In, cross-device chat, lobby approval, simultaneous world sync) should be performed after publishing/installing the APK.
