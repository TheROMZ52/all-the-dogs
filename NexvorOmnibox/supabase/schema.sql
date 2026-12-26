create extension if not exists pgcrypto;
create table if not exists public.bot_connections(
 id uuid primary key default gen_random_uuid(), owner_id uuid not null references auth.users(id) on delete cascade,
 platform text not null check(platform in('telegram','rubika')), display_name text not null, username text,
 encrypted_token text not null, token_nonce text not null, token_tag text not null,
 status text not null default 'connected' check(status in('connected','disconnected','error')),
 created_at timestamptz not null default now(), updated_at timestamptz not null default now(),
 unique(owner_id,platform,username)
);
alter table public.bot_connections enable row level security;
drop policy if exists "owner reads own bots" on public.bot_connections;
create policy "owner reads own bots" on public.bot_connections for select using(auth.uid()=owner_id);
drop policy if exists "owner deletes own bots" on public.bot_connections;
create policy "owner deletes own bots" on public.bot_connections for delete using(auth.uid()=owner_id);
-- No browser insert/update policy. Writes occur only on trusted server after AES-256-GCM encryption.
