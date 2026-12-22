# OStudio E2E tests

## Install

```bash
cd frontend
npm install
npx playwright install --with-deps chromium
```

## Run against local Vite

```bash
npm run test:e2e
```

## Run against a deployed OStudio instance

Use a dedicated ADMIN test account because the CRUD workflow verifies ontology deletion.

```bash
export PLAYWRIGHT_BASE_URL=http://YOUR_HOST:18080
export OSTUDIO_TEST_USERNAME=your-admin-user
export OSTUDIO_TEST_PASSWORD='your-password'
npm run test:e2e
```

Never commit real credentials. The test creates a uniquely named ontology, creates
and removes a class, checks the model PUT requests and backend persistence, then
deletes only the ontology created by that test.

For interactive debugging:

```bash
npm run test:e2e:ui
npm run test:e2e:report
```
