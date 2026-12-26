# Nexvor Omnibox
Persian-first RTL multi-messenger bot management starter.

## Implemented
- Responsive Persian dashboard and Supabase email magic-link login.
- Server-side Supabase session validation.
- Telegram and Rubika token validation via their getMe APIs.
- AES-256-GCM encryption of bot tokens before database storage.
- Per-user bot metadata listing; API never returns stored tokens.
- Telegram and Rubika webhook registration when APP_BASE_URL is configured.
- Telegram webhook receiver validates Telegram's secret-token header and stores incoming text/media metadata.
- Rubika ReceiveUpdate webhook uses an unguessable per-bot URL secret and stores incoming text updates.
- Authenticated API for listing messages belonging to the signed-in user's bot.
- Authenticated Telegram media streaming proxy; incoming images, MP4 video, and supported audio can be previewed inline, while other files download as attachments. File IDs are checked against the selected owned bot.
- Authenticated Rubika text replies through the Rubika Bot API.
- Shared string message key supports Rubika's string message IDs and Telegram's numeric IDs.
- Supabase RLS policies for per-user bot and message reads.

## Setup
1. Set Vercel Root Directory to `NexvorOmnibox`.
2. Create a Supabase project and run `supabase/schema.sql` in SQL Editor. Re-run it after pulling updates that add database columns or indexes.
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
- `POST /api/webhooks/rubika/[botId]?secret=...`: validates the per-bot secret and stores Rubika text updates.
- `GET /api/messages?botId=...`: authenticated; returns recent messages and media file IDs for an owned bot.
- `GET /api/messages/media?botId=...&fileId=...`: authenticated; verifies ownership and streams an incoming Telegram file without exposing the bot token; `inline=1` enables safe image, MP4 video, and audio previews.
- `POST /api/messages/send`: authenticated; accepts JSON text messages or multipart form data with `botId`, `chatId`, optional `text`, and optional `file`.

## Recently added
- Inbox UI with recent Telegram messages and chat selection.
- Authenticated Telegram text and media sending (photo, video, audio, document); bot tokens are decrypted only on the server.
- Upload validation: 20 MB maximum and an explicit MIME-type allowlist.
- Message deduplication index compatible with the webhook upsert conflict target.

## Not implemented yet
Rubika media upload/download, Rubika inline-event handling, webhook retries, bot deletion/rotation, rate limits, audit log and production deployment verification. Telegram bots only receive updates delivered to them by Telegram; they cannot read arbitrary personal-account conversations. Never log tokens.
