import { test, expect } from '@playwright/test';
import { signIn, uniqueName } from './helpers';

test.describe('Ontology CRUD workflow', () => {
  test('creates an ontology, creates and removes a class, then deletes the test ontology', async ({ page }) => {
    test.skip(
      !process.env.OSTUDIO_TEST_USERNAME || !process.env.OSTUDIO_TEST_PASSWORD,
      'Authenticated CRUD E2E requires OSTUDIO_TEST_USERNAME and OSTUDIO_TEST_PASSWORD.'
    );
    await signIn(page);

    const ontologyName = uniqueName('E2E Ontology');
    const namespace = `https://example.org/e2e/${Date.now()}#`;
    const ontologyCreateResponse = page.waitForResponse(response =>
      response.url().includes('/api/ontologies') &&
      response.request().method() === 'POST' &&
      response.status() >= 200 && response.status() < 300
    );

    const createPanel = page.locator('.create-panel');
    await createPanel.locator('input').nth(0).fill(ontologyName);
    await createPanel.locator('input').nth(1).fill(namespace);
    await createPanel.getByRole('button', { name: /新建本体/ }).click();

    const createdResponse = await ontologyCreateResponse;
    const createdOntology = await createdResponse.json() as { id: string; name: string };
    expect(createdOntology.id).toBeTruthy();
    expect(createdOntology.name).toBe(ontologyName);
    await expect(page.locator('.canvas-toolbar')).toContainText(ontologyName);

    // Creating a class must send a model PUT; this catches inert modal buttons
    // and click handlers that never reach the backend.
    await page.getByRole('button', { name: /添加类/ }).click();
    const classDialog = page.locator('.el-dialog').filter({ hasText: '添加类' });
    await expect(classDialog).toBeVisible();
    const className = uniqueName('E2E Class');
    await classDialog.locator('input').nth(0).fill(className);

    const createClassResponse = page.waitForResponse(response =>
      response.url().includes(`/api/ontologies/${createdOntology.id}/model`) &&
      response.request().method() === 'PUT'
    );
    await classDialog.getByRole('button', { name: '创建' }).click();
    const classSave = await createClassResponse;
    expect(classSave.ok()).toBeTruthy();
    await expect(classDialog).toBeHidden();
    await expect(page.locator('.element-list')).toContainText(className);

    // A second Chinese-named class must get a distinct URI and persist.
    await page.getByRole('button', { name: /添加类/ }).click();
    const secondClassDialog = page.locator('.el-dialog').filter({ hasText: '添加类' });
    await expect(secondClassDialog).toBeVisible();
    const secondClassName = '设备';
    await secondClassDialog.locator('input').nth(0).fill(secondClassName);
    const secondClassSavePromise = page.waitForResponse(response =>
      response.url().includes(`/api/ontologies/${createdOntology.id}/model`) &&
      response.request().method() === 'PUT'
    );
    await secondClassDialog.getByRole('button', { name: '创建' }).click();
    const secondClassSave = await secondClassSavePromise;
    expect(secondClassSave.ok()).toBeTruthy();
    await expect(secondClassDialog).toBeHidden();
    await expect(page.locator('.element-list')).toContainText(secondClassName);

    // The custom class card must remain fully inside Vue Flow's outer node frame,
    // with matching padding on all four sides (regression for right-edge overflow).
    const classNodeFrame = page.locator('.vue-flow__node-default').filter({ hasText: secondClassName });
    const classNodeCard = classNodeFrame.locator('.concept-node');
    await expect(classNodeFrame).toBeVisible();
    await expect(classNodeCard).toBeVisible();
    const frameBox = await classNodeFrame.boundingBox();
    const cardBox = await classNodeCard.boundingBox();
    expect(frameBox).not.toBeNull();
    expect(cardBox).not.toBeNull();
    const leftPadding = cardBox!.x - frameBox!.x;
    const topPadding = cardBox!.y - frameBox!.y;
    const rightPadding = frameBox!.x + frameBox!.width - cardBox!.x - cardBox!.width;
    const bottomPadding = frameBox!.y + frameBox!.height - cardBox!.y - cardBox!.height;
    expect(leftPadding).toBeGreaterThanOrEqual(9);
    expect(topPadding).toBeGreaterThanOrEqual(9);
    expect(rightPadding).toBeGreaterThanOrEqual(9);
    expect(bottomPadding).toBeGreaterThanOrEqual(9);
    expect(Math.abs(leftPadding - rightPadding)).toBeLessThanOrEqual(1);
    expect(Math.abs(topPadding - bottomPadding)).toBeLessThanOrEqual(1);

    // Resize a class card and verify that its outer Vue Flow node follows it.
    const resizableFrame = page.locator('.vue-flow__node-default').filter({ hasText: className });
    await resizableFrame.click({ position: { x: 45, y: 35 } });
    const resizeHandles = resizableFrame.locator('.node-resize-handle');
    await expect(resizeHandles).toHaveCount(8);
    const beforeResize = await resizableFrame.boundingBox();
    expect(beforeResize).not.toBeNull();
    const resizeHandle = resizableFrame.locator('[data-resize-handle="se"]');
    const resizeBox = await resizeHandle.boundingBox();
    expect(resizeBox).not.toBeNull();
    await page.mouse.move(resizeBox!.x + resizeBox!.width / 2, resizeBox!.y + resizeBox!.height / 2);
    await page.mouse.down();
    await page.mouse.move(resizeBox!.x + resizeBox!.width / 2 + 70, resizeBox!.y + resizeBox!.height / 2 + 35, { steps: 5 });
    await page.mouse.up();
    const afterResize = await resizableFrame.boundingBox();
    expect(afterResize).not.toBeNull();
    expect(afterResize!.width).toBeGreaterThan(beforeResize!.width + 40);
    expect(afterResize!.height).toBeGreaterThan(beforeResize!.height + 15);

    // Layout dimensions must survive a browser reload. Compare the node's
    // CSS dimensions rather than screen pixels because fit-view may change zoom.
    const resizedCardWidth = await resizableFrame.locator('.concept-node').evaluate(el => (el as HTMLElement).style.width);
    await page.reload();
    const reloadedFrame = page.locator('.vue-flow__node-default').filter({ hasText: className });
    await expect(reloadedFrame).toBeVisible();
    await expect.poll(async () => reloadedFrame.locator('.concept-node').evaluate(el => (el as HTMLElement).style.width))
      .toBe(resizedCardWidth);
    await reloadedFrame.click({ position: { x: 45, y: 35 } });
    await expect(reloadedFrame.locator('.node-resize-handle')).toHaveCount(8);

    // Drag a relationship from the first class to the second, then rename it
    // by double-clicking the edge. Both operations must persist to the UOM model.
    const sourceNode = page.locator('.vue-flow__node-default').filter({ hasText: className });
    const targetNode = page.locator('.vue-flow__node-default').filter({ hasText: secondClassName });
    const sourceHandle = sourceNode.locator('.vue-flow__handle.source').first();
    const targetHandle = targetNode.locator('.vue-flow__handle.target').first();
    const sourceBox = await sourceHandle.boundingBox();
    const targetBox = await targetHandle.boundingBox();
    expect(sourceBox).not.toBeNull();
    expect(targetBox).not.toBeNull();
    await page.mouse.move(sourceBox!.x + sourceBox!.width / 2, sourceBox!.y + sourceBox!.height / 2);
    await page.mouse.down();
    await page.mouse.move(targetBox!.x + targetBox!.width / 2, targetBox!.y + targetBox!.height / 2, { steps: 12 });
    await page.mouse.up();
    const createRelationDialog = page.locator('.el-dialog:visible').last();
    await expect(createRelationDialog).toBeVisible();
    await expect(createRelationDialog.locator('input').first()).toHaveValue(/.+/);
    await createRelationDialog.locator('input').first().fill('具有申报');
    const relationCreate = page.waitForResponse(response =>
      response.url().includes(`/api/ontologies/${createdOntology.id}/model`) &&
      response.request().method() === 'PUT'
    );
    await createRelationDialog.getByRole('button', { name: '保存关系' }).click();
    expect((await relationCreate).ok()).toBeTruthy();
    await expect(createRelationDialog).toBeHidden();
    await expect(page.getByRole('group').filter({ hasText: '具有申报' })).toBeVisible();

    // Selecting either endpoint class must show its associated object property.
    const relationRow = page.locator('.element-list .element-row').filter({ hasText: '具有申报' });
    await page.locator('.element-list .element-row').filter({ hasText: className }).click();
    await expect(relationRow).toBeVisible();
    await page.locator('.element-list .element-row').filter({ hasText: secondClassName }).click();
    await expect(relationRow).toBeVisible();

    await page.locator('.vue-flow__edge-path').first().dblclick();
    const editRelationDialog = page.locator('.el-dialog:visible').last();
    await expect(editRelationDialog).toBeVisible();
    await editRelationDialog.locator('input').first().fill('申报');
    const relationRename = page.waitForResponse(response =>
      response.url().includes(`/api/ontologies/${createdOntology.id}/model`) &&
      response.request().method() === 'PUT'
    );
    await editRelationDialog.getByRole('button', { name: '保存关系' }).click();
    expect((await relationRename).ok()).toBeTruthy();
    await expect(editRelationDialog).toBeHidden();
    await expect(page.getByRole('group').filter({ hasText: '申报' })).toBeVisible();

    // Verify persistence by reloading the ontology model from the API.
    const modelResponse = await page.request.get(
      `/api/ontologies/${createdOntology.id}/model`,
      { headers: { Authorization: 'Basic ' + Buffer.from(
        `${process.env.OSTUDIO_TEST_USERNAME}:${process.env.OSTUDIO_TEST_PASSWORD}`
      ).toString('base64') } }
    );
    expect(modelResponse.ok()).toBeTruthy();
    const model = await modelResponse.json() as {
      classes: Array<{ label: string; uri: string }>;
      properties: Array<{ label: string; kind: string; domainUri: string; rangeUri: string }>;
    };
    expect(model.classes.some(item => item.label === className)).toBeTruthy();
    const persistedSource = model.classes.find(item => item.label === className);
    const persistedTarget = model.classes.find(item => item.label === secondClassName);
    expect(persistedSource).toBeTruthy();
    expect(persistedTarget).toBeTruthy();
    expect(model.properties.some(item => item.label === '申报' && item.kind === 'OBJECT' &&
      item.domainUri === persistedSource!.uri && item.rangeUri === persistedTarget!.uri)).toBeTruthy();

    // Select the class and remove it through the inspector.
    await page.locator('.element-row').filter({ hasText: className }).click();
    const deleteClassResponse = page.waitForResponse(response =>
      response.url().includes(`/api/ontologies/${createdOntology.id}/model`) &&
      response.request().method() === 'PUT'
    );
    await page.getByRole('button', { name: '删除类' }).click();
    const deleteSave = await deleteClassResponse;
    expect(deleteSave.ok()).toBeTruthy();
    await expect(page.locator('.element-list')).not.toContainText(className);

    // Ontology deletion is admin-only and protected by a browser confirmation.
    const deleteOntologyButton = page.getByRole('button', { name: '删除本体' });
    await expect(deleteOntologyButton).toBeVisible();
    page.once('dialog', dialog => dialog.accept());
    const deleteOntologyResponse = page.waitForResponse(response =>
      response.url().includes(`/api/ontologies/${createdOntology.id}`) &&
      response.request().method() === 'DELETE'
    );
    await deleteOntologyButton.click();
    const deleted = await deleteOntologyResponse;
    expect(deleted.ok()).toBeTruthy();
    await expect(page.locator('.create-panel')).toBeVisible();
    await expect(page.locator('.canvas-toolbar')).not.toContainText(ontologyName);
  });
});
