<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { messages, type Locale } from './i18n'
import { VueFlow, MarkerType, Handle, Position, useVueFlow, type Node, type Edge } from '@vue-flow/core'
import type { Connection, NodeMouseEvent } from '@vue-flow/core'

type AdminUser = { username: string; role: string; enabled: boolean }
type AuditEvent = { id: string; ontologyId: string; actor: string; eventType: string; details: string; occurredAt: string }
type OntologyDefinition = { id: string; name: string; namespace: string; description?: string }
type OntologyClass = { id: string; uri: string; label: string; comment: string; superClassUri: string | null; definition: string; synonyms: string[]; scope: string; examples: string[] }
type OntologyProperty = { id: string; uri: string; label: string; comment: string; kind: 'DATATYPE' | 'OBJECT'; domainUri: string; rangeUri: string; characteristics: string[]; inverseOfUri: string | null; definition: string; synonyms: string[]; scope: string; examples: string[] }
type ConstraintKind = 'REQUIRED' | 'MIN_COUNT' | 'MAX_COUNT' | 'DATATYPE' | 'CLASS' | 'PATTERN' | 'MIN_LENGTH' | 'MAX_LENGTH' | 'MIN_INCLUSIVE' | 'MAX_INCLUSIVE'
type OntologyConstraint = { id: string; uri: string; label: string; definition: string; targetClassUri: string; targetPropertyUri: string; kind: ConstraintKind; severity: 'INFO' | 'WARNING' | 'VIOLATION'; parameters: Record<string, string>; message: string; examples: string[] }
type OntologyModel = { classes: OntologyClass[]; properties: OntologyProperty[]; constraints: OntologyConstraint[] }
type OntologyWorkflowStatus = { ontologyId: string; status: 'DRAFT' | 'IN_REVIEW' | 'APPROVED' | 'REJECTED'; reviewComment: string | null; submittedAt: string | null; reviewedAt: string | null }
type ReviewQueueItem = { ontology: OntologyDefinition; workflow: OntologyWorkflowStatus }
type OntologyVersionSummary = { id: string; ontologyId: string; versionNumber: number; label: string; createdAt: string }
type OntologyVersionSnapshot = { version: OntologyVersionSummary; model: OntologyModel; dependencyManifestJson?: string }
type OntologyDependency = { id: string; sourceOntologyId: string; targetOntologyId: string; targetOntologyName: string; targetNamespace: string; dependencyType: 'IMPORT' | 'EXTEND'; lockedVersionId: string | null; lockedVersionNumber: number | null; namespacePrefix: string | null }
type OntologyDependencyGraph = { nodes: { id: string; name: string; namespace: string }[]; edges: { sourceOntologyId: string; targetOntologyId: string; dependencyType: 'IMPORT' | 'EXTEND'; lockedVersionId: string | null; lockedVersionNumber: number | null }[] }
type VersionChange<T> = { type: 'ADDED' | 'REMOVED' | 'MODIFIED'; before: T | null; after: T | null }
type OntologyVersionComparison = { fromVersion: OntologyVersionSummary; toVersion: OntologyVersionSummary; classChanges: VersionChange<OntologyClass>[]; propertyChanges: VersionChange<OntologyProperty>[]; constraintChanges: VersionChange<OntologyConstraint>[] }
type ReasonedStatement = { subject: string; predicate: string; object: string; objectType: string; datatype: string | null; language: string | null }
type ReasoningResult = { assertedStatementCount: number; inferredStatementCount: number; statements: ReasonedStatement[] }

const locale = ref<Locale>('zh-CN')
const t = (key: string) => messages[locale.value][key] ?? key
const setLocale = (value: Locale) => { locale.value = value; localStorage.setItem('ostudio-locale', value) }
const ontologies = ref<OntologyDefinition[]>([])
const activeOntologyId = ref('')
const ontologyName = ref('Manufacturing Ontology')
const namespace = ref('https://example.org/manufacturing#')
const model = ref<OntologyModel>({ classes: [], properties: [], constraints: [] })
const apiStatus = ref('connecting')
const authToken = ref(sessionStorage.getItem('ostudio-auth'))
const currentUser = ref('')
const currentRole = ref('')
const loginDialog = ref(false)
const loginUsername = ref('')
const loginPassword = ref('')
const authError = ref('')
const workflow = ref<OntologyWorkflowStatus>({ ontologyId: '', status: 'DRAFT', reviewComment: null, submittedAt: null, reviewedAt: null })
const busy = ref(false)
const errorMessage = ref('')
const selected = ref<{ type: 'class' | 'property'; id: string } | null>(null)
const dialog = ref<'class' | 'property' | null>(null)
const dialogVisible = ref(false)
const relationDialogVisible = ref(false)
type RelationDraft = { mode: 'create' | 'edit'; propertyId: string; sourceUri: string; targetUri: string; label: string }
const draftRelation = ref<RelationDraft>({ mode: 'create', propertyId: '', sourceUri: '', targetUri: '', label: '' })
const validationDialog = ref(false)
const constraintDialog = ref(false)
const draftConstraint = ref({ label: '', localName: '', kind: 'REQUIRED' as ConstraintKind, severity: 'VIOLATION' as 'INFO' | 'WARNING' | 'VIOLATION', parameter: '', message: '' })
const shapesTurtle = ref('')
const dataTurtle = ref('')
const validationResult = ref<{ conforms: boolean; reportTurtle: string } | null>(null)
const reasoningDialog = ref(false)
const reasoningDataTurtle = ref('')
const reasoningResult = ref<ReasoningResult | null>(null)
const versionDialog = ref(false)
const dependencyDialog = ref(false)
const semanticViewDialog = ref(false)
const semanticViewTurtle = ref('')
const semanticViewLoading = ref(false)
const dependencyItems = ref<OntologyDependency[]>([])
const dependencyGraph = ref<OntologyDependencyGraph | null>(null)
const dependencyTargetId = ref('')
const dependencyType = ref<'IMPORT' | 'EXTEND'>('IMPORT')
const dependencyVersionId = ref('')
const dependencyPrefix = ref('')
const dependencyTargetVersions = ref<OntologyVersionSummary[]>([])
const auditDialog = ref(false)
const auditEvents = ref<AuditEvent[]>([])
const reviewQueueDialog = ref(false)
const reviewQueue = ref<ReviewQueueItem[]>([])
const reviewDialog = ref(false)
const reviewTarget = ref<ReviewQueueItem | null>(null)
const reviewDecision = ref<'APPROVED' | 'REJECTED'>('APPROVED')
const reviewComment = ref('')
const adminDialog = ref(false)
const adminUsers = ref<AdminUser[]>([])
const adminNewUser = ref({ username: '', password: '', role: 'MODELER' })
const versionLabel = ref('')
const versions = ref<OntologyVersionSummary[]>([])
const selectedVersion = ref<OntologyVersionSnapshot | null>(null)
const compareFromId = ref('')
const compareToId = ref('')
const comparison = ref<OntologyVersionComparison | null>(null)
const draftClass = ref({ label: '', comment: '', localName: '', superClassUri: '' })
const draftProperty = ref({ label: '', comment: '', localName: '', kind: 'OBJECT' as 'DATATYPE' | 'OBJECT', domainUri: '', rangeUri: '' })

const selectedClass = computed(() => selected.value?.type === 'class' ? model.value.classes.find(c => c.id === selected.value?.id) ?? null : null)
const selectedProperty = computed(() => selected.value?.type === 'property' ? model.value.properties.find(p => p.id === selected.value?.id) ?? null : null)
const visibleProperties = computed(() => selectedClass.value
  ? model.value.properties.filter(property => property.domainUri === selectedClass.value?.uri || (property.kind === 'OBJECT' && property.rangeUri === selectedClass.value?.uri))
  : model.value.properties)
const superClassCandidates = computed(() => model.value.classes.filter(c => c.id !== selected.value?.id))
const inversePropertyCandidates = computed(() => selectedProperty.value
  ? model.value.properties.filter(item => item.kind === 'OBJECT' && item.id !== selectedProperty.value?.id)
  : [])
const selectedPropertyConstraints = computed(() => selectedProperty.value
  ? model.value.constraints.filter(item => item.targetPropertyUri === selectedProperty.value?.uri)
  : [])
const availableConstraintKinds = computed<ConstraintKind[]>(() => {
  const common: ConstraintKind[] = ['REQUIRED', 'MIN_COUNT', 'MAX_COUNT', 'PATTERN', 'MIN_LENGTH', 'MAX_LENGTH', 'MIN_INCLUSIVE', 'MAX_INCLUSIVE']
  if (selectedProperty.value?.kind === 'OBJECT') common.push('CLASS')
  if (selectedProperty.value?.kind === 'DATATYPE') common.push('DATATYPE')
  return common
})
type CanvasPosition = { x: number; y: number }
const canvasPositions = ref<Record<string, CanvasPosition>>({})
type CanvasSize = { width: number; height: number }
const canvasSizes = ref<Record<string, CanvasSize>>({})
const resizeHandles = ['nw', 'n', 'ne', 'e', 'se', 's', 'sw', 'w'] as const
type CanvasResizeHandle = typeof resizeHandles[number]
const resizingNode = ref<{ id: string; startX: number; startY: number; width: number; height: number; position: CanvasPosition; handle: CanvasResizeHandle; zoom: number } | null>(null)
const { fitView, getViewport } = useVueFlow()
const canvasStorageKey = (ontologyId: string) => `ostudio-canvas-layout:${ontologyId}`
function loadCanvasLayout(ontologyId: string) {
  try {
    const stored = localStorage.getItem(canvasStorageKey(ontologyId))
    const layout = stored ? JSON.parse(stored) as { positions?: Record<string, CanvasPosition>; sizes?: Record<string, CanvasSize> } : {}
    canvasPositions.value = layout.positions ?? (stored ? JSON.parse(stored) as Record<string, CanvasPosition> : {})
    canvasSizes.value = layout.sizes ?? {}
  } catch {
    canvasPositions.value = {}
  }
}
function saveCanvasLayout() {
  if (!activeOntologyId.value) return
  localStorage.setItem(canvasStorageKey(activeOntologyId.value), JSON.stringify({ positions: canvasPositions.value, sizes: canvasSizes.value }))
}
function beginNodeResize(event: PointerEvent, nodeId: string, width: number, height: number, handle: CanvasResizeHandle) {
  event.preventDefault()
  event.stopPropagation()
  const node = nodes.value.find(item => item.id === nodeId)
  const position = canvasPositions.value[nodeId] ?? node?.position ?? { x: 0, y: 0 }
  const zoom = getViewport().zoom || 1
  resizingNode.value = { id: nodeId, startX: event.clientX, startY: event.clientY, width, height, position, handle, zoom }
  window.addEventListener('pointermove', onNodeResizeMove)
  window.addEventListener('pointerup', endNodeResize, { once: true })
  window.addEventListener('pointercancel', endNodeResize, { once: true })
}
function onNodeResizeMove(event: PointerEvent) {
  const active = resizingNode.value
  if (!active) return
  const deltaX = (event.clientX - active.startX) / active.zoom
  const deltaY = (event.clientY - active.startY) / active.zoom
  const growsWest = active.handle.includes('w')
  const growsEast = active.handle.includes('e')
  const growsNorth = active.handle.includes('n')
  const growsSouth = active.handle.includes('s')
  const width = Math.max(180, Math.min(520, active.width + (growsWest ? -deltaX : growsEast ? deltaX : 0)))
  const height = Math.max(76, Math.min(320, active.height + (growsNorth ? -deltaY : growsSouth ? deltaY : 0)))
  const x = active.position.x + (growsWest ? active.width - width : 0)
  const y = active.position.y + (growsNorth ? active.height - height : 0)
  canvasSizes.value = { ...canvasSizes.value, [active.id]: { width, height } }
  canvasPositions.value = { ...canvasPositions.value, [active.id]: { x, y } }
}
function endNodeResize() {
  window.removeEventListener('pointermove', onNodeResizeMove)
  window.removeEventListener('pointerup', endNodeResize)
  window.removeEventListener('pointercancel', endNodeResize)
  resizingNode.value = null
  saveCanvasLayout()
}
function onNodeDragStop(event: { node: Node }) {
  canvasPositions.value = {
    ...canvasPositions.value,
    [event.node.id]: { x: event.node.position.x, y: event.node.position.y }
  }
  saveCanvasLayout()
}
const nodes = computed<Node[]>(() => {
  // Keep larger ontologies wider instead of stacking them into a very tall
  // three-column graph. This preserves a usable fit-view zoom and physical
  // connection-handle hit area as the class count grows.
  const columns = Math.min(5, Math.max(3, Math.ceil(Math.sqrt(model.value.classes.length))))
  return model.value.classes.map((c, i) => ({
  id: c.id, type: 'default',
  position: canvasPositions.value[c.id] ?? { x: 90 + (i % columns) * 270, y: 90 + Math.floor(i / columns) * 190 },
  style: { width: `${(canvasSizes.value[c.id]?.width ?? 220) + 20}px`, height: `${(canvasSizes.value[c.id]?.height ?? 92) + 20}px` },
  data: { label: c.label, uri: c.uri, width: canvasSizes.value[c.id]?.width ?? 220, height: canvasSizes.value[c.id]?.height ?? 92, selected: selected.value?.type === 'class' && selected.value.id === c.id }
  }))
})
const edges = computed<Edge[]>(() => {
  const objectEdges: Edge[] = model.value.properties.filter(p => p.kind === 'OBJECT').map(p => ({
    id: p.id,
    source: model.value.classes.find(c => c.uri === p.domainUri)?.id ?? '',
    target: model.value.classes.find(c => c.uri === p.rangeUri)?.id ?? '',
    label: p.label, type: 'smoothstep', animated: false,
    // Keep the arrowhead large enough to remain visually distinct at the target handle.
    markerEnd: { type: MarkerType.ArrowClosed, color: '#6687ad', width: 22, height: 22, markerUnits: 'userSpaceOnUse' },
    zIndex: 10,
    style: { stroke: '#6687ad', strokeWidth: 1.8 },
    labelStyle: { fill: '#53677f', fontSize: '11px', fontWeight: 600 },
    labelBgStyle: { fill: '#ffffff', fillOpacity: 0.9 }
  })).filter(e => e.source && e.target)
  const hierarchyEdges: Edge[] = model.value.classes.filter(c => c.superClassUri).map(c => ({
    id: `subclass:${c.id}`,
    source: model.value.classes.find(parent => parent.uri === c.superClassUri)?.id ?? '',
    target: c.id,
    label: 'subClassOf', type: 'smoothstep', animated: false,
    markerEnd: { type: MarkerType.ArrowClosed, color: '#9a86b8', width: 16, height: 16 },
    style: { stroke: '#9a86b8', strokeWidth: 1.6, strokeDasharray: '5 4' },
    labelStyle: { fill: '#806b9e', fontSize: '10px', fontWeight: 600 },
    labelBgStyle: { fill: '#f7f4fb', fillOpacity: 0.95 }
  })).filter(e => e.source && e.target)
  return [...objectEdges, ...hierarchyEdges]
})

function localName(uri: string) { return uri.split(/[\/#]/).filter(Boolean).pop() ?? '' }
function makeUri(name: string) {
  // Encode Unicode local names instead of stripping non-ASCII characters.
  // Otherwise distinct Chinese labels (for example 管道 and 设备) both
  // collapse to an empty local name and collide on the namespace URI.
  const local = name.trim().replace(/\\s+/g, '_')
  return namespace.value + encodeURIComponent(local)
}
function newId() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') return crypto.randomUUID()
  const bytes = new Uint8Array(16)
  if (typeof crypto !== 'undefined' && typeof crypto.getRandomValues === 'function') crypto.getRandomValues(bytes)
  else for (let i = 0; i < bytes.length; i++) bytes[i] = Math.floor(Math.random() * 256)
  bytes[6] = (bytes[6] & 0x0f) | 0x40
  bytes[8] = (bytes[8] & 0x3f) | 0x80
  const hex = Array.from(bytes, value => value.toString(16).padStart(2, '0')).join('')
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`
}
function setError(message: string) { errorMessage.value = message; apiStatus.value = 'requestFailed' }

function authHeaders(headers?: HeadersInit): Headers {
  const result = new Headers(headers)
  if (authToken.value) result.set('Authorization', 'Basic ' + authToken.value)
  return result
}
async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(path, { ...init, headers: authHeaders(init?.headers) })
  if (!response.ok) throw new Error((await response.text()) || response.statusText)
  return response.json() as Promise<T>
}
async function authenticate() {
  authError.value = ''
  const token = btoa(loginUsername.value + ':' + loginPassword.value)
  try {
    const response = await fetch('/api/auth/me', { headers: { Authorization: 'Basic ' + token } })
    if (!response.ok) { authError.value = t('loginFailed'); return }
    const user = await response.json() as { username: string; role: string }
    authToken.value = token
    sessionStorage.setItem('ostudio-auth', token)
    currentUser.value = user.username
    currentRole.value = user.role
    loginPassword.value = ''
    loginDialog.value = false
    await loadOntologies()
  } catch { authError.value = t('loginFailed') }
}
async function verifySession() {
  if (!authToken.value) { loginDialog.value = true; return }
  try {
    const user = await request<{ username: string; role: string }>('/api/auth/me')
    currentUser.value = user.username; currentRole.value = user.role
    await loadOntologies()
  } catch {
    authToken.value = ''; sessionStorage.removeItem('ostudio-auth'); loginDialog.value = true
  }
}
function logout() {
  authToken.value = ''; currentUser.value = ''; currentRole.value = ''
  sessionStorage.removeItem('ostudio-auth'); window.location.reload()
}
async function loadOntologies() {
  try {
    ontologies.value = await request<OntologyDefinition[]>('/api/ontologies')
    apiStatus.value = 'connected'
    if (ontologies.value.length) await openOntology(ontologies.value[0].id)
  } catch (e) { setError(e instanceof Error ? e.message : 'backendUnavailable') }
}
async function createOntology() {
  busy.value = true; errorMessage.value = ''
  try {
    const created = await request<OntologyDefinition>('/api/ontologies', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ name: ontologyName.value, namespace: namespace.value, description: '' }) })
    ontologies.value.unshift(created)
    await openOntology(created.id)
  } catch (e) { setError(e instanceof Error ? e.message : 'createOntologyFailed') }
  finally { busy.value = false }
}
async function deleteOntology() {
  const id = activeOntologyId.value
  if (!id || currentRole.value !== 'ADMIN') return
  if (!window.confirm(t('deleteOntologyConfirm') + '\n' + ontologyName.value)) return
  busy.value = true
  try {
    await request<{ deleted: boolean }>('/api/ontologies/' + id, { method: 'DELETE' })
    localStorage.removeItem(canvasStorageKey(id))
    ontologies.value = ontologies.value.filter(item => item.id !== id)
    activeOntologyId.value = ''
    selected.value = null
    model.value = { classes: [], properties: [], constraints: [] }
    workflow.value = { ontologyId: '', status: 'DRAFT', reviewComment: null, submittedAt: null, reviewedAt: null }
    if (ontologies.value.length) await openOntology(ontologies.value[0].id)
    else { ontologyName.value = ''; namespace.value = 'https://example.org/'; canvasPositions.value = {} }
    apiStatus.value = 'saved'
  } catch (e) { setError(e instanceof Error ? e.message : t('deleteOntologyFailed')) }
  finally { busy.value = false }
}
async function openOntology(id: string) {
  activeOntologyId.value = id
  loadCanvasLayout(id)
  const ontology = ontologies.value.find(o => o.id === id)
  if (ontology) { ontologyName.value = ontology.name; namespace.value = ontology.namespace }
  try { model.value = await request<OntologyModel>(`/api/ontologies/${id}/model`); workflow.value = await request<OntologyWorkflowStatus>(`/api/ontologies/${id}/workflow`); selected.value = null; apiStatus.value = 'connected' }
  catch (e) { setError(e instanceof Error ? e.message : 'loadModelFailed') }
}
async function saveModel(): Promise<boolean> {
  if (!activeOntologyId.value) return false
  model.value.constraints = model.value.constraints
    .filter(constraint => model.value.properties.some(property => property.uri === constraint.targetPropertyUri))
    .map(constraint => {
      const property = model.value.properties.find(item => item.uri === constraint.targetPropertyUri)!
      return { ...constraint, targetClassUri: property.domainUri }
    })
  busy.value = true; errorMessage.value = ''
  try {
    model.value = await request<OntologyModel>(`/api/ontologies/${activeOntologyId.value}/model`, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(model.value) })
    workflow.value = await request<OntologyWorkflowStatus>(`/api/ontologies/${activeOntologyId.value}/workflow`)
    apiStatus.value = 'saved'
    return true
  } catch (e) { setError(e instanceof Error ? e.message : 'saveModelFailed'); return false }
  finally { busy.value = false }
}
function parseList(value: string | number): string[] { return String(value).split(',').map(item => item.trim()).filter(Boolean) }
function updateSelectedClassSynonyms(value: string | number) { if (selectedClass.value) selectedClass.value.synonyms = parseList(value) }
function updateSelectedClassExamples(value: string | number) { if (selectedClass.value) selectedClass.value.examples = parseList(value) }
function updateSelectedPropertySynonyms(value: string | number) { if (selectedProperty.value) selectedProperty.value.synonyms = parseList(value) }
function updateSelectedPropertyExamples(value: string | number) { if (selectedProperty.value) selectedProperty.value.examples = parseList(value) }
function openConstraintDialog() {
  if (!selectedProperty.value) return
  draftConstraint.value = { label: '', localName: '', kind: 'REQUIRED', severity: 'VIOLATION', parameter: '', message: '' }
  constraintDialog.value = true
}
async function addConstraint() {
  const property = selectedProperty.value
  const local = draftConstraint.value.localName.trim() || draftConstraint.value.label.trim().replace(/\s+/g, '')
  if (!property || !draftConstraint.value.label.trim() || !local) return
  const uri = makeUri(local)
  if (model.value.constraints.some(item => item.uri === uri)) { setError(t('constraintUriExists')); return }
  const kind = draftConstraint.value.kind
  const parameterKey = kind === 'DATATYPE' ? 'datatypeUri' : kind === 'CLASS' ? 'classUri' : kind === 'PATTERN' ? 'pattern' : 'value'
  const parameters: Record<string, string> = kind === 'REQUIRED' ? {} : { [parameterKey]: draftConstraint.value.parameter.trim() }
  const item: OntologyConstraint = { id: newId(), uri, label: draftConstraint.value.label.trim(), definition: '', targetClassUri: property.domainUri, targetPropertyUri: property.uri, kind, severity: draftConstraint.value.severity, parameters, message: draftConstraint.value.message.trim(), examples: [] }
  model.value.constraints.push(item)
  if (await saveModel()) constraintDialog.value = false
  else model.value.constraints = model.value.constraints.filter(value => value.id !== item.id)
}
async function removeConstraint(id: string) {
  const previous = model.value.constraints
  model.value.constraints = previous.filter(item => item.id !== id)
  if (!await saveModel()) model.value.constraints = previous
}
function openClassDialog() { draftClass.value = { label: '', comment: '', localName: '', superClassUri: '' }; dialog.value = 'class'; dialogVisible.value = true }
async function addClass() {
  const label = draftClass.value.label.trim()
  const local = draftClass.value.localName.trim() || label.replace(/\s+/g, '')
  if (!label || !local) { setError(`${t('classLabel')} is required`); return }
  const uri = makeUri(local)
  if (model.value.classes.some(c => c.uri === uri)) { setError(t('classUriExists')); return }
  const previousClasses = model.value.classes
  const previousSelected = selected.value
  const item: OntologyClass = { id: newId(), uri, label, comment: draftClass.value.comment, superClassUri: draftClass.value.superClassUri || null, definition: '', synonyms: [], scope: '', examples: [] }
  model.value = { ...model.value, classes: [...previousClasses, item] }
  selected.value = { type: 'class', id: item.id }
  if (await saveModel()) {
    dialogVisible.value = false
    dialog.value = null
    await nextTick()
    await fitView({ padding: 0.2, duration: 300 })
  } else { model.value = { ...model.value, classes: previousClasses }; selected.value = previousSelected }
}
function openPropertyDialog() {
  if (model.value.classes.length < 1) { setError(t('createClassFirst')); return }
  draftProperty.value = { label: '', comment: '', localName: '', kind: 'OBJECT', domainUri: model.value.classes[0].uri, rangeUri: model.value.classes[Math.min(1, model.value.classes.length - 1)].uri }
  dialog.value = 'property'
  dialogVisible.value = true
}
async function addProperty() {
  const local = draftProperty.value.localName.trim() || draftProperty.value.label.trim().replace(/\s+/g, '')
  if (!draftProperty.value.label.trim() || !local || !draftProperty.value.domainUri || !draftProperty.value.rangeUri) { setError('Please complete all required property fields'); return }
  if (draftProperty.value.kind === 'OBJECT' && draftProperty.value.domainUri === draftProperty.value.rangeUri) { setError(t('differentDomainRange')); return }
  const uri = makeUri(local)
  if (model.value.properties.some(p => p.uri === uri)) { setError(t('propertyUriExists')); return }
  const item: OntologyProperty = { id: newId(), uri, label: draftProperty.value.label.trim(), comment: draftProperty.value.comment, kind: draftProperty.value.kind, domainUri: draftProperty.value.domainUri, rangeUri: draftProperty.value.rangeUri, characteristics: [], inverseOfUri: null, definition: '', synonyms: [], scope: '', examples: [] }
  const previousProperties = model.value.properties
  const previousSelected = selected.value
  model.value = { ...model.value, properties: [...previousProperties, item] }
  selected.value = { type: 'property', id: item.id }
  if (await saveModel()) { dialogVisible.value = false; dialog.value = null }
  else { model.value = { ...model.value, properties: previousProperties }; selected.value = previousSelected }
}
function selectNode(event: NodeMouseEvent) { selected.value = { type: 'class', id: event.node.id } }
function selectEdge(event: { edge: Edge }) {
  if (event.edge.id.startsWith('subclass:')) {
    selected.value = { type: 'class', id: event.edge.target }
    return
  }
  selected.value = { type: 'property', id: event.edge.id }
}
function isSubclassOf(classUri: string, ancestorUri: string): boolean {
  let current = model.value.classes.find(item => item.uri === classUri)
  const visited = new Set<string>()
  while (current?.superClassUri && !visited.has(current.uri)) {
    if (current.superClassUri === ancestorUri) return true
    visited.add(current.uri)
    current = model.value.classes.find(item => item.uri === current?.superClassUri)
  }
  return false
}
function setSuperClass(uri: string) {
  if (!selectedClass.value) return
  if (uri && (uri === selectedClass.value.uri || isSubclassOf(uri, selectedClass.value.uri))) {
    setError(t('inheritanceCycle'))
    return
  }
  selectedClass.value.superClassUri = uri || null
}
function applyHierarchicalLayout() {
  const classes = model.value.classes
  if (!classes.length) return
  const byUri = new Map(classes.map(item => [item.uri, item]))
  const depthCache = new Map<string, number>()
  const depthOf = (item: OntologyClass, visiting = new Set<string>()): number => {
    const cached = depthCache.get(item.uri)
    if (cached !== undefined) return cached
    if (visiting.has(item.uri)) return 0
    visiting.add(item.uri)
    const parent = item.superClassUri ? byUri.get(item.superClassUri) : undefined
    const depth = parent ? depthOf(parent, visiting) + 1 : 0
    visiting.delete(item.uri)
    depthCache.set(item.uri, depth)
    return depth
  }
  const levels = new Map<number, OntologyClass[]>()
  for (const item of classes) {
    const depth = depthOf(item)
    const level = levels.get(depth) ?? []
    level.push(item)
    levels.set(depth, level)
  }
  const next: Record<string, CanvasPosition> = {}
  for (const [depth, items] of levels) {
    items.forEach((item, index) => {
      next[item.id] = { x: 90 + depth * 300, y: 80 + index * 180 }
    })
  }
  canvasPositions.value = next
  saveCanvasLayout()
}
function createRelationFromConnection(connection: Connection) {
  if (!['ADMIN', 'MODELER'].includes(currentRole.value)) return
  if (!connection.source || !connection.target) return
  const source = model.value.classes.find(item => item.id === connection.source)
  const target = model.value.classes.find(item => item.id === connection.target)
  if (!source || !target) return
  if (source.uri === target.uri) { setError(t('selfRelationNotAllowed')); return }
  draftRelation.value = {
    mode: 'create',
    propertyId: '',
    sourceUri: source.uri,
    targetUri: target.uri,
    label: `${localName(source.uri)}To${localName(target.uri)}`
  }
  relationDialogVisible.value = true
}
function openRenameRelation(event: { edge: Edge }) {
  if (event.edge.id.startsWith('subclass:')) return
  const property = model.value.properties.find(item => item.id === event.edge.id && item.kind === 'OBJECT')
  if (!property || !['ADMIN', 'MODELER'].includes(currentRole.value)) return
  draftRelation.value = { mode: 'edit', propertyId: property.id, sourceUri: property.domainUri, targetUri: property.rangeUri, label: property.label }
  relationDialogVisible.value = true
}
async function saveRelationDialog() {
  const label = draftRelation.value.label.trim()
  if (!label || !['ADMIN', 'MODELER'].includes(currentRole.value)) return
  if (draftRelation.value.mode === 'create') {
    const source = model.value.classes.find(item => item.uri === draftRelation.value.sourceUri)
    const target = model.value.classes.find(item => item.uri === draftRelation.value.targetUri)
    if (!source || !target || source.uri === target.uri) { setError(t('selfRelationNotAllowed')); return }
    const duplicate = model.value.properties.some(item => item.kind === 'OBJECT' &&
      item.domainUri === source.uri && item.rangeUri === target.uri &&
      item.label.trim().toLocaleLowerCase() === label.toLocaleLowerCase())
    if (duplicate) { setError(t('duplicateRelation')); return }
    const baseLocalName = label.replace(/\s+/g, '') || `${localName(source.uri)}To${localName(target.uri)}`
    let local = baseLocalName
    let suffix = 2
    while (model.value.properties.some(item => item.uri === makeUri(local))) local = `${baseLocalName}${suffix++}`
    const relation: OntologyProperty = {
      id: newId(), uri: makeUri(local), label, comment: '', kind: 'OBJECT',
      domainUri: source.uri, rangeUri: target.uri, characteristics: [], inverseOfUri: null,
      definition: '', synonyms: [], scope: '', examples: []
    }
    const previousSelected = selected.value ? { ...selected.value } : null
    model.value.properties.push(relation)
    selected.value = { type: 'property', id: relation.id }
    if (await saveModel()) relationDialogVisible.value = false
    else {
      model.value.properties = model.value.properties.filter(item => item.id !== relation.id)
      selected.value = previousSelected
    }
    return
  }
  const property = model.value.properties.find(item => item.id === draftRelation.value.propertyId && item.kind === 'OBJECT')
  if (!property) { relationDialogVisible.value = false; return }
  if (property.label === label) { relationDialogVisible.value = false; return }
  const previous = property.label
  property.label = label
  selected.value = { type: 'property', id: property.id }
  if (await saveModel()) relationDialogVisible.value = false
  else property.label = previous
}
function selectProperty(id: string) { selected.value = { type: 'property', id } }
function removeSelected() {
  if (!selected.value) return
  if (selected.value.type === 'class') {
    const cls = model.value.classes.find(c => c.id === selected.value!.id)
    if (cls && (model.value.properties.some(p => p.domainUri === cls.uri || (p.kind === 'OBJECT' && p.rangeUri === cls.uri)) || model.value.classes.some(child => child.id !== cls.id && child.superClassUri === cls.uri))) { setError(t('classInUse')); return }
    model.value.classes = model.value.classes.filter(c => c.id !== selected.value!.id)
  } else model.value.properties = model.value.properties.filter(p => p.id !== selected.value!.id)
  selected.value = null
  void saveModel()
}
async function loadAdminUsers() {
  adminUsers.value = await request<AdminUser[]>('/api/admin/users')
}
async function openAdminDialog() {
  adminDialog.value = true
  try { await loadAdminUsers() } catch (e) { setError(e instanceof Error ? e.message : t('adminUsersLoadFailed')) }
}
async function createAdminUser() {
  if (!adminNewUser.value.username.trim() || adminNewUser.value.password.length < 12) return
  busy.value = true
  try {
    await request<AdminUser>('/api/admin/users', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(adminNewUser.value) })
    adminNewUser.value = { username: '', password: '', role: 'MODELER' }
    await loadAdminUsers()
  } catch (e) { setError(e instanceof Error ? e.message : t('adminUserCreateFailed')) }
  finally { busy.value = false }
}
async function updateAdminUser(user: AdminUser, role = user.role, enabled = user.enabled) {
  busy.value = true
  try {
    const updated = await request<AdminUser>('/api/admin/users/' + encodeURIComponent(user.username), {
      method: 'PUT', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ role, enabled })
    })
    Object.assign(user, updated)
  } catch (e) { setError(e instanceof Error ? e.message : t('adminUserUpdateFailed')); await loadAdminUsers() }
  finally { busy.value = false }
}
async function resetAdminPassword(user: AdminUser) {
  const password = window.prompt(t('newPasswordPrompt'))
  if (password === null) return
  if (password.length < 12) { setError(t('passwordMinLength')); return }
  busy.value = true
  try {
    await request<AdminUser>('/api/admin/users/' + encodeURIComponent(user.username) + '/password', {
      method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ password })
    })
  } catch (e) { setError(e instanceof Error ? e.message : t('adminPasswordResetFailed')) }
  finally { busy.value = false }
}
async function loadAuditEvents() {
  if (!activeOntologyId.value) return
  try { auditEvents.value = await request<AuditEvent[]>('/api/ontologies/' + activeOntologyId.value + '/audit-events') }
  catch (e) { setError(e instanceof Error ? e.message : t('auditLoadFailed')) }
}
async function openAuditDialog() { auditDialog.value = true; await loadAuditEvents() }
async function loadReviewQueue() {
  try {
    const items = await request<OntologyDefinition[]>('/api/ontologies')
    const statuses = await Promise.all(items.map(ontology =>
      request<OntologyWorkflowStatus>(`/api/ontologies/${ontology.id}/workflow`)
    ))
    reviewQueue.value = items
      .map((ontology, index) => ({ ontology, workflow: statuses[index] }))
      .filter(item => item.workflow.status === 'IN_REVIEW')
      .sort((a, b) => (a.workflow.submittedAt ?? '').localeCompare(b.workflow.submittedAt ?? ''))
  } catch (e) { setError(e instanceof Error ? e.message : t('reviewQueueLoadFailed')) }
}
async function openReviewQueue() {
  reviewQueueDialog.value = true
  await loadReviewQueue()
}
function openReviewDialog(item: ReviewQueueItem) {
  reviewTarget.value = item
  reviewDecision.value = 'APPROVED'
  reviewComment.value = ''
  reviewDialog.value = true
}
async function submitReviewDecision() {
  if (!reviewTarget.value || !reviewComment.value.trim()) return
  busy.value = true
  errorMessage.value = ''
  try {
    const id = reviewTarget.value.ontology.id
    const updated = await request<OntologyWorkflowStatus>(`/api/ontologies/${id}/workflow/review`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ approved: reviewDecision.value === 'APPROVED', comment: reviewComment.value.trim() })
    })
    if (activeOntologyId.value === id) workflow.value = updated
    reviewDialog.value = false
    reviewTarget.value = null
    await loadReviewQueue()
  } catch (e) { setError(e instanceof Error ? e.message : t('reviewFailed')) }
  finally { busy.value = false }
}
async function loadDependencies() {
  if (!activeOntologyId.value) return
  try {
    const [items, graph] = await Promise.all([
      request<OntologyDependency[]>('/api/ontologies/' + activeOntologyId.value + '/dependencies'),
      request<OntologyDependencyGraph>('/api/ontologies/' + activeOntologyId.value + '/dependency-graph')
    ])
    dependencyItems.value = items
    dependencyGraph.value = graph
  } catch (e) { setError(e instanceof Error ? e.message : t('dependencyFailed')) }
}
async function openDependencyDialog() {
  dependencyDialog.value = true
  dependencyTargetId.value = ''
  dependencyVersionId.value = ''
  dependencyTargetVersions.value = []
  await loadDependencies()
}
function copySemanticView() { void navigator.clipboard.writeText(semanticViewTurtle.value) }
async function openSemanticView() {
  if (!activeOntologyId.value) return
  semanticViewDialog.value = true
  semanticViewLoading.value = true
  semanticViewTurtle.value = ''
  try {
    const response = await fetch('/api/ontologies/' + activeOntologyId.value + '/semantic-view', { headers: authHeaders() })
    if (!response.ok) throw new Error((await response.text()) || response.statusText)
    semanticViewTurtle.value = await response.text()
  } catch (e) { setError(e instanceof Error ? e.message : t('semanticViewFailed')) }
  finally { semanticViewLoading.value = false }
}
async function onDependencyTargetChange(id: string) {
  dependencyTargetId.value = id
  dependencyVersionId.value = ''
  dependencyTargetVersions.value = []
  if (!id) return
  try { dependencyTargetVersions.value = await request<OntologyVersionSummary[]>('/api/ontologies/' + id + '/versions') }
  catch (e) { setError(e instanceof Error ? e.message : t('versionsLoadFailed')) }
}
async function addDependency() {
  if (!activeOntologyId.value || !dependencyTargetId.value) return
  busy.value = true
  try {
    await request<OntologyDependency>('/api/ontologies/' + activeOntologyId.value + '/dependencies', {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ targetOntologyId: dependencyTargetId.value, dependencyType: dependencyType.value,
        lockedVersionId: dependencyVersionId.value || null, namespacePrefix: dependencyPrefix.value.trim() || null })
    })
    dependencyTargetId.value = ''; dependencyVersionId.value = ''; dependencyPrefix.value = ''
    dependencyTargetVersions.value = []
    await loadDependencies()
  } catch (e) { setError(e instanceof Error ? e.message : t('dependencyFailed')) }
  finally { busy.value = false }
}
async function removeDependency(item: OntologyDependency) {
  if (!activeOntologyId.value) return
  busy.value = true
  try {
    await request<{ removed: boolean }>('/api/ontologies/' + activeOntologyId.value + '/dependencies/' + item.id, { method: 'DELETE' })
    await loadDependencies()
  } catch (e) { setError(e instanceof Error ? e.message : t('dependencyFailed')) }
  finally { busy.value = false }
}
async function loadVersions() {
  if (!activeOntologyId.value) return
  try { versions.value = await request<OntologyVersionSummary[]>('/api/ontologies/' + activeOntologyId.value + '/versions'); if (!versions.value.some(v => v.id === compareFromId.value)) compareFromId.value = versions.value[1]?.id ?? versions.value[0]?.id ?? ''; if (!versions.value.some(v => v.id === compareToId.value)) compareToId.value = versions.value[0]?.id ?? '' }
  catch (e) { setError(e instanceof Error ? e.message : t('versionsLoadFailed')) }
}
async function openVersionDialog() {
  versionDialog.value = true; selectedVersion.value = null
  await loadVersions()
}
async function refreshWorkflow() {
  if (!activeOntologyId.value) return
  workflow.value = await request<OntologyWorkflowStatus>(`/api/ontologies/${activeOntologyId.value}/workflow`)
}
async function submitForReview() {
  if (!activeOntologyId.value) return
  if (!(await saveModel())) return
  busy.value = true; errorMessage.value = ''
  try { workflow.value = await request<OntologyWorkflowStatus>(`/api/ontologies/${activeOntologyId.value}/workflow/submit`, { method: 'POST' }) }
  catch (e) { setError(e instanceof Error ? e.message : t('submitReviewFailed')) }
  finally { busy.value = false }
}
async function publishVersion() {
  if (!activeOntologyId.value || !versionLabel.value.trim() || workflow.value.status !== 'APPROVED') return
  const saved = await saveModel()
  if (!saved) return
  busy.value = true; errorMessage.value = ''
  try {
    const snapshot = await request<OntologyVersionSnapshot>('/api/ontologies/' + activeOntologyId.value + '/versions', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ label: versionLabel.value.trim() }) })
    selectedVersion.value = snapshot; versionLabel.value = ''
    await loadVersions()
  } catch (e) { setError(e instanceof Error ? e.message : t('publishFailed')) }
  finally { busy.value = false }
}
async function viewVersion(versionId: string) {
  if (!activeOntologyId.value) return
  try { selectedVersion.value = await request<OntologyVersionSnapshot>('/api/ontologies/' + activeOntologyId.value + '/versions/' + versionId) }
  catch (e) { setError(e instanceof Error ? e.message : t('versionLoadFailed')) }
}
async function compareVersions() {
  if (!activeOntologyId.value || !compareFromId.value || !compareToId.value || compareFromId.value === compareToId.value) return
  try {
    comparison.value = await request<OntologyVersionComparison>(`/api/ontologies/${activeOntologyId.value}/versions/compare?from=${compareFromId.value}&to=${compareToId.value}`)
  } catch (e) { setError(e instanceof Error ? e.message : t('compareFailed')) }
}
async function restoreVersion(versionId: string) {
  if (!activeOntologyId.value || !window.confirm(t('restoreConfirm'))) return
  busy.value = true; errorMessage.value = ''
  try {
    model.value = await request<OntologyModel>(`/api/ontologies/${activeOntologyId.value}/versions/${versionId}/restore`, { method: 'POST' })
    selected.value = null; selectedVersion.value = null; comparison.value = null; await refreshWorkflow(); apiStatus.value = 'saved'
  } catch (e) { setError(e instanceof Error ? e.message : t('restoreFailed')) }
  finally { busy.value = false }
}
async function exportVersion(versionId: string) {
  if (!activeOntologyId.value) return
  try {
    const response = await fetch('/api/ontologies/' + activeOntologyId.value + '/versions/' + versionId + '/export', { headers: authHeaders() })
    if (!response.ok) throw new Error(await response.text())
    const blob = await response.blob(); const url = URL.createObjectURL(blob)
    const a = document.createElement('a'); a.href = url; a.download = 'ontology-version-' + versionId + '.ttl'; a.click(); URL.revokeObjectURL(url)
  } catch (e) { setError(e instanceof Error ? e.message : t('exportFailed')) }
}
async function runRdfsReasoning() {
  if (!activeOntologyId.value) return
  busy.value = true; errorMessage.value = ''; reasoningResult.value = null
  try {
    reasoningResult.value = await request<ReasoningResult>('/api/ontologies/' + activeOntologyId.value + '/reasoning/rdfs', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ dataTurtle: reasoningDataTurtle.value }) })
  } catch (e) { setError(e instanceof Error ? e.message : t('reasoningFailed')) }
  finally { busy.value = false }
}
async function validateData() {
  if (!activeOntologyId.value || !shapesTurtle.value.trim() || !dataTurtle.value.trim()) return
  busy.value = true; errorMessage.value = ''; validationResult.value = null
  try { validationResult.value = await request<{ conforms: boolean; reportTurtle: string }>(`/api/ontologies/${activeOntologyId.value}/validate`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ shapesTurtle: shapesTurtle.value, dataTurtle: dataTurtle.value }) }) }
  catch (e) { setError(e instanceof Error ? e.message : t('validationFailed')) }
  finally { busy.value = false }
}
async function validateManagedConstraints() {
  if (!activeOntologyId.value || !dataTurtle.value.trim()) return
  busy.value = true; errorMessage.value = ''; validationResult.value = null
  try { validationResult.value = await request<{ conforms: boolean; reportTurtle: string }>(`/api/ontologies/${activeOntologyId.value}/validate-uom`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ dataTurtle: dataTurtle.value }) }) }
  catch (e) { setError(e instanceof Error ? e.message : t('validationFailed')) }
  finally { busy.value = false }
}
function chooseImport() { (document.getElementById('turtle-import') as HTMLInputElement | null)?.click() }
async function importTurtle(event: Event) {
 const input=event.target as HTMLInputElement; const file=input.files?.[0]; if(!file||!activeOntologyId.value)return;
 busy.value=true;errorMessage.value='';
 try { const turtle=await file.text(); model.value=await request<OntologyModel>(`/api/ontologies/${activeOntologyId.value}/import`,{method:'POST',headers:{'Content-Type':'text/turtle; charset=utf-8'},body:turtle});selected.value=null;apiStatus.value='saved'; }
 catch(e){setError(e instanceof Error?e.message:t('importFailed'));} finally{busy.value=false;input.value='';}
}
async function exportTurtle() {
  if (!activeOntologyId.value) return
  try {
    const response = await fetch(`/api/ontologies/${activeOntologyId.value}/export`, { headers: authHeaders() })
    if (!response.ok) throw new Error(await response.text())
    const blob = await response.blob(); const url = URL.createObjectURL(blob)
    const a = document.createElement('a'); a.href = url; a.download = 'ontology.ttl'; a.click(); URL.revokeObjectURL(url)
  } catch (e) { setError(e instanceof Error ? e.message : t('exportFailed')) }
}
function handleMenuSelect(key: string) {
  switch (key) {
    case 'model:add-class': openClassDialog(); break
    case 'model:add-property': openPropertyDialog(); break
    case 'model:save': void saveModel(); break
    case 'model:import': chooseImport(); break
    case 'model:export': void exportTurtle(); break
    case 'semantic:dependencies': void openDependencyDialog(); break
    case 'semantic:view': void openSemanticView(); break
    case 'semantic:validate': validationDialog.value = true; break
    case 'semantic:reason': reasoningDialog.value = true; break
    case 'governance:versions': void openVersionDialog(); break
    case 'governance:audit': void openAuditDialog(); break
    case 'governance:submit': void submitForReview(); break
    case 'governance:queue': void openReviewQueue(); break
  }
}
onMounted(() => { locale.value=(localStorage.getItem('ostudio-locale') as Locale)||'zh-CN'; void verifySession() })
</script>

<template>
  <div class="app-shell">
    <header class="topbar">
      <div class="brand"><div class="brand-mark">O</div><div><strong>OStudio</strong><small>Enterprise Ontology Studio</small></div></div>
      <el-menu class="main-nav" mode="horizontal" :ellipsis="true" @select="handleMenuSelect">
        <el-sub-menu index="modeling"><template #title>{{ t('menuModeling') }}</template>
          <el-menu-item index="model:add-class" :disabled="!activeOntologyId || !['ADMIN','MODELER'].includes(currentRole)">{{ t('addClass') }}</el-menu-item>
          <el-menu-item index="model:add-property" :disabled="!activeOntologyId || !['ADMIN','MODELER'].includes(currentRole)">{{ t('addProperty') }}</el-menu-item>
          <el-menu-item index="model:save" :disabled="!activeOntologyId || !['ADMIN','MODELER'].includes(currentRole)">{{ t('saveModel') }}</el-menu-item>
          <el-menu-item index="model:import" :disabled="!activeOntologyId || !['ADMIN','MODELER'].includes(currentRole)">{{ t('importTurtle') }}</el-menu-item>
          <el-menu-item index="model:export" :disabled="!activeOntologyId">{{ t('exportTurtle') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="semantic"><template #title>{{ t('menuSemantic') }}</template>
          <el-menu-item index="semantic:dependencies" :disabled="!activeOntologyId">{{ t('dependencies') }}</el-menu-item>
          <el-menu-item index="semantic:view" :disabled="!activeOntologyId">{{ t('semanticView') }}</el-menu-item>
          <el-menu-item index="semantic:validate" :disabled="!activeOntologyId">{{ t('validateData') }}</el-menu-item>
          <el-menu-item index="semantic:reason" :disabled="!activeOntologyId">{{ t('runReasoning') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="governance"><template #title>{{ t('menuGovernance') }}</template>
          <el-menu-item index="governance:versions" :disabled="!activeOntologyId">{{ t('versions') }}</el-menu-item>
          <el-menu-item index="governance:audit" :disabled="!activeOntologyId">{{ t('auditTimeline') }}</el-menu-item>
          <el-menu-item v-if="['ADMIN','MODELER'].includes(currentRole)" index="governance:submit" :disabled="!activeOntologyId || !['DRAFT','REJECTED'].includes(workflow.status)">{{ t('submitReview') }}</el-menu-item>
          <el-menu-item v-if="['ADMIN','REVIEWER'].includes(currentRole)" index="governance:queue">{{ t('pendingReviews') }}</el-menu-item>
        </el-sub-menu>
      </el-menu>
      <div class="top-actions">
        <el-select :model-value="locale" size="small" class="language-select" @change="setLocale"><el-option label="简体中文" value="zh-CN" /><el-option label="English" value="en-US" /></el-select>
        <el-tag :type="apiStatus === 'connected' || apiStatus === 'saved' ? 'success' : 'info'" effect="plain">{{ t(apiStatus) }}</el-tag>
        <el-tag v-if="currentUser" effect="plain">{{ currentUser }} · {{ t('role' + currentRole) }}</el-tag>
        <el-button v-if="currentRole === 'ADMIN'" text @click="openAdminDialog">{{ t('userManagement') }}</el-button>
        <el-button v-if="currentUser" text @click="logout">{{ t('logout') }}</el-button>
      </div>
    </header>
    <div class="workspace">
      <aside class="sidebar">
        <div class="side-heading">{{ t('workspace') }}</div>
        <div class="nav-item active">◇ {{ t('ontologyModel') }}</div>
        <div class="side-heading section-gap">{{ t('ontologies') }}</div>
        <el-select v-model="activeOntologyId" :placeholder="t('selectOntology')" class="full-width" @change="openOntology">
          <el-option v-for="o in ontologies" :key="o.id" :label="o.name" :value="o.id" />
        </el-select>
        <el-button v-if="currentRole === 'ADMIN'" type="danger" plain class="full-width delete-ontology-button" :disabled="!activeOntologyId" :loading="busy" @click="deleteOntology">{{ t('deleteOntology') }}</el-button>
        <div class="create-panel">
          <el-input v-model="ontologyName" :placeholder="t('ontologyName')" />
          <el-input v-model="namespace" :placeholder="t('namespaceUri')" />
          <el-button v-if="['ADMIN','MODELER'].includes(currentRole)" type="primary" plain class="full-width" :loading="busy" @click="createOntology">＋ {{ t('newOntology') }}</el-button>
        </div>
        <div class="side-heading section-gap">{{ t('modelElements') }}</div>
        <el-button v-if="['ADMIN','MODELER'].includes(currentRole)" class="full-width add-button" @click="openClassDialog">＋ {{ t('addClass') }}</el-button>
        <el-button v-if="['ADMIN','MODELER'].includes(currentRole)" class="full-width add-button" @click="openPropertyDialog">＋ {{ t('addProperty') }}</el-button>
        <div class="element-list">
          <div class="element-caption">{{ t('classes') }} · {{ model.classes.length }}</div>
          <button v-for="c in model.classes" :key="c.id" class="element-row" :class="{ chosen: selected?.type === 'class' && selected.id === c.id }" @click="selected = { type: 'class', id: c.id }"><span class="class-dot">◇</span>{{ c.label }}</button>
          <div class="element-caption property-caption">{{ t('properties') }} · {{ visibleProperties.length }}</div>
          <div v-if="selectedClass && !visibleProperties.length" class="element-empty">{{ t('noClassProperties') }}</div>
          <button v-for="p in visibleProperties" :key="p.id" class="element-row" :class="{ chosen: selected?.type === 'property' && selected.id === p.id }" @click="selectProperty(p.id)"><span class="property-dot">⌁</span>{{ p.label }}<el-tag size="small" effect="plain">{{ p.kind === 'OBJECT' ? 'REL' : 'DATA' }}</el-tag></button>
        </div>
      </aside>
      <main class="canvas-area">
        <div class="canvas-toolbar">
          <div><strong>{{ ontologyName || t('ontologyCanvas') }}</strong><span>{{ t('canvasHint') }}</span></div>
          <div class="toolbar-actions"><el-button size="small" plain :disabled="!model.classes.length" @click="applyHierarchicalLayout">{{ t('hierarchicalLayout') }}</el-button><el-tag effect="plain">{{ model.classes.length }} {{ t('classes') }}</el-tag><el-tag effect="plain">{{ model.properties.length }} {{ t('properties') }}</el-tag></div>
        </div>
        <div v-if="!activeOntologyId" class="canvas-empty"><div class="empty-glyph">◇</div><strong>{{ t('createOrSelect') }}</strong><p>{{ t('canvasEmpty') }}</p></div>
        <VueFlow v-else :nodes="nodes" :edges="edges" fit-view-on-init class="ontology-flow" @node-click="selectNode" @edge-click="selectEdge" @node-drag-stop="onNodeDragStop" @connect="createRelationFromConnection" @edge-double-click="openRenameRelation">
          <template #node-default="{ id, data }"><div class="concept-node" :class="{ 'node-selected': data.selected }" :style="{ width: data.width + 'px', height: data.height + 'px' }"><Handle v-for="position in [Position.Top, Position.Right, Position.Bottom, Position.Left]" :key="'target-' + position" :id="'target-' + position" type="target" :position="position" /><Handle v-for="position in [Position.Top, Position.Right, Position.Bottom, Position.Left]" :key="'source-' + position" :id="'source-' + position" type="source" :position="position" /><span class="node-icon">◇</span><strong>{{ data.label }}</strong><small>owl:Class</small><button v-for="handle in (data.selected ? resizeHandles : [])" :key="handle" type="button" class="node-resize-handle" :class="'resize-' + handle" :data-resize-handle="handle" :aria-label="t('resizeClassNode')" @pointerdown="beginNodeResize($event, id, data.width, data.height, handle)"></button></div></template>
          <template #edge-label="{ label }"><span class="edge-label">{{ label }}</span></template>
        </VueFlow>
      </main>
      <aside class="inspector">
        <div class="side-heading">{{ t('modelInspector') }}</div>
        <template v-if="selectedClass">
          <div class="inspector-title"><span class="class-dot">◇</span><div><strong>{{ t('class') }}</strong><small>owl:Class</small></div></div>
          <el-form label-position="top" size="small" class="inspector-form">
            <el-form-item :label="t('label')"><el-input v-model="selectedClass.label" /></el-form-item>
            <el-form-item label="URI"><el-input v-model="selectedClass.uri" /></el-form-item>
            <el-form-item :label="t('superClass')">
              <el-select :model-value="selectedClass.superClassUri ?? ''" class="full-width" clearable :placeholder="t('noSuperClass')" @change="setSuperClass">
                <el-option v-for="c in superClassCandidates" :key="c.uri" :label="c.label" :value="c.uri" :disabled="isSubclassOf(c.uri, selectedClass.uri)" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('comment')"><el-input v-model="selectedClass.comment" type="textarea" :rows="2" /></el-form-item>
            <el-form-item :label="t('definition')"><el-input v-model="selectedClass.definition" type="textarea" :rows="3" /></el-form-item>
            <el-form-item :label="t('synonyms')"><el-input :model-value="selectedClass.synonyms.join(', ')" :placeholder="t('commaSeparated')" @update:model-value="updateSelectedClassSynonyms" /></el-form-item>
            <el-form-item :label="t('scope')"><el-input v-model="selectedClass.scope" type="textarea" :rows="2" /></el-form-item>
            <el-form-item :label="t('examples')"><el-input :model-value="selectedClass.examples.join(', ')" :placeholder="t('commaSeparated')" @update:model-value="updateSelectedClassExamples" /></el-form-item>
          </el-form>
          <el-button v-if="['ADMIN','MODELER'].includes(currentRole)" type="primary" class="full-width" :loading="busy" @click="saveModel">{{ t('saveClass') }}</el-button>
          <el-button v-if="['ADMIN','MODELER'].includes(currentRole)" class="full-width danger-button" @click="removeSelected">{{ t('deleteClass') }}</el-button>
          <div class="inspector-note">{{ t('classHelp') }}</div>
        </template>
        <template v-else-if="selectedProperty">
          <div class="inspector-title"><span class="property-dot">⌁</span><div><strong>{{ selectedProperty.kind === 'OBJECT' ? t('objectProperty') : t('datatypeProperty') }}</strong><small>{{ selectedProperty.kind === 'OBJECT' ? 'owl:ObjectProperty' : 'owl:DatatypeProperty' }}</small></div></div>
          <el-form label-position="top" size="small" class="inspector-form">
            <el-form-item :label="t('label')"><el-input v-model="selectedProperty.label" /></el-form-item>
            <el-form-item label="URI"><el-input v-model="selectedProperty.uri" /></el-form-item>
            <el-form-item :label="t('comment')"><el-input v-model="selectedProperty.comment" type="textarea" :rows="2" /></el-form-item>
            <el-form-item :label="t('definition')"><el-input v-model="selectedProperty.definition" type="textarea" :rows="3" /></el-form-item>
            <el-form-item :label="t('synonyms')"><el-input :model-value="selectedProperty.synonyms.join(', ')" :placeholder="t('commaSeparated')" @update:model-value="updateSelectedPropertySynonyms" /></el-form-item>
            <el-form-item :label="t('scope')"><el-input v-model="selectedProperty.scope" type="textarea" :rows="2" /></el-form-item>
            <el-form-item :label="t('examples')"><el-input :model-value="selectedProperty.examples.join(', ')" :placeholder="t('commaSeparated')" @update:model-value="updateSelectedPropertyExamples" /></el-form-item>
            <el-form-item :label="t('domainClass')"><el-select v-model="selectedProperty.domainUri" class="full-width"><el-option v-for="c in model.classes" :key="c.uri" :label="c.label" :value="c.uri" /></el-select></el-form-item>
            <el-form-item :label="t('range')"><el-select v-if="selectedProperty.kind === 'OBJECT'" v-model="selectedProperty.rangeUri" class="full-width"><el-option v-for="c in model.classes" :key="c.uri" :label="c.label" :value="c.uri" /></el-select><el-select v-else v-model="selectedProperty.rangeUri" class="full-width"><el-option v-for="d in ['string','integer','decimal','boolean','date','dateTime']" :key="d" :label="'xsd:' + d" :value="'http://www.w3.org/2001/XMLSchema#' + d" /></el-select></el-form-item>
            <el-form-item :label="t('characteristics')">
              <el-checkbox-group v-model="selectedProperty.characteristics" class="characteristic-options">
                <el-checkbox v-for="option in (selectedProperty.kind === 'OBJECT' ? ['FUNCTIONAL','INVERSE_FUNCTIONAL','TRANSITIVE','SYMMETRIC','ASYMMETRIC','REFLEXIVE','IRREFLEXIVE'] : ['FUNCTIONAL'])" :key="option" :value="option">{{ t('characteristic_' + option) }}</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
            <el-form-item v-if="selectedProperty.kind === 'OBJECT'" :label="t('inverseOf')">
              <el-select v-model="selectedProperty.inverseOfUri" class="full-width" clearable :placeholder="t('noInverse')">
                <el-option v-for="p in inversePropertyCandidates" :key="p.uri" :label="p.label" :value="p.uri" />
              </el-select>
            </el-form-item>
          </el-form>
          <div class="constraint-editor">
            <div class="constraint-heading"><strong>{{ t('constraints') }}</strong><el-button v-if="['ADMIN','MODELER'].includes(currentRole)" size="small" @click="openConstraintDialog">{{ t('addConstraint') }}</el-button></div>
            <div v-for="item in selectedPropertyConstraints" :key="item.id" class="constraint-row">
              <div><strong>{{ item.label }}</strong><small>{{ item.kind }} · {{ item.severity }}</small></div>
              <el-button v-if="['ADMIN','MODELER'].includes(currentRole)" text type="danger" size="small" @click="removeConstraint(item.id)">{{ t('remove') }}</el-button>
            </div>
            <el-empty v-if="!selectedPropertyConstraints.length" :description="t('noConstraints')" :image-size="42" />
          </div>
          <el-button v-if="['ADMIN','MODELER'].includes(currentRole)" type="primary" class="full-width" :loading="busy" @click="saveModel">{{ t('saveProperty') }}</el-button>
          <el-button v-if="['ADMIN','MODELER'].includes(currentRole)" class="full-width danger-button" @click="removeSelected">{{ t('deleteProperty') }}</el-button>
        </template>
        <template v-else>
          <div class="inspector-empty"><div class="empty-icon">◇</div><strong>{{ t('modelOverview') }}</strong><p>{{ t('inspectorHint') }}</p></div>
          <div class="stat-row"><span>{{ t('classes') }}</span><strong>{{ model.classes.length }}</strong></div>
          <div class="stat-row"><span>{{ t('objectProperties') }}</span><strong>{{ model.properties.filter(p => p.kind === 'OBJECT').length }}</strong></div>
          <div class="stat-row"><span>{{ t('datatypeProperties') }}</span><strong>{{ model.properties.filter(p => p.kind === 'DATATYPE').length }}</strong></div>
          <div class="stat-row"><span>{{ t('engine') }}</span><strong>Apache Jena</strong></div>
        </template>
      </aside>
    </div>
    <el-alert v-if="errorMessage" class="error-toast" :title="errorMessage" type="error" show-icon closable @close="errorMessage = ''" />
    <el-dialog v-model="relationDialogVisible" :title="t(draftRelation.mode === 'create' ? 'createRelation' : 'editRelation')" width="440px" :close-on-click-modal="false">
      <el-form label-position="top" size="default" @submit.prevent="saveRelationDialog">
        <el-form-item :label="t('relationName')">
          <el-input v-model="draftRelation.label" maxlength="240" autofocus @keyup.enter="saveRelationDialog" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="relationDialogVisible = false">{{ t('cancel') }}</el-button>
        <el-button type="primary" :loading="busy" :disabled="!draftRelation.label.trim()" @click="saveRelationDialog">{{ t('saveRelation') }}</el-button>
      </template>
    </el-dialog>
    <el-dialog v-model="versionDialog" :title="t('versions')" width="760px">
      <div class="version-publish-row">
        <el-input v-model="versionLabel" :placeholder="t('versionLabel')" maxlength="240" show-word-limit />
        <el-button v-if="['ADMIN','MODELER'].includes(currentRole)" type="primary" :disabled="!versionLabel.trim() || workflow.status !== 'APPROVED'" :loading="busy" @click="publishVersion">{{ t('publishVersion') }}</el-button>
      </div>
      <el-alert :title="t('immutableVersionHint')" type="info" :closable="false" show-icon />
      <el-alert :title="t('publishRequiresApproval')" type="warning" :closable="false" show-icon />
      <el-alert :title="t('workflowSecurityNote')" type="error" :closable="false" show-icon />
      <div class="version-publish-row">
        <el-select v-model="compareFromId" :placeholder="t('compareFrom')" style="flex:1"><el-option v-for="v in versions" :key="v.id" :label="'v' + v.versionNumber + ' · ' + v.label" :value="v.id" /></el-select>
        <el-select v-model="compareToId" :placeholder="t('compareTo')" style="flex:1"><el-option v-for="v in versions" :key="v.id" :label="'v' + v.versionNumber + ' · ' + v.label" :value="v.id" /></el-select>
        <el-button :disabled="!compareFromId || !compareToId || compareFromId === compareToId" @click="compareVersions">{{ t('compareVersions') }}</el-button>
      </div>
      <el-table :data="versions" size="small" class="version-table">
        <el-table-column prop="versionNumber" :label="t('versionNumber')" width="90" />
        <el-table-column prop="label" :label="t('versionLabel')" min-width="160" />
        <el-table-column prop="createdAt" :label="t('publishedAt')" min-width="190" />
        <el-table-column :label="t('actions')" width="260">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewVersion(row.id)">{{ t('viewSnapshot') }}</el-button>
            <el-button link @click="exportVersion(row.id)">{{ t('exportTurtle') }}</el-button>
            <el-button v-if="['ADMIN','MODELER'].includes(currentRole)" link type="warning" @click="restoreVersion(row.id)">{{ t('restoreDraft') }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-card v-if="selectedVersion" shadow="never" class="version-detail">
        <strong>v{{ selectedVersion.version.versionNumber }} · {{ selectedVersion.version.label }}</strong>
        <p>{{ t('snapshotSummary') }}: {{ selectedVersion.model.classes.length }} {{ t('classes') }}, {{ selectedVersion.model.properties.length }} {{ t('properties') }}</p>
      </el-card>
      <el-card v-if="comparison" shadow="never" class="version-detail">
        <strong>{{ t('comparisonTitle') }}: v{{ comparison.fromVersion.versionNumber }} → v{{ comparison.toVersion.versionNumber }}</strong>
        <p>{{ t('classes') }}: {{ comparison.classChanges.length }} · {{ t('properties') }}: {{ comparison.propertyChanges.length }}</p>
        <p>{{ t('constraints') }}: {{ comparison.constraintChanges.length }}</p>
        <div v-for="item in comparison.classChanges" :key="'c-' + (item.after?.uri || item.before?.uri)" class="diff-item">
          <el-tag size="small" :type="item.type === 'ADDED' ? 'success' : item.type === 'REMOVED' ? 'danger' : 'warning'">{{ t(item.type.toLowerCase()) }}</el-tag>
          <strong>{{ item.after?.label || item.before?.label }}</strong>
          <span v-if="item.type === 'MODIFIED'">{{ item.before?.label }} → {{ item.after?.label }}</span>
          <small>{{ item.after?.uri || item.before?.uri }}</small>
        </div>
        <div v-for="item in comparison.constraintChanges" :key="'constraint-' + (item.after?.uri || item.before?.uri)" class="diff-item">
          <el-tag size="small" :type="item.type === 'ADDED' ? 'success' : item.type === 'REMOVED' ? 'danger' : 'warning'">{{ t(item.type.toLowerCase()) }}</el-tag>
          <strong>{{ item.after?.label || item.before?.label }}</strong>
          <span v-if="item.type === 'MODIFIED'">{{ item.before?.kind }} → {{ item.after?.kind }}</span>
          <small>{{ item.after?.uri || item.before?.uri }}</small>
        </div>
        <div v-for="item in comparison.propertyChanges" :key="'p-' + (item.after?.uri || item.before?.uri)" class="diff-item">
          <el-tag size="small" :type="item.type === 'ADDED' ? 'success' : item.type === 'REMOVED' ? 'danger' : 'warning'">{{ t(item.type.toLowerCase()) }}</el-tag>
          <strong>{{ item.after?.label || item.before?.label }}</strong>
          <span v-if="item.type === 'MODIFIED'">{{ item.before?.label }} → {{ item.after?.label }}</span>
          <small>{{ item.after?.uri || item.before?.uri }}</small>
        </div>
        <el-empty v-if="!comparison.classChanges.length && !comparison.propertyChanges.length && !comparison.constraintChanges.length" :description="t('noDifferences')" />
      </el-card>
      <template #footer><el-button @click="versionDialog = false">{{ t('close') }}</el-button></template>
    </el-dialog>
    <el-dialog v-model="dependencyDialog" :title="t('dependencies')" width="820px">
      <div class="dependency-create-row" v-if="['ADMIN','MODELER'].includes(currentRole)">
        <el-select :model-value="dependencyTargetId" :placeholder="t('targetOntology')" style="min-width:190px" @change="onDependencyTargetChange">
          <el-option v-for="o in ontologies.filter(item => item.id !== activeOntologyId)" :key="o.id" :label="o.name" :value="o.id" />
        </el-select>
        <el-select v-model="dependencyType" style="width:130px">
          <el-option value="IMPORT" :label="t('importDependency')" />
          <el-option value="EXTEND" :label="t('extendDependency')" />
        </el-select>
        <el-select v-model="dependencyVersionId" :placeholder="t('followLatest')" clearable style="min-width:180px">
          <el-option v-for="v in dependencyTargetVersions" :key="v.id" :value="v.id" :label="'v' + v.versionNumber + ' · ' + v.label" />
        </el-select>
        <el-input v-model="dependencyPrefix" :placeholder="t('namespacePrefix')" style="width:130px" />
        <el-button type="primary" :disabled="!dependencyTargetId" :loading="busy" @click="addDependency">{{ t('addDependency') }}</el-button>
      </div>
      <el-table :data="dependencyItems" size="small">
        <el-table-column prop="targetOntologyName" :label="t('targetOntology')" min-width="160" />
        <el-table-column :label="t('dependencyType')" width="120"><template #default="{ row }">{{ t(row.dependencyType === 'IMPORT' ? 'importDependency' : 'extendDependency') }}</template></el-table-column>
        <el-table-column :label="t('dependencyVersion')" min-width="160"><template #default="{ row }">{{ row.lockedVersionNumber ? 'v' + row.lockedVersionNumber : t('followLatest') }}</template></el-table-column>
        <el-table-column prop="namespacePrefix" :label="t('namespacePrefix')" width="120" />
        <el-table-column v-if="['ADMIN','MODELER'].includes(currentRole)" :label="t('actions')" width="90"><template #default="{ row }"><el-button link type="danger" @click="removeDependency(row)">{{ t('remove') }}</el-button></template></el-table-column>
      </el-table>
      <el-empty v-if="!dependencyItems.length" :description="t('noDependencies')" />
      <div class="dependency-graph" v-if="dependencyGraph">
        <strong>{{ t('dependencyGraph') }}</strong>
        <div v-for="edge in dependencyGraph.edges" :key="edge.sourceOntologyId + ':' + edge.targetOntologyId" class="dependency-edge">
          {{ dependencyGraph.nodes.find(n => n.id === edge.sourceOntologyId)?.name }} → {{ dependencyGraph.nodes.find(n => n.id === edge.targetOntologyId)?.name }}
          <el-tag size="small" effect="plain">{{ edge.dependencyType }}</el-tag>
        </div>
      </div>
      <template #footer><el-button @click="dependencyDialog = false">{{ t('close') }}</el-button></template>
    </el-dialog>
    <el-dialog v-model="semanticViewDialog" :title="t('semanticView')" width="900px">
      <div v-loading="semanticViewLoading">
        <el-alert :title="t('semanticViewReadonly')" type="info" :closable="false" show-icon />
        <el-input v-model="semanticViewTurtle" type="textarea" :rows="20" readonly class="semantic-view-editor" />
      </div>
      <template #footer>
        <el-button :disabled="!semanticViewTurtle" @click="copySemanticView">{{ t('copyTurtle') }}</el-button>
        <el-button @click="semanticViewDialog = false">{{ t('close') }}</el-button>
      </template>
    </el-dialog>
    <el-dialog v-model="reasoningDialog" :title="t('rdfsReasoning')" width="900px">
      <el-form label-position="top"><el-form-item :label="t('reasoningDataGraph')"><el-input v-model="reasoningDataTurtle" type="textarea" :rows="7" :placeholder="t('reasoningDataGraphHint')" /></el-form-item></el-form>
      <div v-if="reasoningResult" class="reasoning-summary">
        <el-tag effect="plain">{{ t('assertedFacts') }}: {{ reasoningResult.assertedStatementCount }}</el-tag>
        <el-tag type="success" effect="plain">{{ t('inferredFacts') }}: {{ reasoningResult.inferredStatementCount }}</el-tag>
      </div>
      <el-table v-if="reasoningResult" :data="reasoningResult.statements" size="small" max-height="480">
        <el-table-column prop="subject" :label="t('subject')" min-width="220" show-overflow-tooltip />
        <el-table-column prop="predicate" :label="t('predicate')" min-width="220" show-overflow-tooltip />
        <el-table-column prop="object" :label="t('object')" min-width="200" show-overflow-tooltip />
        <el-table-column prop="objectType" :label="t('objectType')" width="110" />
      </el-table>
      <el-empty v-if="reasoningResult && !reasoningResult.inferredStatementCount" :description="t('noInferredFacts')" />
      <template #footer><el-button @click="reasoningDialog = false">{{ t('close') }}</el-button><el-button type="primary" :disabled="!reasoningDataTurtle.trim()" :loading="busy" @click="runRdfsReasoning">{{ t('runReasoning') }}</el-button></template>
    </el-dialog>
    <el-dialog v-model="constraintDialog" :title="t('addConstraint')" width="560px">
      <el-form label-position="top">
        <el-form-item :label="t('label')"><el-input v-model="draftConstraint.label" /></el-form-item>
        <el-form-item :label="t('uriLocalName')"><el-input v-model="draftConstraint.localName" /></el-form-item>
        <el-form-item :label="t('constraintKind')">
          <el-select v-model="draftConstraint.kind" class="full-width">
            <el-option v-for="kind in availableConstraintKinds" :key="kind" :label="kind" :value="kind" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="draftConstraint.kind !== 'REQUIRED'" :label="t('constraintParameter')">
          <el-input v-model="draftConstraint.parameter" :placeholder="draftConstraint.kind === 'PATTERN' ? '^[A-Z]+$' : draftConstraint.kind === 'DATATYPE' || draftConstraint.kind === 'CLASS' ? 'https://...' : '1'" />
        </el-form-item>
        <el-form-item :label="t('severity')">
          <el-select v-model="draftConstraint.severity" class="full-width">
            <el-option label="INFO" value="INFO" /><el-option label="WARNING" value="WARNING" /><el-option label="VIOLATION" value="VIOLATION" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('validationMessage')"><el-input v-model="draftConstraint.message" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="constraintDialog = false">{{ t('cancel') }}</el-button><el-button type="primary" :loading="busy" @click="addConstraint">{{ t('create') }}</el-button></template>
    </el-dialog>
    <el-dialog v-model="validationDialog" :title="t('validateData')" width="760px">
      <el-form label-position="top">
        <el-form-item :label="t('shaclShapes')"><el-input v-model="shapesTurtle" type="textarea" :rows="7" :placeholder="t('shaclShapesHint')" /></el-form-item>
        <el-form-item :label="t('dataGraph')"><el-input v-model="dataTurtle" type="textarea" :rows="7" :placeholder="t('dataGraphHint')" /></el-form-item>
      </el-form>
      <el-alert v-if="validationResult" :title="validationResult.conforms ? t('validationPassed') : t('validationFailed')" :type="validationResult.conforms ? 'success' : 'error'" show-icon :closable="false" />
      <pre v-if="validationResult" class="validation-report">{{ validationResult.reportTurtle }}</pre>
      <template #footer><el-button @click="validationDialog = false">{{ t('cancel') }}</el-button><el-button :loading="busy" :disabled="!dataTurtle.trim()" @click="validateManagedConstraints">{{ t('validateManagedConstraints') }}</el-button><el-button type="primary" :loading="busy" :disabled="!shapesTurtle.trim() || !dataTurtle.trim()" @click="validateData">{{ t('runValidation') }}</el-button></template>
    </el-dialog>
    <el-dialog v-model="adminDialog" :title="t('userManagement')" width="820px">
      <el-form :inline="true" class="admin-create-form" @submit.prevent="createAdminUser">
        <el-form-item :label="t('username')"><el-input v-model="adminNewUser.username" maxlength="80" /></el-form-item>
        <el-form-item :label="t('password')"><el-input v-model="adminNewUser.password" type="password" show-password maxlength="128" /></el-form-item>
        <el-form-item :label="t('role')">
          <el-select v-model="adminNewUser.role" style="width:140px">
            <el-option v-for="role in ['ADMIN','MODELER','REVIEWER','VIEWER']" :key="role" :label="t('role' + role)" :value="role" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" :loading="busy" :disabled="!adminNewUser.username.trim() || adminNewUser.password.length < 12" @click="createAdminUser">{{ t('createUser') }}</el-button></el-form-item>
      </el-form>
      <el-table :data="adminUsers" size="small" max-height="430">
        <el-table-column prop="username" :label="t('username')" min-width="150" />
        <el-table-column :label="t('role')" min-width="160">
          <template #default="{ row }">
            <el-select :model-value="row.role" :disabled="row.username === currentUser" size="small" @change="updateAdminUser(row, $event)">
              <el-option v-for="role in ['ADMIN','MODELER','REVIEWER','VIEWER']" :key="role" :label="t('role' + role)" :value="role" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column :label="t('accountStatus')" width="130">
          <template #default="{ row }">
            <el-switch :model-value="row.enabled" :disabled="row.username === currentUser" @change="updateAdminUser(row, row.role, $event)" />
            <el-tag size="small" :type="row.enabled ? 'success' : 'info'">{{ t(row.enabled ? 'enabled' : 'disabled') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('actions')" width="130">
          <template #default="{ row }"><el-button link type="primary" @click="resetAdminPassword(row)">{{ t('resetPassword') }}</el-button></template>
        </el-table-column>
      </el-table>
      <el-alert class="admin-security-note" :title="t('adminSelfProtection')" type="info" :closable="false" />
      <template #footer><el-button @click="adminDialog = false">{{ t('close') }}</el-button></template>
    </el-dialog>
    <el-dialog v-model="reviewQueueDialog" :title="t('pendingReviews')" width="860px">
      <el-table :data="reviewQueue" size="small" max-height="520">
        <el-table-column prop="ontology.name" :label="t('ontologyName')" min-width="180" />
        <el-table-column :label="t('workflowIN_REVIEW')" width="120">
          <template #default><el-tag type="warning">{{ t('workflowIN_REVIEW') }}</el-tag></template>
        </el-table-column>
        <el-table-column :label="t('submittedAtLabel')" min-width="190">
          <template #default="{ row }">{{ row.workflow.submittedAt ? new Date(row.workflow.submittedAt).toLocaleString() : '—' }}</template>
        </el-table-column>
        <el-table-column :label="t('actions')" width="110" fixed="right">
          <template #default="{ row }"><el-button link type="primary" @click="openReviewDialog(row)">{{ t('reviewAction') }}</el-button></template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!reviewQueue.length" :description="t('noPendingReviews')" />
      <template #footer><el-button @click="reviewQueueDialog = false">{{ t('close') }}</el-button></template>
    </el-dialog>
    <el-dialog v-model="reviewDialog" :title="t('reviewAction')" width="520px" :close-on-click-modal="false">
      <div v-if="reviewTarget" class="review-target-name">{{ reviewTarget.ontology.name }}</div>
      <el-form label-position="top">
        <el-form-item :label="t('reviewDecision')">
          <el-radio-group v-model="reviewDecision">
            <el-radio value="APPROVED">{{ t('approveOption') }}</el-radio>
            <el-radio value="REJECTED">{{ t('rejectOption') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('reviewCommentLabel')" required>
          <el-input v-model="reviewComment" type="textarea" :rows="4" maxlength="2000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialog = false">{{ t('cancel') }}</el-button>
        <el-button type="primary" :loading="busy" :disabled="!reviewComment.trim()" @click="submitReviewDecision">{{ t('confirm') }}</el-button>
      </template>
    </el-dialog>
    <el-dialog v-model="auditDialog" :title="t('auditTimeline')" width="760px">
      <el-table :data="auditEvents" size="small" max-height="480">
        <el-table-column prop="occurredAt" :label="t('occurredAt')" min-width="180" />
        <el-table-column prop="actor" :label="t('actor')" width="130" />
        <el-table-column :label="t('event')" width="160"><template #default="{ row }">{{ t('audit' + row.eventType) }}</template></el-table-column>
        <el-table-column prop="details" :label="t('details')" min-width="140" />
      </el-table>
      <el-empty v-if="!auditEvents.length" :description="t('noAuditEvents')" />
      <template #footer><el-button @click="auditDialog = false">{{ t('close') }}</el-button></template>
    </el-dialog>
    <el-dialog v-model="loginDialog" :title="t('signIn')" width="420px" :close-on-click-modal="false" :show-close="false">
      <el-form label-position="top" @submit.prevent="authenticate">
        <el-form-item :label="t('username')"><el-input v-model="loginUsername" autocomplete="username" /></el-form-item>
        <el-form-item :label="t('password')"><el-input v-model="loginPassword" type="password" show-password autocomplete="current-password" @keyup.enter="authenticate" /></el-form-item>
      </el-form>
      <el-alert v-if="authError" :title="authError" type="error" :closable="false" />
      <template #footer><el-button type="primary" :loading="busy" :disabled="!loginUsername.trim() || !loginPassword" @click="authenticate">{{ t('login') }}</el-button></template>
    </el-dialog>
    <el-dialog v-model="dialogVisible" :title="dialog === 'class' ? t('addClass') : t('addProperty')" width="480px">
      <el-form v-if="dialog === 'class'" label-position="top">
        <el-form-item :label="t('classLabel')" required><el-input v-model="draftClass.label" :placeholder="t('equipmentExample')" /></el-form-item>
        <el-form-item :label="t('uriLocalName')"><el-input v-model="draftClass.localName" :placeholder="t('equipmentOptional')" /></el-form-item>
        <el-form-item :label="t('superClass')"><el-select v-model="draftClass.superClassUri" class="full-width" clearable :placeholder="t('noSuperClass')"><el-option v-for="c in model.classes" :key="c.uri" :label="c.label" :value="c.uri" /></el-select></el-form-item>
        <el-form-item :label="t('comment')"><el-input v-model="draftClass.comment" type="textarea" /></el-form-item>
      </el-form>
      <el-form v-else label-position="top">
        <el-form-item :label="t('propertyKind')"><el-radio-group v-model="draftProperty.kind"><el-radio-button value="OBJECT">{{ t('objectRelation') }}</el-radio-button><el-radio-button value="DATATYPE">{{ t('dataAttribute') }}</el-radio-button></el-radio-group></el-form-item>
        <el-form-item :label="t('label')" required><el-input v-model="draftProperty.label" :placeholder="t('propertyExample')" /></el-form-item>
        <el-form-item :label="t('uriLocalName')"><el-input v-model="draftProperty.localName" :placeholder="t('optional')" /></el-form-item>
        <el-form-item :label="t('domainClass')"><el-select v-model="draftProperty.domainUri" class="full-width"><el-option v-for="c in model.classes" :key="c.uri" :label="c.label" :value="c.uri" /></el-select></el-form-item>
        <el-form-item :label="t('range')"><el-select v-if="draftProperty.kind === 'OBJECT'" v-model="draftProperty.rangeUri" class="full-width"><el-option v-for="c in model.classes" :key="c.uri" :label="c.label" :value="c.uri" /></el-select><el-select v-else v-model="draftProperty.rangeUri" class="full-width"><el-option v-for="d in ['string','integer','decimal','boolean','date','dateTime']" :key="d" :label="'xsd:' + d" :value="'http://www.w3.org/2001/XMLSchema#' + d" /></el-select></el-form-item>
        <el-form-item :label="t('comment')"><el-input v-model="draftProperty.comment" type="textarea" /></el-form-item>
      </el-form>
      <template #footer><el-button :disabled="busy" @click="dialogVisible = false; dialog = null">{{ t('cancel') }}</el-button><el-button type="primary" :loading="busy" :disabled="busy" @click="dialog === 'class' ? addClass() : addProperty()">{{ t('create') }}</el-button></template>
    </el-dialog>
  </div>
</template>
