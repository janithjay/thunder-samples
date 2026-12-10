![ThunderID Account Sample](https://raw.githubusercontent.com/thunder-id/samples/main/.github/assets/banners/self-care-account.png)

# ThunderID Account Sample

A React (Vite and TypeScript) app where signed-in users manage their own ThunderID account: view and edit their profile,
change their password, manage passkeys, and sign out of other devices. It is built with the self-care components of the
[ThunderID React SDK](https://www.npmjs.com/package/@thunderid/react) (`@thunderid/react`), used as they are, with no
custom forms.

| Account page tab | SDK component                                |
| ---------------- | -------------------------------------------- |
| Home             | `UserAvatar`, `Card`, `Typography`, `Button` |
| Personal info    | `UserProfile`                                |
| Security         | `ChangeCredential`, `Passkeys`               |
| Devices          | `ActiveSessions`                             |

The top bar uses `SignInButton`, `UserDropdown`, `SignedIn`, and `SignedOut`.

This sample is the same app as the My Account app that ThunderID serves at `/myaccount`.

## Prerequisites

- Node.js 20 or later
- A running ThunderID server (`https://localhost:8090` by default)

## Get the sample

Download the latest zip from the
[releases](https://github.com/thunder-id/samples/releases?q=sample%2Fself-care%2Faccount&expanded=true), or copy the
source:

```bash
npx degit thunder-id/samples/self-care/account my-app
cd my-app
```

## Configure

1. In the ThunderID Console, create a **React** application with `http://localhost:5173` as its redirect URL, and copy
   its client ID.

2. Create your `.env`:

   ```bash
   cp .env.example .env
   ```

   | Variable                        | Description                                                                |
   | ------------------------------- | -------------------------------------------------------------------------- |
   | `VITE_THUNDERID_BASE_URL`       | Base URL of your ThunderID server.                                         |
   | `VITE_THUNDERID_CLIENT_ID`      | Client ID of the application.                                              |
   | `VITE_THUNDERID_APPLICATION_ID` | Optional. ID of the application, to use its name, logo and design (below). |

## Brand it

Everything an end user sees comes from the application's settings in the ThunderID Console, with no ThunderID branding
anywhere, so the app can carry your brand:

- **Name and logo:** the application's name and logo show in the top bar, on the landing page, as the tab title, and as
  the favicon.
- **Design:** the design assigned to the application sets every color, corner radius and font, in light and dark mode.

Set `VITE_THUNDERID_APPLICATION_ID` to read these settings. Until they load, or without the ID, the app shows the name
"My Account", initials in place of a logo, and neutral colors.

## Run

```bash
npm install
npm run dev
```

Open [http://localhost:5173](http://localhost:5173) and sign in. You land on the account page.

## Add a self-care component

When the SDK ships a new self-care component, bump `@thunderid/react` in `package.json` and add the component to
`src/pages/AccountPage.tsx`. For a new area, add a tab to `TABS`, and render the component for that tab.

## Learn more

- [React quickstart guide](https://thunderid.dev/docs/getting-started/connect-your-application/react)
- [React SDK reference](https://thunderid.dev/docs/sdks-and-tools/react/overview)

## License

Apache License 2.0. See [LICENSE](https://github.com/thunder-id/samples/blob/main/LICENSE).
