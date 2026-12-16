# Nox Keyboard — Private Vercel Admin Panel

Zero-update Cloud Theme Publisher, Pro Redeem Code Manager, and App Notice Dashboard for **Nox Keyboard (`com.nox.keyboard`)**.

## 3-Step Free Deployment on Vercel

1. **Import on Vercel:**
   - Go to [vercel.com/new](https://vercel.com/new) → Import `shahin0964/Nox-Keyboard`
   - Set **Root Directory** to `admin-panel`
2. **Add Free Persistent Storage (1 Click):**
   - In your Vercel project → **Storage** tab → **Create Database** → choose **Upstash Redis / KV** (Free tier) and connect it to the project. This automatically sets `KV_REST_API_URL` and `KV_REST_API_TOKEN`.
3. **Set Your Private Admin Password:**
   - In Vercel project → **Settings → Environment Variables**, add:
     - `ADMIN_PASSWORD` = your strong secret password (only you know this!)
     - `ADMIN_JWT_SECRET` = any random 32+ character string
   - Redeploy! Your private admin panel is live at `https://your-project.vercel.app`.

## Public Endpoints (Used by Nox Keyboard App)
- `GET /api/public/config` — Returns published Cloud Themes and active Notice Banner.
- `POST /api/public/redeem` — Validates `{ code, deviceId }` and unlocks Pro membership.
