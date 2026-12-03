# VGO — Enterprise IPTV & OTT Streaming Platform

Complete NetTV-inspired IPTV/OTT platform featuring:
- **Android TV & Mobile App (`app/`)**: Jetpack Compose + AndroidX Media3 ExoPlayer (HLS `.m3u8` / MP4 + multi-source backup failover + PiP + Catch-Up + Multi-Profile + Kids Mode + Parental PIN + In-App Super Admin & Reseller Console) powered by Firebase Firestore & Credential Manager Google Sign-In.
- **NestJS + PostgreSQL + Redis Backend (`/backend`)**: JWT + RBAC, individual channel URL isolation, bulk M3U `#EXTM3U` import/export, VOD movies & series, EPG, users, packages, subscriptions, and Swagger API docs.
- **Web Admin Panel & HLS.js Web Player (`/web-admin`)**: Responsive React + Tailwind admin console and live/VOD web player.
- **Docker Stack (`/docker-compose.yml`, `/nginx/nginx.conf`)**: One-command PostgreSQL, Redis, API, Web Admin/Player, and Nginx deployment.

See [`/docs/DEPLOYMENT_AND_API.md`](docs/DEPLOYMENT_AND_API.md) for full API endpoints, APK build commands, and production deployment instructions.
