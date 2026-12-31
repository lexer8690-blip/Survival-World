# Deployment Guide — SURVIVAL WORLD

## 1. Current Cloud Backend (Firebase)
- **Project ID**: `project-c53c473b-7da0-484a-89a`
- **Firestore Database ID**: `ai-studio-android-survival-80532639-b2db-4634-b982-a98949bc92ad`
- **Application ID**: `com.aistudio.survivalworld.xkqrzb`
- **Authentication**: Google Sign-In via Jetpack `CredentialManager` (`google-services.json` is pre-configured with the project's SHA-1/SHA-256 certificate hashes).

## 2. Recommended Firestore Composite Indexes
If Firestore logs an index URL for real-time chat or conversation queries, create the following composite indexes in **Firebase Console → Firestore → Indexes**:

| Collection | Fields | Order |
|---|---|---|
| `conversations` | `memberUids` (Arrays), `updatedAt` (Desc) | Descending |
| `conversations/{id}/messages` | `memberUids` (Arrays), `createdAt` (Asc) | Ascending |
| `users/{uid}/notifications` | `readState` (Asc), `createdAt` (Desc) | Descending |

## 3. Deploying Security Rules
Security rules live in `/firestore.rules` and are validated against `/firestore.test.js`.
Deploy via Firebase CLI (or automatically via the platform RPC):
```bash
firebase deploy --only firestore:rules
```

## 4. Android APK / AAB Release Build
- Export or build from Android Studio / Gradle:
  - Debug APK: `./gradlew :app:assembleDebug`
  - Release AAB: `./gradlew :app:bundleRelease` (supply `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` via environment secrets — never commit keystores or `local.properties`).
- Update SHA-1 / SHA-256 fingerprints in Firebase Console when signing with your production Play App Signing key.

## 5. Optional: Adding Email/Password Authentication
This environment provisions **Google Sign-In exclusively** via Credential Manager. To optionally offer Email/Password login in a self-managed fork:
1. Enable **Email/Password** in Firebase Console → Authentication → Sign-in method.
2. Add verification emails and rate-limited password reset flows.
3. Keep `firestore.rules` strict (`request.auth != null && request.auth.uid == userId`). Never enable Anonymous Authentication.

## 6. Optional: Standalone Web / Colyseus Dedicated Server
For ultra-high tick-rate (>20 Hz) server-authoritative zombie simulation across 50+ concurrent players in a single instance, you can deploy a companion Node.js + Colyseus server (e.g., on Cloud Run or Railway) that verifies Firebase ID tokens using `firebase-admin` on WebSocket handshake and persists player saves/cosmetics to this same Firestore database.
