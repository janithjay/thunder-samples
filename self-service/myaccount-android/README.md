# My BT

A native Android app (Jetpack Compose, Material 3) where users sign in and manage their own account, built on the
ThunderID Android SDK and its components. Application ID: `com.bt.myaccount`.

| Tab | What it shows | ThunderID component |
|---|---|---|
| Home | A greeting, the user's details, a security checkup, and their signed-in devices | `UserAvatar`, `ActiveSessions` |
| Personal info | The user's profile, editable | `UserProfile` |
| Security | Changing the password, and adding and removing passkeys | `ChangeCredential`, `Passkeys` |
| Devices | Where the user is signed in, with sign-out per device | `ActiveSessions` |
| Custom tabs | Widgets built in the ThunderID Console | |

Sign-in runs inside the app through the SDK's `SignIn` component, from the application's sign-in flow on the
server.

## The Console decides how it looks

Each time the app opens, it reads the My Account application's settings from the ThunderID server: its name, logo,
light and dark colors, corner radius, which tabs and sections are hidden, and text set on the server. Change them in
the Console, close the app and open it again: no new build. `brand.properties` holds only what Android needs before
the server answers: the name under the launcher icon, the application ID, the colors of the first start and the
splash screen, and the launcher icon's background. The launcher icon is `src/main/res/drawable/brand_logo.xml`
(or `drawable-nodpi/brand_logo.png`).

## Configure

`config.properties` (not committed; `config.properties.example` lists every key):

| Key | What it is |
|---|---|
| `THUNDERID_BASE_URL` | The ThunderID server |
| `THUNDERID_APPLICATION_ID` | The app's own Mobile application in the Console |
| `THUNDERID_CLIENT_ID` | That application's OAuth client, with the token exchange grant |
| `THUNDERID_MY_ACCOUNT_APPLICATION_ID` | The My Account application whose look and tabs the app shows |

## Build and run

```bash
./gradlew assembleDebug
adb install -r build/outputs/apk/debug/MyAccount-debug.apk
```

For a ThunderID server on this computer, run `adb reverse tcp:8090 tcp:8090` and use `https://localhost:8090`.

## Passkeys

Android creates a passkey for this app only when the passkey's relying party, the domain the sign-in flow's passkey
step names, lists the app in `https://<domain>/.well-known/assetlinks.json`, and the Mobile application allows the
app's origin, `android:apk-key-hash:<signing certificate digest>`. Both depend on the certificate the APK is signed
with, so a debug and a release build each need their own entry.

## Project layout

| Path | What it holds |
|---|---|
| `src/main/kotlin/.../MainActivity.kt` | The SDK's configuration and provider, and the theme |
| `src/main/kotlin/.../AccountMeta.kt` | Reading the My Account application's settings from the server |
| `src/main/kotlin/.../brand/` | The brand: parsing the Console's theme, caching it, and the Material theme |
| `src/main/kotlin/.../layout/AccountLayout.kt` | The tabs and sections, from the Console's My Account layout |
| `src/main/kotlin/.../ui/` | The screens: sign-in, the account with its tabs, and each section |
| `src/main/res/values/strings.xml` | The app's own text. Text set on the server for the application replaces it |
| `thunderid-sdk/` | The ThunderID Android SDK, as source (see its README) |
