# Browser push notifications setup

To enable "Enable push notifications" in Settings, you need **VAPID keys** configured on the backend.

## 1. Generate VAPID keys

From the project root (or any folder with Node available):

```bash
npx web-push generate-vapid-keys
```

You’ll see output like:

```
Public Key:
BEl62iUYgUivxIkv69yViEuiBIa-Ib27SEr2...
Private Key:
...
```

Or to get both in one go (e.g. for copying into `.env`):

```bash
npx web-push generate-vapid-keys --json
```

## 2. Add them to `.env`

Open `.env` in the project root and set:

```bash
VAPID_PUBLIC_KEY=<paste the Public Key here>
VAPID_PRIVATE_KEY=<paste the Private Key here>
```

Use the **full** key strings (they are long). No quotes needed unless the value contains spaces.

## 3. Restart the backend

Restart the Spring Boot app so it loads the new variables. Then in the app go to **Settings** → **Enable push notifications**. After allowing browser permission, notifications should work.

## 4. Service worker (optional)

For push to work in production, the app must be served over HTTPS (or localhost) and a service worker file `sw.js` must be available at the site root. The frontend already expects `/sw.js`; create one if you don’t have it (e.g. a minimal worker that listens for push events).

## Troubleshooting

- **"VAPID key not configured on server"**  
  Backend is not seeing `VAPID_PUBLIC_KEY` / `VAPID_PRIVATE_KEY`. Ensure they are set in the same environment that runs the backend (e.g. the `.env` file loaded when you start the app).

- **Push fails with 401 / Invalid authentication**  
  The private key must match the public key. Regenerate a pair and update both in `.env`.
