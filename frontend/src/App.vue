<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { VueFlow, type Node, type Edge } from '@vue-flow/core'
import type { Connection, NodeMouseEvent } from '@vue-flow/core'

type OntologyDefinition = { id: string; name: string; namespace: string; description?: string }
type OntologyClass = { id: string; uri: string; label: string; comment: string; superClassUri: string | null }
type OntologyProperty = { id: string; uri: string; label: string; comment: string; kind: 'DATATYPE' | 'OBJECT'; domainUri: string; rangeUri: string }
type OntologyModel = { classes: OntologyClass[]; properties: OntologyProperty[] }

const ontologies = ref<OntologyDefinition[]>([])
const activeOntologyId = ref('')
const ontologyName = ref('Manufacturing Ontology')
const namespace = ref('https://example.org/manufacturing#')
const model = ref<OntologyModel>({ classes: [], properties: [] })
const apiStatus = ref('Connecting')
const busy = ref(false)
const errorMessage = ref('')
const selected = ref<{ type: 'class' | 'property'; id: string } | null>(null)
const dialog = ref<'class' | 'property' | null>(null)
const draftClass = ref({ label: '', comment: '', localName: '' })
const draftProperty = ref({ label: '', comment: '', localName: '', kind: 'OBJECT' as 'DATATYPE' | 'OBJECT', domainUri: '', rangeUri: '' })

const selectedClass = computed(() => selected.value?.type === 'class' ? model.value.classes.find(c => c.id === selected.value?.id) ?? null : null)
const selectedProperty = computed(() => selected.value?.type === 'property' ? model.value.properties.find(p => p.id === selected.value?.id) ?? null : null)
const nodes = computed<Node[]>(() => model.value.classes.map((c, i) => ({
  id: c.id, type: 'default', position: { x: 90 + (i % 3) * 270, y: 90 + Math.floor(i / 3) * 190 },
  data: { label: c.label, uri: c.uri, selected: selected.value?.type === 'class' && selected.value.id === c.id }
})))
const edges = computed<Edge[]>(() => model.value.properties.filter(p => p.kind === 'OBJECT').map(p => ({
  id: p.id, source: model.value.classes.find(c => c.uri === p.domainUri)?.id ?? '',
  target: model.value.classes.find(c => c.uri === p.rangeUri)?.id ?? '',
  label: p.label, type: 'smoothstep', animated: false,
  style: { stroke: '#6687ad', strokeWidth: 1.8 },
  labelStyle: { fill: '#53677f', fontSize: '11px', fontWeight: 600 },
  labelBgStyle: { fill: '#ffffff', fillOpacity: 0.9 }
})).filter(e => e.source && e.target))

function localName(uri: string) { return uri.split(/[\/#]/).filter(Boolean).pop() ?? '' }
function makeUri(name: string) { return namespace.value + name.replace(/[^a-zA-Z0-9_-]/g, '') }
function newId() { return crypto.randomUUID() }
function setError(message: string) { errorMessage.value = message; apiStatus.value = 'Request failed' }

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(path, init)
  if (!response.ok) throw new Error((await response.text()) || response.statusText)
  return response.json() as Promise<T>
}
async function loadOntologies() {
  try {
    ontologies.value = await request<OntologyDefinition[]>('/api/ontologies')
    apiStatus.value = 'Backend connected'
    if (ontologies.value.length) await openOntology(ontologies.value[0].id)
  } catch (e) { setError(e instanceof Error ? e.message : 'Backend unavailable') }
}
async function createOntology() {
  busy.value = true; errorMessage.value = ''
  try {
    const created = await request<OntologyDefinition>('/api/ontologies', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ name: ontologyName.value, namespace: namespace.value, description: '' }) })
    ontologies.value.unshift(created)
    await openOntology(created.id)
  } catch (e) { setError(e instanceof Error ? e.message : 'Could not create ontology') }
  finally { busy.value = false }
}
async function openOntology(id: string) {
  activeOntologyId.value = id
  const ontology = ontologies.value.find(o => o.id === id)
  if (ontology) { ontologyName.value = ontology.name; namespace.value = ontology.namespace }
  try { model.value = await request<OntologyModel>(`/api/ontologies/${id}/model`); selected.value = null; apiStatus.value = 'Backend connected' }
  catch (e) { setError(e instanceof Error ? e.message : 'Could not load model') }
}
async function saveModel() {
  if (!activeOntologyId.value) return
  busy.value = true; errorMessage.value = ''
  try {
    model.value = await request<OntologyModel>(`/api/ontologies/${activeOntologyId.value}/model`, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(model.value) })
    apiStatus.value = 'All changes saved'
  } catch (e) { setError(e instanceof Error ? e.message : 'Could not save model') }
  finally { busy.value = false }
}
function openClassDialog() { draftClass.value = { label: '', comment: '', localName: '' }; dialog.value = 'class' }
function addClass() {
  const local = draftClass.value.localName.trim() || draftClass.value.label.trim().replace(/\s+/g, '')
  if (!draftClass.value.label.trim() || !local) return
  const uri = makeUri(local)
  if (model.value.classes.some(c => c.uri === uri)) { setError('A class with this URI already exists'); return }
  model.value.classes.push({ id: newId(), uri, label: draftClass.value.label.trim(), comment: draftClass.value.comment, superClassUri: null })
  selected.value = { type: 'class', id: model.value.classes.at(-1)!.id }
  dialog.value = null
  void saveModel()
}
function openPropertyDialog() {
  if (model.value.classes.length < 1) { setError('Create at least one class before adding a property'); return }
  draftProperty.value = { label: '', comment: '', localName: '', kind: 'OBJECT', domainUri: model.value.classes[0].uri, rangeUri: model.value.classes[Math.min(1, model.value.classes.length - 1)].uri }
  dialog.value = 'property'
}
function addProperty() {
  const local = draftProperty.value.localName.trim() || draftProperty.value.label.trim().replace(/\s+/g, '')
  if (!draftProperty.value.label.trim() || !local || !draftProperty.value.domainUri || !draftProperty.value.rangeUri) return
  if (draftProperty.value.kind === 'OBJECT' && draftProperty.value.domainUri === draftProperty.value.rangeUri) { setError('Choose different domain and range classes'); return }
  const uri = makeUri(local)
  if (model.value.properties.some(p => p.uri === uri)) { setError('A property with this URI already exists'); return }
  const item: OntologyProperty = { id: newId(), uri, label: draftProperty.value.label.trim(), comment: draftProperty.value.comment, kind: draftProperty.value.kind, domainUri: draftProperty.value.domainUri, rangeUri: draftProperty.value.rangeUri }
  model.value.properties.push(item)
  selected.value = { type: 'property', id: item.id }
  dialog.value = null
  void saveModel()
}
function selectNode(event: NodeMouseEvent) { selected.value = { type: 'class', id: event.node.id } }
function selectEdge(event: { edge: Edge }) { selected.value = { type: 'property', id: event.edge.id } }
function selectProperty(id: string) { selected.value = { type: 'property', id } }
function removeSelected() {
  if (!selected.value) return
  if (selected.value.type === 'class') {
    const cls = model.value.classes.find(c => c.id === selected.value!.id)
    if (cls && model.value.properties.some(p => p.domainUri === cls.uri || (p.kind === 'OBJECT' && p.rangeUri === cls.uri))) { setError('This class is referenced by a property. Remove those properties first.'); return }
    model.value.classes = model.value.classes.filter(c => c.id !== selected.value!.id)
  } else model.value.properties = model.value.properties.filter(p => p.id !== selected.value!.id)
  selected.value = null
  void saveModel()
}
async function exportTurtle() {
  if (!activeOntologyId.value) return
  try {
    const response = await fetch(`/api/ontologies/${activeOntologyId.value}/export`)
    if (!response.ok) throw new Error(await response.text())
    const blob = await response.blob(); const url = URL.createObjectURL(blob)
    const a = document.createElement('a'); a.href = url; a.download = 'ontology.ttl'; a.click(); URL.revokeObjectURL(url)
  } catch (e) { setError(e instanceof Error ? e.message : 'Export failed') }
}
watch(() => selectedClass.value, cls => { if (cls) selected.value = { type: 'class', id: cls.id } })
onMounted(() => { void loadOntologies() })
</script>

<template>
  <div class="app-shell">
    <header class="topbar">
      <div class="brand"><div class="brand-mark">O</div><div><strong>OStudio</strong><small>Enterprise Ontology Studio</small></div></div>
      <div class="top-actions">
        <el-tag :type="apiStatus.includes('connected') || apiStatus.includes('saved') ? 'success' : 'info'" effect="plain">{{ apiStatus }}</el-tag>
        <el-button :disabled="!activeOntologyId" :loading="busy" @click="saveModel">Save model</el-button>
        <el-button type="primary" :disabled="!activeOntologyId" @click="exportTurtle">Export Turtle</el-button>
      </div>
    </header>
    <div class="workspace">
      <aside class="sidebar">
        <div class="side-heading">WORKSPACE</div>
        <div class="nav-item active">◇ Ontology Model</div>
        <div class="side-heading section-gap">ONTOLOGIES</div>
        <el-select v-model="activeOntologyId" placeholder="Select ontology" class="full-width" @change="openOntology">
          <el-option v-for="o in ontologies" :key="o.id" :label="o.name" :value="o.id" />
        </el-select>
        <div class="create-panel">
          <el-input v-model="ontologyName" placeholder="Ontology name" />
          <el-input v-model="namespace" placeholder="Namespace URI" />
          <el-button type="primary" plain class="full-width" :loading="busy" @click="createOntology">＋ New ontology</el-button>
        </div>
        <div class="side-heading section-gap">MODEL ELEMENTS</div>
        <el-button class="full-width add-button" @click="openClassDialog">＋ Add class</el-button>
        <el-button class="full-width add-button" @click="openPropertyDialog">＋ Add property / relation</el-button>
        <div class="element-list">
          <div class="element-caption">CLASSES · {{ model.classes.length }}</div>
          <button v-for="c in model.classes" :key="c.id" class="element-row" :class="{ chosen: selected?.type === 'class' && selected.id === c.id }" @click="selected = { type: 'class', id: c.id }"><span class="class-dot">◇</span>{{ c.label }}</button>
          <div class="element-caption property-caption">PROPERTIES · {{ model.properties.length }}</div>
          <button v-for="p in model.properties" :key="p.id" class="element-row" :class="{ chosen: selected?.type === 'property' && selected.id === p.id }" @click="selectProperty(p.id)"><span class="property-dot">⌁</span>{{ p.label }}<el-tag size="small" effect="plain">{{ p.kind === 'OBJECT' ? 'REL' : 'DATA' }}</el-tag></button>
        </div>
      </aside>

      <main class="canvas-area">
        <div class="canvas-toolbar">
          <div><strong>{{ ontologyName || 'Ontology Canvas' }}</strong><span>Classes are nodes · Object properties are relationships · Datatype properties are attributes</span></div>
          <div class="toolbar-actions"><el-tag effect="plain">{{ model.classes.length }} classes</el-tag><el-tag effect="plain">{{ model.properties.length }} properties</el-tag></div>
        </div>
        <div v-if="!activeOntologyId" class="canvas-empty"><div class="empty-glyph">◇</div><strong>Create or select an ontology</strong><p>Your semantic model will appear here.</p></div>
        <VueFlow v-else :nodes="nodes" :edges="edges" fit-view-on-init class="ontology-flow" @node-click="selectNode" @edge-click="selectEdge">
          <template #node-default="{ data }">
            <div class="concept-node" :class="{ 'node-selected': data.selected }"><span class="node-icon">◇</span><strong>{{ data.label }}</strong><small>owl:Class</small></div>
          </template>
          <template #edge-label="{ label }"><span class="edge-label">{{ label }}</span></template>
        </VueFlow>
      </main>

      <aside class="inspector">
        <div class="side-heading">MODEL INSPECTOR</div>
        <template v-if="selectedClass">
          <div class="inspector-title"><span class="class-dot">◇</span><div><strong>Class</strong><small>owl:Class</small></div></div>
          <el-form label-position="top" size="small" class="inspector-form">
            <el-form-item label="Label"><el-input v-model="selectedClass.label" /></el-form-item>
            <el-form-item label="URI"><el-input v-model="selectedClass.uri" /></el-form-item>
            <el-form-item label="Comment"><el-input v-model="selectedClass.comment" type="textarea" :rows="3" /></el-form-item>
          </el-form>
          <el-button type="primary" class="full-width" :loading="busy" @click="saveModel">Save class</el-button>
          <el-button class="full-width danger-button" @click="removeSelected">Delete class</el-button>
          <div class="inspector-note">A class represents a business concept or entity. Object properties connect classes; datatype properties describe their attributes.</div>
        </template>
        <template v-else-if="selectedProperty">
          <div class="inspector-title"><span class="property-dot">⌁</span><div><strong>{{ selectedProperty.kind === 'OBJECT' ? 'Object property' : 'Datatype property' }}</strong><small>{{ selectedProperty.kind === 'OBJECT' ? 'owl:ObjectProperty' : 'owl:DatatypeProperty' }}</small></div></div>
          <el-form label-position="top" size="small" class="inspector-form">
            <el-form-item label="Label"><el-input v-model="selectedProperty.label" /></el-form-item>
            <el-form-item label="URI"><el-input v-model="selectedProperty.uri" /></el-form-item>
            <el-form-item label="Comment"><el-input v-model="selectedProperty.comment" type="textarea" :rows="2" /></el-form-item>
            <el-form-item label="Domain (Class)"><el-select v-model="selectedProperty.domainUri" class="full-width"><el-option v-for="c in model.classes" :key="c.uri" :label="c.label" :value="c.uri" /></el-select></el-form-item>
            <el-form-item label="Range"><el-select v-if="selectedProperty.kind === 'OBJECT'" v-model="selectedProperty.rangeUri" class="full-width"><el-option v-for="c in model.classes" :key="c.uri" :label="c.label" :value="c.uri" /></el-select><el-select v-else v-model="selectedProperty.rangeUri" class="full-width"><el-option v-for="d in ['string','integer','decimal','boolean','date','dateTime']" :key="d" :label="'xsd:' + d" :value="'http://www.w3.org/2001/XMLSchema#' + d" /></el-select></el-form-item>
          </el-form>
          <el-button type="primary" class="full-width" :loading="busy" @click="saveModel">Save property</el-button>
          <el-button class="full-width danger-button" @click="removeSelected">Delete property</el-button>
        </template>
        <template v-else>
          <div class="inspector-empty"><div class="empty-icon">◇</div><strong>Model overview</strong><p>Select a class or relationship on the canvas, or choose an element from the model tree.</p></div>
          <div class="stat-row"><span>Classes</span><strong>{{ model.classes.length }}</strong></div>
          <div class="stat-row"><span>Object properties</span><strong>{{ model.properties.filter(p => p.kind === 'OBJECT').length }}</strong></div>
          <div class="stat-row"><span>Datatype properties</span><strong>{{ model.properties.filter(p => p.kind === 'DATATYPE').length }}</strong></div>
          <div class="stat-row"><span>Engine</span><strong>Apache Jena</strong></div>
        </template>
      </aside>
    </div>
    <el-alert v-if="errorMessage" class="error-toast" :title="errorMessage" type="error" show-icon closable @close="errorMessage = ''" />
    <el-dialog v-model="dialog" :title="dialog === 'class' ? 'Add class' : 'Add property'" width="480px">
      <el-form v-if="dialog === 'class'" label-position="top">
        <el-form-item label="Class label" required><el-input v-model="draftClass.label" placeholder="e.g. Equipment" /></el-form-item>
        <el-form-item label="URI local name"><el-input v-model="draftClass.localName" placeholder="Equipment (optional)" /></el-form-item>
        <el-form-item label="Comment"><el-input v-model="draftClass.comment" type="textarea" /></el-form-item>
      </el-form>
      <el-form v-else label-position="top">
        <el-form-item label="Property kind"><el-radio-group v-model="draftProperty.kind"><el-radio-button value="OBJECT">Object relation</el-radio-button><el-radio-button value="DATATYPE">Data attribute</el-radio-button></el-radio-group></el-form-item>
        <el-form-item label="Label" required><el-input v-model="draftProperty.label" placeholder="e.g. located at / asset code" /></el-form-item>
        <el-form-item label="URI local name"><el-input v-model="draftProperty.localName" placeholder="Optional" /></el-form-item>
        <el-form-item label="Domain class"><el-select v-model="draftProperty.domainUri" class="full-width"><el-option v-for="c in model.classes" :key="c.uri" :label="c.label" :value="c.uri" /></el-select></el-form-item>
        <el-form-item label="Range"><el-select v-if="draftProperty.kind === 'OBJECT'" v-model="draftProperty.rangeUri" class="full-width"><el-option v-for="c in model.classes" :key="c.uri" :label="c.label" :value="c.uri" /></el-select><el-select v-else v-model="draftProperty.rangeUri" class="full-width"><el-option v-for="d in ['string','integer','decimal','boolean','date','dateTime']" :key="d" :label="'xsd:' + d" :value="'http://www.w3.org/2001/XMLSchema#' + d" /></el-select></el-form-item>
        <el-form-item label="Comment"><el-input v-model="draftProperty.comment" type="textarea" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialog = null">Cancel</el-button><el-button type="primary" @click="dialog === 'class' ? addClass() : addProperty()">Create</el-button></template>
    </el-dialog>
  </div>
</template>