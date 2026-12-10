# ThunderID Android SDK (bundled)

The source of the ThunderID Android SDK (`dev.thunderid:android`), bundled so the app builds with nothing but this
skill. The app needs SDK behavior that is newer than the SDK's latest release, so it cannot use a released version
yet:

- `ActiveSessions`, for the Devices tab.
- Exchanging the sign-in flow's assertion at the token endpoint (RFC 8693) for the access token account requests
  need, and sending token requests as forms.
- Profile fields in the order the user type sets, without the internal `sub`.
- The sign-in form's text resolved before the form shows.
- `Passkeys`, for listing, adding and removing the user's own passkeys through `/users/me/passkeys` and Credential
  Manager.

Source: https://github.com/thunder-id/android-sdks at `0746105a3f1326e9b2867ac500069933cc85c79a`, with the changes above, and only
`src/main` and a build file trimmed to what an app build needs (no tests, publishing or lint). Apache License 2.0,
in `LICENSE`.

When a released SDK carries all of these, drop this folder and depend on that release instead.
