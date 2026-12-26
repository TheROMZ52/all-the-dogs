# Nexvor Omnibox
Persian-first RTL multi-messenger bot management starter.

## Implemented
- Responsive Persian dashboard and email magic-link login.
- Supabase Auth session validation on server API routes.
- Telegram Bot API getMe token validation.
- AES-256-GCM encryption before saving Telegram bot tokens.
- Per-user bot metadata listing; API never returns stored tokens.
- Supabase RLS enabled; browser cannot insert or update bot records.

## Setup
1. Set Vercel Root Directory to `NexvorOmnibox`.
2. Create a Supabase project and run `supabase/schema.sql` in SQL Editor.
3. Enable Email OTP/magic links. Configure Supabase Site URL and redirect URL to your deployed domain.
4. Add these Vercel environment variables:
   - `NEXT_PUBLIC_SUPABASE_URL`
   - `NEXT_PUBLIC_SUPABASE_ANON_KEY`
   - `SUPABASE_SERVICE_ROLE_KEY`
   - `TOKEN_ENCRYPTION_KEY` (generate with `openssl rand -base64 32`)
5. Install and build with `npm install` and `npm run build`.

## API
- `POST /api/bots/connect`: authenticated; validates Telegram bot token, encrypts it with AES-256-GCM, then stores it.
- `GET /api/bots/list`: authenticated; returns bot metadata only.

## Not implemented
Rubika adapter, Telegram webhook ingestion, inbox, replying, media/file transfer, bot deletion/rotation, rate limits, audit log and production deployment verification. Do not enter real tokens until environment variables and the Supabase schema are configured. Never log tokens.
