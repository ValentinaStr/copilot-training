## Context

The proposal adds a lightweight web UI to expose currency conversion, latest rates, and trend visualizations. The backend currently exposes REST endpoints that provide rates, conversions, trends, and admin refresh controls. The service is a Spring Boot app packaged as a Docker image; CI is Maven-based. The UI should be optional, low-maintenance, and reuse existing security and role model.

## Goals / Non-Goals

**Goals:**
- Provide a small, responsive UI offering: conversion tool, latest rates list, trend charts, and an admin page for manual refresh/health.  
- Keep API contracts non-breaking; use only existing endpoints where possible.  
- Ship as static assets served by the existing backend Docker image.  
- Use familiar, well-supported frontend libraries to minimize long-term maintenance.

**Non-Goals:**
- Full redesign of backend APIs or adding public unauthenticated endpoints for admin features.  
- Replacing existing UI frameworks used elsewhere — prefer a minimal, self-contained module.

## Decisions

1. Hosting model: Bundle static SPA artifacts into the Spring Boot `resources/static/ui/` path and serve them under `/ui`.
   - Rationale: Zero-config deployment, single Docker image, reuses existing auth and ingress routing.
   - Alternatives considered: Separate UI service (adds infra complexity) — rejected for initial iteration.

2. Frontend stack: React + Vite + TypeScript + Tailwind for quick dev DX and small bundles.
   - Rationale: Fast build, widely understood, good for incremental pages.  
   - Alternative: Vanilla JS or server-side templates (Thymeleaf). Server templates reduce JS surface but slow interactive features; chosen SPA for better UX.

3. Charts: Use Chart.js (lightweight) for trend visualization.

4. Auth: Reuse backend role-based checks. `admin-ui` routes will call existing admin endpoints and require Basic/Auth (or existing session) — frontend will not implement privileges locally.

5. Feature flags: Make UI available behind a property `ui.enabled` (default `false`) and an image build flag `INCLUDE_UI` to allow minimal deployments without UI assets.

6. API surface: Prefer using existing endpoints (`/api/v1/currencies`, `/api/v1/currencies/exchange-rates`, `/api/v1/currencies/trends`, `/api/v1/currencies/refresh`) and add small UI-only endpoints only if necessary (documented in spec).

## Risks / Trade-offs

- [Risk] Increased Docker image size and build time due to bundling UI. → Mitigation: Make UI optional via `INCLUDE_UI` build arg and keep assets minimal.
- [Risk] Frontend security mistakes could expose admin controls. → Mitigation: Backend enforces role checks; do not rely on client-side checks.
- [Risk] Additional maintenance burden for JS dependencies. → Mitigation: Keep stack minimal, prefer LTS libs, document upgrade process.

## Migration Plan

1. Add frontend module under `ui/` with its own `package.json` and build script `npm run build`.  
2. CI: Add `npm ci && npm run build` step, then copy `dist` contents to `src/main/resources/static/ui/` during Maven packaging when `INCLUDE_UI=true`.  
3. Add Spring controller to redirect `/ui` to `index.html` and serve static assets from classpath.  
4. Run integration smoke tests on staging (verify public pages render, conversions work, admin routes protected).  
5. Rollout: enable `ui.enabled=true` in staging, monitor logs and performance, then enable in production behind feature flag.
6. Rollback: disable `ui.enabled` and redeploy previous image.

## Open Questions

- Do we prefer a zero-JS server-rendered approach for minimal dependencies, or accept SPA trade-offs?  
- Should the UI be served from the same origin (recommended) or a separate subdomain/service?  
- Which charting library (Chart.js vs lightweight SVG solution) is preferred for accessibility and bundle size?

Completing this design document enables writing `tasks.md` and the spec artifacts that enumerate exact page requirements and API contracts.
