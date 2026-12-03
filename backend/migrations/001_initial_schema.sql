-- VGO IPTV & OTT Platform - PostgreSQL Initial Schema Migration
-- Covers: Users, Admin Users, Channels, Categories, Playlists, EPG, Movies,
-- Series, Seasons, Episodes, Packages, Subscriptions, Coupons, Devices,
-- Watch History, Favorites, Media Servers, Homepage Sections, Resellers,
-- Notifications, Support Tickets, Audit Logs

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE IF NOT EXISTS admin_users (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  email TEXT UNIQUE NOT NULL,
  password_hash TEXT NOT NULL,
  full_name TEXT NOT NULL,
  role TEXT NOT NULL DEFAULT 'ADMIN', -- SUPER_ADMIN, ADMIN, CHANNEL_MANAGER, VOD_MANAGER, FINANCE_MANAGER, SUPPORT, RESELLER
  permissions JSONB NOT NULL DEFAULT '["ALL"]'::jsonb,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  last_login_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS users (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  google_uid TEXT UNIQUE,
  email TEXT UNIQUE NOT NULL,
  display_name TEXT NOT NULL DEFAULT '',
  preferred_language TEXT NOT NULL DEFAULT 'en',
  parental_pin_hash TEXT NOT NULL DEFAULT '1234',
  max_devices INT NOT NULL DEFAULT 4,
  concurrent_limit INT NOT NULL DEFAULT 2,
  is_blocked BOOLEAN NOT NULL DEFAULT FALSE,
  reseller_id UUID REFERENCES admin_users(id) ON DELETE SET NULL,
  last_login_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS channel_categories (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT UNIQUE NOT NULL,
  type TEXT NOT NULL DEFAULT 'LIVE', -- LIVE, VOD
  sort_order INT NOT NULL DEFAULT 0,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  locked BOOLEAN NOT NULL DEFAULT FALSE,
  icon_name TEXT NOT NULL DEFAULT 'tv',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS media_servers (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL,
  base_url TEXT NOT NULL,
  region TEXT NOT NULL DEFAULT 'Asia-South',
  priority INT NOT NULL DEFAULT 1,
  backup_server_id UUID REFERENCES media_servers(id) ON DELETE SET NULL,
  status TEXT NOT NULL DEFAULT 'ONLINE',
  maintenance BOOLEAN NOT NULL DEFAULT FALSE,
  latency_ms INT NOT NULL DEFAULT 25,
  uptime_percent NUMERIC(5,2) NOT NULL DEFAULT 99.95,
  active_streams INT NOT NULL DEFAULT 0,
  max_streams INT NOT NULL DEFAULT 2000,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS channels (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  channel_code TEXT UNIQUE NOT NULL,
  channel_number INT NOT NULL DEFAULT 1,
  name TEXT NOT NULL,
  logo_url TEXT NOT NULL DEFAULT '',
  banner_url TEXT NOT NULL DEFAULT '',
  description TEXT NOT NULL DEFAULT '',
  category_id UUID REFERENCES channel_categories(id) ON DELETE SET NULL,
  category_name TEXT NOT NULL DEFAULT 'General',
  m3u_url TEXT NOT NULL DEFAULT '',
  m3u8_url TEXT NOT NULL,
  backup_urls JSONB NOT NULL DEFAULT '[]'::jsonb,
  previous_urls JSONB NOT NULL DEFAULT '[]'::jsonb,
  epg_id TEXT NOT NULL DEFAULT '',
  quality TEXT NOT NULL DEFAULT 'HD',
  country TEXT NOT NULL DEFAULT 'Nepal',
  language TEXT NOT NULL DEFAULT 'Nepali',
  sort_order INT NOT NULL DEFAULT 0,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  maintenance BOOLEAN NOT NULL DEFAULT FALSE,
  visible BOOLEAN NOT NULL DEFAULT TRUE,
  pinned BOOLEAN NOT NULL DEFAULT FALSE,
  catch_up_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  catch_up_hours INT NOT NULL DEFAULT 24,
  server_id UUID REFERENCES media_servers(id) ON DELETE SET NULL,
  package_tier TEXT NOT NULL DEFAULT 'FREE',
  age_rating TEXT NOT NULL DEFAULT 'ALL',
  locked BOOLEAN NOT NULL DEFAULT FALSE,
  health_status TEXT NOT NULL DEFAULT 'ONLINE',
  last_latency_ms INT NOT NULL DEFAULT 42,
  view_count INT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS playlists (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL,
  source_type TEXT NOT NULL DEFAULT 'URL', -- URL, FILE
  source_url TEXT NOT NULL DEFAULT '',
  channel_count INT NOT NULL DEFAULT 0,
  duplicate_count INT NOT NULL DEFAULT 0,
  auto_sync BOOLEAN NOT NULL DEFAULT TRUE,
  sync_interval_hours INT NOT NULL DEFAULT 12,
  status TEXT NOT NULL DEFAULT 'SYNCED',
  last_error TEXT NOT NULL DEFAULT '',
  last_synced_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS epg_programs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  channel_epg_id TEXT NOT NULL,
  channel_name TEXT NOT NULL DEFAULT '',
  title TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  category TEXT NOT NULL DEFAULT 'General',
  start_time TIMESTAMPTZ NOT NULL,
  end_time TIMESTAMPTZ NOT NULL,
  catch_up_available BOOLEAN NOT NULL DEFAULT TRUE,
  timezone_offset TEXT NOT NULL DEFAULT '+05:45',
  source_name TEXT NOT NULL DEFAULT 'XMLTV-Main',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS movies (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  title TEXT NOT NULL,
  poster_url TEXT NOT NULL DEFAULT '',
  thumbnail_url TEXT NOT NULL DEFAULT '',
  description TEXT NOT NULL DEFAULT '',
  genre TEXT NOT NULL DEFAULT 'Drama',
  release_year INT NOT NULL DEFAULT 2025,
  duration_minutes INT NOT NULL DEFAULT 120,
  rating NUMERIC(3,1) NOT NULL DEFAULT 8.0,
  age_rating TEXT NOT NULL DEFAULT 'PG',
  stream_url TEXT NOT NULL,
  backup_stream_url TEXT NOT NULL DEFAULT '',
  trailer_url TEXT NOT NULL DEFAULT '',
  subtitle_url TEXT NOT NULL DEFAULT '',
  audio_language TEXT NOT NULL DEFAULT 'Nepali',
  collection_name TEXT NOT NULL DEFAULT 'VGO Cinema',
  featured BOOLEAN NOT NULL DEFAULT FALSE,
  trending BOOLEAN NOT NULL DEFAULT FALSE,
  published BOOLEAN NOT NULL DEFAULT TRUE,
  view_count INT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS series (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  title TEXT NOT NULL,
  poster_url TEXT NOT NULL DEFAULT '',
  backdrop_url TEXT NOT NULL DEFAULT '',
  description TEXT NOT NULL DEFAULT '',
  genre TEXT NOT NULL DEFAULT 'Drama',
  release_year INT NOT NULL DEFAULT 2025,
  rating NUMERIC(3,1) NOT NULL DEFAULT 8.4,
  age_rating TEXT NOT NULL DEFAULT 'PG',
  collection_name TEXT NOT NULL DEFAULT 'VGO Originals',
  featured BOOLEAN NOT NULL DEFAULT FALSE,
  published BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS episodes (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  series_id UUID NOT NULL REFERENCES series(id) ON DELETE CASCADE,
  season_number INT NOT NULL DEFAULT 1,
  episode_number INT NOT NULL DEFAULT 1,
  title TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  thumbnail_url TEXT NOT NULL DEFAULT '',
  stream_url TEXT NOT NULL,
  subtitle_url TEXT NOT NULL DEFAULT '',
  duration_minutes INT NOT NULL DEFAULT 45,
  audio_language TEXT NOT NULL DEFAULT 'English',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS packages (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  plan_code TEXT UNIQUE NOT NULL, -- TRIAL, MONTHLY, QUARTERLY, HALF_YEARLY, YEARLY
  name TEXT NOT NULL,
  duration_days INT NOT NULL,
  price_usd NUMERIC(10,2) NOT NULL DEFAULT 0.00,
  max_devices INT NOT NULL DEFAULT 4,
  concurrent_streams INT NOT NULL DEFAULT 2,
  includes_vod BOOLEAN NOT NULL DEFAULT TRUE,
  includes_4k BOOLEAN NOT NULL DEFAULT TRUE,
  includes_catch_up BOOLEAN NOT NULL DEFAULT TRUE,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  description TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS coupons (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  code TEXT UNIQUE NOT NULL,
  discount_type TEXT NOT NULL DEFAULT 'PERCENT', -- PERCENT, FIXED
  discount_value NUMERIC(10,2) NOT NULL DEFAULT 10.00,
  max_uses INT NOT NULL DEFAULT 100,
  used_count INT NOT NULL DEFAULT 0,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  expires_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS subscriptions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  package_id UUID REFERENCES packages(id) ON DELETE SET NULL,
  package_name TEXT NOT NULL,
  amount_usd NUMERIC(10,2) NOT NULL DEFAULT 0.00,
  discount_usd NUMERIC(10,2) NOT NULL DEFAULT 0.00,
  coupon_code TEXT NOT NULL DEFAULT '',
  payment_method TEXT NOT NULL DEFAULT 'STRIPE_CARD',
  payment_status TEXT NOT NULL DEFAULT 'PAID', -- PAID, PENDING, EXPIRED, CANCELLED
  invoice_number TEXT UNIQUE NOT NULL,
  starts_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  expires_at TIMESTAMPTZ NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS devices (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  device_name TEXT NOT NULL,
  device_type TEXT NOT NULL DEFAULT 'ANDROID_TV',
  activation_code TEXT NOT NULL,
  activated BOOLEAN NOT NULL DEFAULT TRUE,
  ip_address TEXT NOT NULL DEFAULT '',
  app_version TEXT NOT NULL DEFAULT '1.0.0',
  last_active_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS watch_history (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  content_id TEXT NOT NULL,
  content_type TEXT NOT NULL DEFAULT 'MOVIE', -- LIVE, MOVIE, EPISODE
  title TEXT NOT NULL,
  poster_url TEXT NOT NULL DEFAULT '',
  stream_url TEXT NOT NULL DEFAULT '',
  position_ms BIGINT NOT NULL DEFAULT 0,
  duration_ms BIGINT NOT NULL DEFAULT 0,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE(user_id, content_id)
);

CREATE TABLE IF NOT EXISTS favorites (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  item_id TEXT NOT NULL,
  item_type TEXT NOT NULL DEFAULT 'LIVE',
  title TEXT NOT NULL,
  image_url TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE(user_id, item_id)
);

CREATE TABLE IF NOT EXISTS homepage_sections (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  title TEXT NOT NULL,
  section_type TEXT NOT NULL, -- HERO, APPS, CONTINUE_WATCHING, VOD_MOVIES, LIVE_CHANNELS, VOD_SERIES, PROMO_BANNER
  category_filter TEXT NOT NULL DEFAULT '',
  sort_order INT NOT NULL DEFAULT 0,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  campaign_schedule TEXT NOT NULL DEFAULT 'Always On'
);

CREATE TABLE IF NOT EXISTS notifications (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  title TEXT NOT NULL,
  body TEXT NOT NULL,
  type TEXT NOT NULL DEFAULT 'BROADCAST',
  target_group TEXT NOT NULL DEFAULT 'ALL',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS support_tickets (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID REFERENCES users(id) ON DELETE SET NULL,
  subject TEXT NOT NULL,
  category TEXT NOT NULL DEFAULT 'General',
  priority TEXT NOT NULL DEFAULT 'MEDIUM',
  status TEXT NOT NULL DEFAULT 'OPEN',
  message TEXT NOT NULL,
  admin_reply TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS audit_logs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  actor_email TEXT NOT NULL,
  actor_role TEXT NOT NULL,
  action TEXT NOT NULL,
  target TEXT NOT NULL,
  severity TEXT NOT NULL DEFAULT 'INFO',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_channels_category ON channels(category_name, sort_order);
CREATE INDEX IF NOT EXISTS idx_channels_enabled ON channels(enabled, visible);
CREATE INDEX IF NOT EXISTS idx_epg_channel_time ON epg_programs(channel_epg_id, start_time, end_time);
CREATE INDEX IF NOT EXISTS idx_subscriptions_user ON subscriptions(user_id, expires_at);
CREATE INDEX IF NOT EXISTS idx_watch_history_user ON watch_history(user_id, updated_at DESC);
