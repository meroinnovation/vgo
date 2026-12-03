# VGO IPTV & OTT Platform — API & Production Deployment Guide

## 1. Architecture Overview
- **Android TV & Mobile App (`VGO`, `com.aistudio.vgo.iptvqx`)**: Kotlin + Jetpack Compose + AndroidX Media3 ExoPlayer (`media3-exoplayer` & `media3-exoplayer-hls`), D-pad focus navigation, Google Sign-In via Jetpack Credential Manager, real-time Firebase Firestore synchronization, and optional NestJS REST synchronization.
- **Backend API (`/backend`)**: NestJS + PostgreSQL + Redis + JWT RBAC + Swagger OpenAPI (`/api/docs`).
- **Database (`/backend/migrations/001_initial_schema.sql`)**: PostgreSQL DDL for 21 normalized tables (`users`, `admin_users`, `channels`, `channel_categories`, `playlists`, `epg_programs`, `movies`, `series`, `episodes`, `packages`, `coupons`, `subscriptions`, `devices`, `watch_history`, `favorites`, `media_servers`, `homepage_sections`, `notifications`, `support_tickets`, `audit_logs`).
- **Web Admin Panel & Web Player (`/web-admin`)**: Responsive React + Tailwind dashboard and HLS.js player.

## 2. REST API Reference
Base URL: `http://localhost:3001` (Swagger UI available at `/api/docs`)

| Method | Endpoint | Auth / Role | Purpose |
|---|---|---|---|
| `POST` | `/api/auth/admin/login` | Public | Issue RBAC JWT for Web Admin |
| `POST` | `/api/auth/subscriber/token` | Public | Sync Google user session & issue Subscriber JWT |
| `GET` | `/api/health` | Public | PostgreSQL + Redis health telemetry |
| `GET` | `/api/channels` | Public / JWT | List channels with category/search filters |
| `POST` | `/api/channels` | `ADMIN`, `CHANNEL_MANAGER` | Add individual channel with separate M3U/M3U8 & backup URLs |
| `PUT` | `/api/channels/:id` | `ADMIN`, `CHANNEL_MANAGER` | Update only the targeted channel URL/metadata + save URL rollback history |
| `DELETE` | `/api/channels/:id` | `ADMIN`, `CHANNEL_MANAGER` | Remove individual channel |
| `POST` | `/api/channels/:id/test-stream` | `ADMIN`, `CHANNEL_MANAGER` | Probe stream reachability & latency |
| `POST` | `/api/playlists/import` | `ADMIN`, `CHANNEL_MANAGER` | Parse `#EXTM3U`/`#EXTINF` remote URL or raw text with duplicate detection |
| `GET` | `/api/playlists/export` | Public | Export active channels as `#EXTM3U` |
| `GET/POST/PUT/DELETE` | `/api/vod/movies` | `ADMIN`, `VOD_MANAGER` | Manage VOD Movies, trailers, subtitles |
| `GET/POST` | `/api/vod/series` | `ADMIN`, `VOD_MANAGER` | Manage TV Series & Episodes |
| `GET/POST` | `/api/epg` | `ADMIN`, `CHANNEL_MANAGER` | Query and publish EPG program slots |
| `GET/POST/PUT/PATCH/DELETE` | `/api/users` | `ADMIN`, `SUPPORT`, `RESELLER` | User CRUD, block/unblock, device limits |
| `GET/POST` | `/api/packages` & `/api/subscriptions` | `ADMIN`, `FINANCE_MANAGER` | Packages & active subscriptions |
| `GET` | `/api/admin/stats` | Admin Roles | Dashboard KPIs |

## 3. Building & Installing the Android TV APK
```bash
# Build debug APK
gradle :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk

# Build release APK
gradle :app:assembleRelease

# Run Android unit tests
gradle :app:testDebugUnitTest --tests "com.example.VgoPlatformTests" --tests "com.example.ExampleUnitTest"
```

## 4. Docker & Production Deployment
1. Copy `/backend/.env.example` to `/backend/.env` and replace `JWT_SECRET` and `DEFAULT_ADMIN_PASSWORD` with strong secrets.
2. Start the full stack:
   ```bash
   docker compose up -d --build
   ```
3. Access services:
   - Web Admin & Web Player: `http://localhost:3000` (or port `80` via Nginx)
   - Backend API & Swagger Docs: `http://localhost:3001/api/docs`
4. Terminate TLS at Nginx/Cloudflare with HTTPS certificates before exposing publicly, and schedule daily `pg_dump` backups for PostgreSQL.
