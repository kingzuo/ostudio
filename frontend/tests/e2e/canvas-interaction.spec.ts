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
  const edgePath = page.locator('.vue-flow__edge-path').first();
  const edgeMidpoint = await edgePath.evaluate((element) => {
    const path = element as SVGPathElement;
    const point = path.getPointAtLength(path.getTotalLength() / 2);
    const matrix = path.getScreenCTM();
    if (!matrix) throw new Error('Relationship edge has no screen transform');
    const screenPoint = new DOMPoint(point.x, point.y).matrixTransform(matrix);
    return { x: screenPoint.x, y: screenPoint.y };
  });
  // Click the actual SVG stroke rather than the center of its bounding box,
  // which may lie underneath a node even when the visible edge is unobstructed.
  await page.mouse.dblclick(edgeMidpoint.x, edgeMidpoint.y);
  const editDialog = page.locator('.el-dialog:visible').last();
  await expect(editDialog).toBeVisible();
  await editDialog.locator('input').first().fill('申报');
  await editDialog.getByRole('button', { name: '保存关系' }).click();
  await expect(editDialog).toBeHidden();
  // The model API is authoritative for the relationship label and endpoints.
  // The current Vue Flow edge-label slot is not guaranteed to render a DOM
  // element with the slot's class, so verify the persisted label through the
  // actual rename interaction instead of relying on an implementation detail.
  await expect.poll(() => model.properties[0].label).toBe('申报');
  expect(model.properties[0].domainUri).toBe('https://example.org/tax#Taxpayer');
  expect(model.properties[0].rangeUri).toBe('https://example.org/tax#ExtraClass9');

  // Reload from the mocked model API, reopen the edge editor, and verify the
  // saved label is restored into the editor.
  await page.reload();
  const persistedEdgePath = page.locator('.vue-flow__edge-path').first();
  await expect(persistedEdgePath).toBeVisible();
  const persistedEdgeMidpoint = await persistedEdgePath.evaluate((element) => {
    const path = element as SVGPathElement;
    const point = path.getPointAtLength(path.getTotalLength() / 2);
    const matrix = path.getScreenCTM();
    if (!matrix) throw new Error('Persisted relationship edge has no screen transform');
    const screenPoint = new DOMPoint(point.x, point.y).matrixTransform(matrix);
    return { x: screenPoint.x, y: screenPoint.y };
  });
  await page.mouse.dblclick(persistedEdgeMidpoint.x, persistedEdgeMidpoint.y);
  const persistedEditDialog = page.locator('.el-dialog:visible').last();
  await expect(persistedEditDialog).toBeVisible();
  await expect(persistedEditDialog.locator('input').first()).toHaveValue('申报');
});


/**
 * Build a graph with an exact class count for fit-view regression coverage.
 * The first and last classes are deliberately used as the relationship
 * endpoints so every case exercises a long-span connection across the graph.
 */
async function openCanvasWithClassCount(page: import('@playwright/test').Page, nodeCount: number) {
  const classes = Array.from({ length: nodeCount }, (_, index) => {
    const isTaxpayer = index === 0;
    const isVatReturn = index === 1;
    const id = isTaxpayer ? 'taxpayer' : isVatReturn ? 'vat-return' : `extra-class-${index - 1}`;
    const uri = isTaxpayer
      ? 'https://example.org/tax#Taxpayer'
      : isVatReturn
        ? 'https://example.org/tax#VatReturn'
        : `https://example.org/tax#ExtraClass${index - 1}`;
    const label = isTaxpayer ? '纳税人' : isVatReturn ? '增值税申报' : `扩展类${index - 1}`;
    return {
      id, uri, label, comment: '', superClassUri: null, definition: '',
      synonyms: [], scope: '', examples: [],
    };
  });
  let model = { classes, properties: [] as any[], constraints: [] as any[] };
  const workflow = {
    ontologyId: 'ontology-1', status: 'DRAFT', reviewComment: null,
    submittedAt: null, reviewedAt: null,
  };

  await page.addInitScript(() => {
    sessionStorage.setItem('ostudio-auth', btoa('canvas-e2e:canvas-e2e'));
    localStorage.setItem('ostudio-locale', 'zh-CN');
  });
  await page.route('**/api/auth/me', route => route.fulfill({
    status: 200, contentType: 'application/json',
    body: JSON.stringify({ username: 'canvas-e2e', role: 'ADMIN' }),
  }));
  await page.route('**/api/ontologies', route => route.fulfill({
    status: 200, contentType: 'application/json',
    body: JSON.stringify([{
      id: 'ontology-1', name: 'Canvas Matrix Ontology',
      namespace: 'https://example.org/tax#', description: '',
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
    status: 200, contentType: 'application/json', body: JSON.stringify(workflow),
  }));

  await page.goto('/');
  await expect(page.locator('.canvas-toolbar')).toContainText('Canvas Matrix Ontology');
  await expect(page.locator('.vue-flow__node-default')).toHaveCount(nodeCount);
  return {
    model: () => model,
    sourceLabel: '纳税人',
    targetLabel: nodeCount === 2 ? '增值税申报' : `扩展类${nodeCount - 2}`,
    targetUri: nodeCount === 2
      ? 'https://example.org/tax#VatReturn'
      : `https://example.org/tax#ExtraClass${nodeCount - 2}`,
  };
}

for (const nodeCount of [2, 3, 5, 8, 12, 20]) {
  test(`relationship dragging works with exactly ${nodeCount} classes after fit-view`, async ({ page }) => {
    test.setTimeout(90_000);
    const canvas = await openCanvasWithClassCount(page, nodeCount);
    const nodes = page.locator('.vue-flow__node-default');
    await expect(nodes).toHaveCount(nodeCount);

    // Check every node's four source and four target handles, then drag a
    // real connection from the first node to the last node.
    for (const node of await nodes.all()) {
      const sources = node.locator('.vue-flow__handle.source');
      const targets = node.locator('.vue-flow__handle.target');
      await expect(sources).toHaveCount(4);
      await expect(targets).toHaveCount(4);
      for (const handle of await node.locator('.vue-flow__handle.source, .vue-flow__handle.target').all()) {
        const box = await handle.boundingBox();
        expect(box, `handle should have a visible hit area at ${nodeCount} nodes`).not.toBeNull();
        expect(box!.width, `handle width at ${nodeCount} nodes`).toBeGreaterThan(0);
        expect(box!.height, `handle height at ${nodeCount} nodes`).toBeGreaterThan(0);
      }
    }

    const firstNode = nodes.filter({ hasText: canvas.sourceLabel }).first();
    const lastNode = nodes.filter({ hasText: canvas.targetLabel }).first();
    const source = firstNode.locator('.vue-flow__handle.source').first();
    const target = lastNode.locator('.vue-flow__handle.target').first();
    const sourceBox = await source.boundingBox();
    const targetBox = await target.boundingBox();
    expect(sourceBox).not.toBeNull();
    expect(targetBox).not.toBeNull();

    const sourcePoint = { x: sourceBox!.x + sourceBox!.width / 2, y: sourceBox!.y + sourceBox!.height / 2 };
    const targetPoint = { x: targetBox!.x + targetBox!.width / 2, y: targetBox!.y + targetBox!.height / 2 };
    const hitDiagnostics = await page.evaluate(({ sourcePoint, targetPoint }) => {
      const inspect = (point: { x: number; y: number }) => {
        const hit = document.elementFromPoint(point.x, point.y) as HTMLElement | null;
        const handle = hit?.closest('.vue-flow__handle') as HTMLElement | null;
        return {
          hitClass: hit?.getAttribute('class') ?? hit?.tagName ?? null,
          handleClass: handle?.getAttribute('class') ?? null,
          pointerEvents: handle ? getComputedStyle(handle).pointerEvents : null,
          rect: handle ? { width: handle.getBoundingClientRect().width, height: handle.getBoundingClientRect().height } : null,
        };
      };
      const pane = document.querySelector('.vue-flow__transformationpane') as HTMLElement | null;
      return { source: inspect(sourcePoint), target: inspect(targetPoint), transform: pane ? getComputedStyle(pane).transform : null };
    }, { sourcePoint, targetPoint });
    console.log(`connection hit diagnostics (${nodeCount} classes): ${JSON.stringify(hitDiagnostics)}`);
    expect(hitDiagnostics.source.handleClass, `source point should hit a connection handle at ${nodeCount} classes`).toContain('source');
    expect(hitDiagnostics.target.handleClass, `target point should hit a connection handle at ${nodeCount} classes`).toContain('target');
    await page.mouse.move(sourcePoint.x, sourcePoint.y);
    await page.mouse.down();
    await page.mouse.move(
      targetBox!.x + targetBox!.width / 2,
      targetBox!.y + targetBox!.height / 2,
      { steps: 16 },
    );
    await page.mouse.up();

    const dialog = page.locator('.el-dialog:visible').last();
    await expect(dialog, `relationship dialog should open with ${nodeCount} classes`).toBeVisible();
    await dialog.locator('input').first().fill(`连接测试-${nodeCount}`);
    await dialog.getByRole('button', { name: '保存关系' }).click();
    await expect(dialog).toBeHidden();

    await expect.poll(() => canvas.model().properties.length).toBe(1);
    expect(canvas.model().properties[0].kind).toBe('OBJECT');
    expect(canvas.model().properties[0].domainUri).toBe('https://example.org/tax#Taxpayer');
    expect(canvas.model().properties[0].rangeUri).toBe(canvas.targetUri);
  });
}
