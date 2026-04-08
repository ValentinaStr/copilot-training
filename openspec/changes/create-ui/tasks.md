## Implementation Tasks

The following tasks break the `create-ui` change into runnable implementation steps.

- [ ] Create frontend scaffold (`ui/`) using React + Vite + TypeScript
  - Components: `ConversionPage`, `RatesPage`, `TrendsPage`, `AdminPage`
  - Shared utilities: API client, auth helper, chart wrapper
  - Basic styling: Tailwind or small CSS system
- [ ] Implement UI routes and client-side navigation under `/ui`
- [ ] Implement API client calls to existing endpoints:
  - `/api/v1/currencies`
  - `/api/v1/currencies/exchange-rates`
  - `/api/v1/currencies/trends`
  - `/api/v1/currencies/refresh` (admin)
- [ ] Add `admin-ui` pages protected by backend roles (no client-side authority enforcement)
- [ ] Build integration: produce `dist/` and copy into `src/main/resources/static/ui/` when `INCLUDE_UI=true`
- [ ] Update `Dockerfile` / image build to accept `INCLUDE_UI` build arg and include assets conditionally
- [ ] Add CI pipeline step (Maven job) to run frontend `npm ci && npm run build` when `INCLUDE_UI=true` and copy artifacts into the backend package
- [ ] Add Spring `UiController` to serve `/ui` and static assets from classpath
- [ ] Add configuration property `ui.enabled` and conditional bean to enable UI routes only when enabled
- [ ] Unit tests: controller + simple API client mocks for UI integration
- [ ] Smoke integration tests (staging): verify UI loads, conversion flow works, admin endpoint protected
- [ ] Accessibility checks: basic keyboard navigation and aria attributes for charts
- [ ] Documentation: update `README.md` and `openspec` specs to list the new capability `web-ui` and deployment notes
- [ ] Release checklist: staging rollout, monitor logs/metrics, rollback plan

Completing these tasks will satisfy the `tasks` artifact for the change and enable final QA and release work.
