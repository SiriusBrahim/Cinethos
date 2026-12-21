# Cinethos TMDB Proxy Service

This directory is the deployment root for the standalone TMDB API service.

## Deployment

- Vercel project root directory: `tmdb-proxy-service`
- Runtime: Node.js
- Required production environment variable: `TMDB_API_KEY` (Sensitive)
- Android integration remains disabled until separately approved.

## Routes

- `GET /api/tmdb-status`
- `GET /api/tmdb?path=/discover/movie&page=1`
- `GET /api/tmdb-image?path=<TMDB image path>&size=w500`

The service reuses the allowlisted TMDB proxy implementation in `src/server/tmdb-proxy.ts`.
Vercel Firewall provides deployment-wide per-IP rate limiting; the function also retains
a secondary per-instance guard. The latter is not a global quota.
