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

    // Resize the selected outer frame. The inner semantic card must follow
    // the frame without losing its centered, equal padding.
    const initialFrameBox = await classNodeFrame.boundingBox();
    expect(initialFrameBox).not.toBeNull();
    const resizeHandle = classNodeFrame.locator('.vue-flow__resize-control.handle.bottom.right');
    await expect(resizeHandle).toBeVisible();
    const resizeHandleBox = await resizeHandle.boundingBox();
    expect(resizeHandleBox).not.toBeNull();
    await page.mouse.move(resizeHandleBox!.x + resizeHandleBox!.width / 2, resizeHandleBox!.y + resizeHandleBox!.height / 2);
    await page.mouse.down();
    await page.mouse.move(resizeHandleBox!.x + resizeHandleBox!.width / 2 + 70, resizeHandleBox!.y + resizeHandleBox!.height / 2 + 45, { steps: 8 });
    await page.mouse.up();
    await expect.poll(async () => (await classNodeFrame.boundingBox())?.width ?? 0).toBeGreaterThan(initialFrameBox!.width + 30);
    const resizedFrameBox = await classNodeFrame.boundingBox();
    const resizedCardBox = await classNodeCard.boundingBox();
    expect(resizedFrameBox).not.toBeNull();
    expect(resizedCardBox).not.toBeNull();
    const resizedLeft = resizedCardBox!.x - resizedFrameBox!.x;
    const resizedTop = resizedCardBox!.y - resizedFrameBox!.y;
    const resizedRight = resizedFrameBox!.x + resizedFrameBox!.width - resizedCardBox!.x - resizedCardBox!.width;
    const resizedBottom = resizedFrameBox!.y + resizedFrameBox!.height - resizedCardBox!.y - resizedCardBox!.height;
    expect(resizedLeft).toBeGreaterThanOrEqual(9);
    expect(resizedTop).toBeGreaterThanOrEqual(9);
    expect(resizedRight).toBeGreaterThanOrEqual(9);
    expect(resizedBottom).toBeGreaterThanOrEqual(9);
    expect(Math.abs(resizedLeft - resizedRight)).toBeLessThanOrEqual(1);
    expect(Math.abs(resizedTop - resizedBottom)).toBeLessThanOrEqual(1);

    // Drag from the source handle of one class to the target handle of another
    // class to create a persisted object-property relationship.
    const sourceNode = page.locator('.vue-flow__node-default').filter({ hasText: className });
    const targetNode = page.locator('.vue-flow__node-default').filter({ hasText: secondClassName });
    const sourceHandle = sourceNode.locator('.vue-flow__handle-right.source');
    const targetHandle = targetNode.locator('.vue-flow__handle-left.target');
    await expect(sourceHandle).toBeVisible();
    await expect(targetHandle).toBeVisible();
    const relationSavePromise = page.waitForResponse(response =>
      response.url().includes(`/api/ontologies/${createdOntology.id}/model`) &&
      response.request().method() === 'PUT'
    );
    await sourceHandle.dragTo(targetHandle);
    const relationSave = await relationSavePromise;
    expect(relationSave.ok()).toBeTruthy();
    await expect(page.locator('.vue-flow__edge')).toHaveCount(1);

    // Double-click the relationship line and rename it in the editor.
    await page.locator('.vue-flow__edge-path').first().dblclick();
    const relationDialog = page.locator('.el-dialog').filter({ hasText: '编辑关系' });
    await expect(relationDialog).toBeVisible();
    const relationName = '纳税人具有申报';
    await relationDialog.locator('input').first().fill(relationName);
    const renameSavePromise = page.waitForResponse(response =>
      response.url().includes(`/api/ontologies/${createdOntology.id}/model`) &&
      response.request().method() === 'PUT'
    );
    await relationDialog.getByRole('button', { name: '保存' }).click();
    const renameSave = await renameSavePromise;
    expect(renameSave.ok()).toBeTruthy();
    await expect(relationDialog).toBeHidden();
    await expect(page.locator('.edge-label')).toContainText(relationName);

    // Verify persistence by reloading the ontology model from the API.
    const modelResponse = await page.request.get(
      `/api/ontologies/${createdOntology.id}/model`,
      { headers: { Authorization: 'Basic ' + Buffer.from(
        `${process.env.OSTUDIO_TEST_USERNAME}:${process.env.OSTUDIO_TEST_PASSWORD}`
      ).toString('base64') } }
    );
    expect(modelResponse.ok()).toBeTruthy();
    const model = await modelResponse.json() as {
      classes: Array<{ id: string; label: string }>;
      properties: Array<{ label: string }>;
    };
    expect(model.classes.some(item => item.label === className)).toBeTruthy();
    expect(model.properties.some(item => item.label === relationName)).toBeTruthy();
    const savedCanvasLayout = await page.evaluate(
      key => localStorage.getItem(key),
      `ostudio-canvas-layout:${createdOntology.id}`
    );
    expect(savedCanvasLayout).toBeTruthy();
    const parsedCanvasLayout = JSON.parse(savedCanvasLayout!) as Record<string, { width?: number; height?: number }>;
    const resizedClass = model.classes.find(item => item.label === secondClassName);
    expect(resizedClass).toBeTruthy();
    expect(parsedCanvasLayout[resizedClass!.id]?.width).toBeGreaterThan(initialFrameBox!.width + 30);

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
