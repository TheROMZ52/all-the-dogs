# Nexvor Omnibox
Persian-first RTL multi-messenger bot management starter.

## Implemented
- Responsive Persian dashboard and Supabase email magic-link login.
- Server-side Supabase session validation.
- Telegram token validation via Bot API getMe.
- AES-256-GCM encryption of bot tokens before database storage.
- Per-user bot metadata listing; API never returns stored tokens.
- Telegram webhook registration when APP_BASE_URL is configured.
- Telegram webhook receiver validates Telegram's secret-token header and stores incoming text/media metadata.
- Authenticated API for listing messages belonging to the signed-in user's bot.
- Supabase RLS policies for per-user bot and message reads.

## Setup
1. Set Vercel Root Directory to `NexvorOmnibox`.
2. Create a Supabase project and run `supabase/schema.sql` in SQL Editor.
3. Enable Email OTP/magic links. Configure Supabase Site URL and redirect URL to your deployed domain.
4. Add Vercel environment variables:
   - `NEXT_PUBLIC_SUPABASE_URL`
   - `NEXT_PUBLIC_SUPABASE_ANON_KEY`
   - `SUPABASE_SERVICE_ROLE_KEY`
   - `TOKEN_ENCRYPTION_KEY` (generate with `openssl rand -base64 32`)
   - `APP_BASE_URL` (deployed HTTPS origin, e.g. https://your-domain.example)
5. Install and build with `npm install` and `npm run build`.

## API
- `POST /api/bots/connect`: authenticated; validates Telegram token, encrypts it, stores bot metadata, and registers a webhook when APP_BASE_URL is set.
- `GET /api/bots/list`: authenticated; returns bot metadata only.
- `POST /api/webhooks/telegram/[botId]`: validates Telegram webhook secret and stores incoming updates.
- `GET /api/messages?botId=...`: authenticated; returns recent messages for an owned bot.

## Recently added
- Inbox UI with recent Telegram messages and chat selection.
- Authenticated Telegram text-reply endpoint; bot tokens are decrypted only on the server.

## Not implemented yet
Rubika adapter, media download/upload and sending, webhook retries, bot deletion/rotation, rate limits, audit log and production deployment verification. Telegram bots only receive updates delivered to them by Telegram; they cannot read arbitrary personal-account conversations. Never log tokens.
