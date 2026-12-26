create extension if not exists pgcrypto;
create table if not exists public.bot_connections(
 id uuid primary key default gen_random_uuid(), owner_id uuid not null references auth.users(id) on delete cascade,
 platform text not null check(platform in('telegram','rubika')), display_name text not null, username text,
 encrypted_token text not null, token_nonce text not null, token_tag text not null,
 webhook_secret text, status text not null default 'connected' check(status in('connected','disconnected','error')),
 created_at timestamptz not null default now(), updated_at timestamptz not null default now(),
 unique(owner_id,platform,username)
);
alter table public.bot_connections add column if not exists webhook_secret text;
alter table public.bot_connections enable row level security;
drop policy if exists "owner reads own bots" on public.bot_connections;
create policy "owner reads own bots" on public.bot_connections for select using(auth.uid()=owner_id);
drop policy if exists "owner deletes own bots" on public.bot_connections;
create policy "owner deletes own bots" on public.bot_connections for delete using(auth.uid()=owner_id);
create table if not exists public.bot_messages(
 id uuid primary key default gen_random_uuid(), bot_id uuid not null references public.bot_connections(id) on delete cascade,
 platform_message_id bigint, chat_id text not null, chat_type text, sender_id text, sender_name text,
 text_body text, media_type text, file_id text, raw_update jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now()
);
alter table public.bot_messages add column if not exists raw_update jsonb not null default '{}'::jsonb;
alter table public.bot_messages add column if not exists platform_message_key text;
update public.bot_messages set platform_message_key=platform_message_id::text where platform_message_key is null and platform_message_id is not null;
drop index if exists public.bot_messages_dedupe_idx;
create unique index if not exists bot_messages_dedupe_idx on public.bot_messages(bot_id,chat_id,platform_message_key);
create index if not exists bot_messages_bot_chat_created_idx on public.bot_messages(bot_id,chat_id,created_at desc);
alter table public.bot_messages enable row level security;
drop policy if exists "owners read messages from own bots" on public.bot_messages;
create policy "owners read messages from own bots" on public.bot_messages for select using(exists(select 1 from public.bot_connections b where b.id=bot_messages.bot_id and b.owner_id=auth.uid()));
-- No browser insert/update policy. Writes occur only on trusted server after token encryption.
