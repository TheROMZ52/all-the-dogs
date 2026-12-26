# Nexvor Omnibox
Persian-first RTL multi-messenger bot management starter.

## Current state
- Initial UI and responsive dark dashboard.
- Telegram token validation through Bot API getMe.
- Supabase table schema prepared for encrypted per-user bot tokens.
- This is an isolated subproject; existing repository folders and files are untouched.

## Run
1. Select `NexvorOmnibox` as the Vercel Root Directory, or run from this folder.
2. Install dependencies with `npm install`.
3. Configure Supabase URL, anon key, service role key, and a 32-byte base64 encryption key.
4. Run `supabase/schema.sql` in Supabase SQL Editor.

## Not implemented yet
Authentication and durable token storage, webhook ingestion, inbox, replies, media/file transfer, Rubika API adapter, rate limits and audit trail.
Never log or expose bot tokens. Telegram bots cannot read arbitrary personal account chats; they only receive updates delivered to them by Telegram.
