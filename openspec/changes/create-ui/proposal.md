## Why

The project lacks a user-facing interface for interacting with currency data. Adding a lightweight, maintainable web UI will make the service accessible to non-developers, improve discoverability of features (conversion, latest rates, trends), and reduce support friction.

## What Changes

- Add a new, simple web-based user interface delivering core flows: currency conversion, latest rates view, and trend visualization.  
- Provide an admin view for manual refresh and operational status.  
- Ship static assets and a small frontend module alongside the existing backend; keep the UI optional and feature-flaggable.

## Capabilities

### New Capabilities
- `web-ui`: Public-facing UI showing currency list, conversion tool, and latest rates.  
- `ui-trends`: Visual trend charts for premium endpoints (trend analysis).  
- `admin-ui`: Restricted admin interface for manual refresh and health checks.

### Modified Capabilities
- None (no spec-level requirement changes to existing APIs are proposed in this proposal).

## Impact

- Code: Add a new `web`/`ui` module (static assets, build configuration) and lightweight controllers to serve the UI.  
- APIs: Existing API surfaces remain unchanged; where new endpoints are needed for UI-only needs they will be non-breaking and documented in the subsequent spec.  
- Ops/CI: Build pipeline will include a step to bundle static assets; Docker image may be updated to serve UI assets.  
- Security: `admin-ui` requires role-based access (reuses existing roles).  

Completing this proposal unlocks design and spec artifacts that will define UI pages, interactions, accessibility, and exact API contracts.  