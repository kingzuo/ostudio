import { test, expect } from '@playwright/test';

test('canvas resizing and object relationships persist through the model API', async ({ page }) => {
  let model = {
    classes: [
      {
        id: 'taxpayer',
        uri: 'https://example.org/tax#Taxpayer',
        label: '纳税人',
        comment: '',
        superClassUri: null,
        definition: '',
        synonyms: [],
        scope: '',
        examples: [],
      },
      {
        id: 'vat-return',
        uri: 'https://example.org/tax#VatReturn',
        label: '增值税申报',
        comment: '',
        superClassUri: null,
        definition: '',
        synonyms: [],
        scope: '',
        examples: [],
      },
      {
        id: 'filing-record',
        uri: 'https://example.org/tax#FilingRecord',
        label: '申报记录',
        comment: '',
        superClassUri: null,
        definition: '',
        synonyms: [],
        scope: '',
        examples: [],
      },
      // Stress fit-view and connection handles with a larger graph rather than
      // relying on a fixed three-node example.
      ...Array.from({ length: 9 }, (_, index) => ({
        id: `extra-class-${index + 1}`,
        uri: `https://example.org/tax#ExtraClass${index + 1}`,
        label: `扩展类${index + 1}`,
        comment: '',
        superClassUri: null,
        definition: '',
        synonyms: [],
        scope: '',
        examples: [],
      })),
    ],
    properties: [],
    constraints: [],
  };
  const workflow = {
    ontologyId: 'ontology-1',
    status: 'DRAFT',
    reviewComment: null,
    submittedAt: null,
    reviewedAt: null,
  };

  await page.addInitScript(() => {
    sessionStorage.setItem('ostudio-auth', btoa('canvas-e2e:canvas-e2e'));
    localStorage.setItem('ostudio-locale', 'zh-CN');
  });

  await page.route('**/api/auth/me', route => route.fulfill({
    status: 200,
    contentType: 'application/json',
    body: JSON.stringify({ username: 'canvas-e2e', role: 'ADMIN' }),
  }));
  await page.route('**/api/ontologies', route => route.fulfill({
    status: 200,
    contentType: 'application/json',
    body: JSON.stringify([{
      id: 'ontology-1',
      name: 'Canvas E2E Ontology',
      namespace: 'https://example.org/tax#',
      description: '',
    }]),
  }));
  await page.route('**/api/ontologies/ontology-1/model', async route => {
    if (route.request().method() === 'GET') {
      await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(model) });
      return;
    }
    if (route.request().method() === 'PUT') {
      model = route.request().postDataJSON() as typeof model;
      await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(model) });
      return;
    }
    await route.fallback();
  });
  await page.route('**/api/ontologies/ontology-1/workflow', route => route.fulfill({
    status: 200,
    contentType: 'application/json',
    body: JSON.stringify(workflow),
  }));

  await page.goto('/');
  await expect(page.locator('.canvas-toolbar')).toContainText('Canvas E2E Ontology');

  const taxpayer = page.locator('.vue-flow__node-default').filter({ hasText: '纳税人' });
  const vatReturn = page.locator('.vue-flow__node-default').filter({ hasText: '增值税申报' });
  const filingRecord = page.locator('.vue-flow__node-default').filter({ hasText: '申报记录' });
  const lastClass = page.locator('.vue-flow__node-default').filter({ hasText: '扩展类9' });
  await expect(taxpayer).toBeVisible();
  await expect(vatReturn).toBeVisible();
  await expect(filingRecord).toBeVisible();
  await expect(lastClass).toBeVisible();
  await expect(page.locator('.vue-flow__node-default')).toHaveCount(12);
  // Every class must retain four source and four target handles after fit-view.
  for (const node of await page.locator('.vue-flow__node-default').all()) {
    await expect(node.locator('.vue-flow__handle.source')).toHaveCount(4);
    await expect(node.locator('.vue-flow__handle.target')).toHaveCount(4);
    for (const handle of await node.locator('.vue-flow__handle.source, .vue-flow__handle.target').all()) {
      expect(await handle.boundingBox()).not.toBeNull();
    }
  }

  // Select a class and resize from a corner. All four edges and four corners
  // must be available, and the outer Vue Flow frame must follow the card.
  await taxpayer.locator('.concept-node').click();
  const resizeHandles = taxpayer.locator('.node-resize-handle');
  await expect(resizeHandles).toHaveCount(8);
  const beforeResize = await taxpayer.boundingBox();
  expect(beforeResize).not.toBeNull();
  const southEast = taxpayer.locator('[data-resize-handle="se"]');
  const resizeBox = await southEast.boundingBox();
  expect(resizeBox).not.toBeNull();
  await page.mouse.move(resizeBox!.x + resizeBox!.width / 2, resizeBox!.y + resizeBox!.height / 2);
  await page.mouse.down();
  await page.mouse.move(resizeBox!.x + resizeBox!.width / 2 + 55, resizeBox!.y + resizeBox!.height / 2 + 30, { steps: 5 });
  await page.mouse.up();
  const afterResize = await taxpayer.boundingBox();
  expect(afterResize).not.toBeNull();
  expect(afterResize!.width).toBeGreaterThan(beforeResize!.width + 35);
  expect(afterResize!.height).toBeGreaterThan(beforeResize!.height + 15);

  // Canvas dimensions are browser-local layout data and must survive reload.
  // Compare CSS dimensions because fit-view can legitimately change viewport zoom.
  const resizedCardWidth = await taxpayer.locator('.concept-node').evaluate(el => (el as HTMLElement).style.width);
  await page.reload();
  const reloadedTaxpayer = page.locator('.vue-flow__node-default').filter({ hasText: '纳税人' });
  await expect(reloadedTaxpayer).toBeVisible();
  await expect.poll(async () => reloadedTaxpayer.locator('.concept-node').evaluate(el => (el as HTMLElement).style.width))
    .toBe(resizedCardWidth);

  // Drag from the source class to the target class to create a directed
  // ObjectProperty, then verify the create dialog and persisted Domain/Range.
  const sourceHandle = reloadedTaxpayer.locator('.vue-flow__handle.source').first();
  const targetHandle = lastClass.locator('.vue-flow__handle.target').first();
  const sourceBox = await sourceHandle.boundingBox();
  const targetBox = await targetHandle.boundingBox();
  expect(sourceBox).not.toBeNull();
  expect(targetBox).not.toBeNull();
  await page.mouse.move(sourceBox!.x + sourceBox!.width / 2, sourceBox!.y + sourceBox!.height / 2);
  await page.mouse.down();
  await page.mouse.move(targetBox!.x + targetBox!.width / 2, targetBox!.y + targetBox!.height / 2, { steps: 12 });
  await page.mouse.up();

  const createDialog = page.locator('.el-dialog:visible').last();
  await expect(createDialog).toBeVisible();
  await expect(createDialog.locator('input').first()).toHaveValue(/.+/);
  await createDialog.locator('input').first().fill('具有申报');
  await createDialog.getByRole('button', { name: '保存关系' }).click();
  await expect(createDialog).toBeHidden();
  await expect(page.getByRole('group').filter({ hasText: '具有申报' })).toBeVisible();
  await expect.poll(() => model.properties.length).toBe(1);
  expect(model.properties[0].kind).toBe('OBJECT');
  expect(model.properties[0].domainUri).toBe('https://example.org/tax#Taxpayer');
  expect(model.properties[0].rangeUri).toBe('https://example.org/tax#ExtraClass9');

  // Double-click the edge to edit the semantic label without changing its
  // direction or endpoint URIs.
  await page.locator('.vue-flow__edge-path').first().dblclick();
  const editDialog = page.locator('.el-dialog:visible').last();
  await expect(editDialog).toBeVisible();
  await editDialog.locator('input').first().fill('申报');
  await editDialog.getByRole('button', { name: '保存关系' }).click();
  await expect(editDialog).toBeHidden();
  await expect(page.getByRole('group').filter({ hasText: '申报' })).toBeVisible();
  await expect.poll(() => model.properties[0].label).toBe('申报');
  expect(model.properties[0].domainUri).toBe('https://example.org/tax#Taxpayer');
  expect(model.properties[0].rangeUri).toBe('https://example.org/tax#ExtraClass9');

  // The model API, not only the local edge rendering, remains authoritative
  // after a fresh page load.
  await page.reload();
  await expect(page.getByRole('group').filter({ hasText: '申报' })).toBeVisible();
});
