# Google Calendar setup

To link Google Calendar in the app, you need OAuth 2.0 credentials and to set environment variables for the backend.

## 1. Create OAuth credentials in Google Cloud

1. Go to [Google Cloud Console](https://console.cloud.google.com/).
2. Create a project (or pick an existing one).
3. Open **APIs & Services** → **Credentials**.
4. Click **Create credentials** → **OAuth client ID**.
5. If asked, configure the **OAuth consent screen**:
   - Choose **External** (or Internal for workspace only).
   - Fill in App name (e.g. "AI Personal Assistant"), User support email, Developer contact.
   - Add scope: `https://www.googleapis.com/auth/calendar.events` (or use Calendar API and add the scope when prompted).
   - **Important:** While the app is in **Testing** mode, only **Test users** can sign in. Go to **OAuth consent screen** → **Test users** → **Add users** → add your Google account (e.g. the one you use to sign in: `risgho21@gmail.com`). Save.
   - Save.
6. Back to **Create OAuth client ID**:
   - Application type: **Web application**.
   - Name: e.g. "Productivity Agent".
   - **Authorized redirect URIs**: add:
     - Local: `http://localhost:8080/api/auth/google/callback` (or your backend port, e.g. `http://localhost:8081/api/auth/google/callback`).
     - Production: `https://your-api-domain.com/api/auth/google/callback`.
7. Click **Create**. Copy the **Client ID** and **Client secret**.

## 2. Set environment variables

Set these where the backend runs (e.g. `.env`, shell, or deployment config):

```bash
GOOGLE_CLIENT_ID=your-client-id.apps.googleusercontent.com
GOOGLE_CLIENT_SECRET=your-client-secret
GOOGLE_REDIRECT_URI=http://localhost:8080/api/auth/google/callback
```

- **Local backend on port 8081:** use `GOOGLE_REDIRECT_URI=http://localhost:8081/api/auth/google/callback`.
- **Production:** use your real backend URL, e.g. `https://api.yourapp.com/api/auth/google/callback`, and add that exact URL under **Authorized redirect URIs** in the Google Cloud OAuth client.

## 3. Restart the backend

Restart the Spring Boot app so it picks up the new variables. Then in the app go to **Settings** → **Connect Google Calendar**. You should be redirected to Google to sign in and grant calendar access.

## Troubleshooting

- **"Missing required parameter: client_id"**  
  Backend is not seeing `GOOGLE_CLIENT_ID`. Check that the variable is set in the environment that runs the backend (e.g. `echo $GOOGLE_CLIENT_ID` in the same shell where you start the app).

- **Redirect URI mismatch**  
  The `GOOGLE_REDIRECT_URI` value must match exactly one of the **Authorized redirect URIs** in the Google Cloud OAuth client (including scheme, host, port, and path).

- **"Access blocked" / 403 access_denied**  
  Your app is in **Testing** mode, so only **Test users** can connect. In [Google Cloud Console](https://console.cloud.google.com/) → **APIs & Services** → **OAuth consent screen** → scroll to **Test users** → **Add users** → add the Gmail address you use to sign in (e.g. `risgho21@gmail.com`) → **Save**. Then try "Connect Google Calendar" again.

- **400 / other errors**  
  Check the OAuth consent screen and that the Calendar scope is added. For external testing you must add test users as above.
