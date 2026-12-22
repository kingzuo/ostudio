# OStudio E2E tests

Install dependencies and the Chromium browser:

```bash
cd frontend
npm install
npx playwright install --with-deps chromium
```

Run the end-to-end suite:

```bash
npm run test:e2e
```

Open the interactive runner or HTML report:

```bash
npm run test:e2e:ui
npm run test:e2e:report
```

To test an already-running instance, set `PLAYWRIGHT_BASE_URL`, for example:

```bash
PLAYWRIGHT_BASE_URL=http://127.0.0.1:18080 npm run test:e2e
```

The initial smoke test only verifies that the Vue application mounts and does not
throw an uncaught browser exception. Business-flow tests will be added against
the actual UI labels and API contracts to avoid brittle guessed selectors.
