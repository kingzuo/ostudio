# OStudio AI-Native 本体自动构建平台技术方案 V2.0

> 文档状态：方案评审稿  
> 版本：V2.0  
> 日期：2026-12-23  
> 适用仓库：`kingzuo/ostudio`  
> 基线：`main @ 0b2e5c5b1f8e4f39795915d36a88783c7a816f68`  
> 本文性质：架构与产品方案，不代表相关功能已经实现。

## 1. 背景与问题定义

OStudio 已经具备企业本体建模的基础工程能力：UOM 规范化模型、Class/Property/Relationship 可视化编辑、结构约束、RDF/OWL 导入导出、Jena 适配、SHACL 验证、PostgreSQL 持久化、版本快照、审核发布、跨本体依赖，以及面向已发布版本的 Semantic Query Runtime V1。

但现阶段主要生产方式仍是人工创建和维护概念、属性、关系及约束。画布交互解决的是“如何编辑”，并没有充分解决“如何快速得到第一版正确的业务语义模型”。

本方案将 OStudio 从以手工编辑为中心的本体工作台，升级为 **AI-Native Ontology Engineering Platform**：

- 人负责定义业务目标、提供事实依据、判断语义边界和审核关键决策。
- AI 负责资料理解、概念发现、候选模型生成、关系与层次推断、术语归一、差异分析和批量修改。
- 确定性程序负责结构校验、约束验证、引用完整性、冲突检测、版本管理和发布。
- UOM 继续作为唯一正式业务语义事实来源；AI 输出只能先进入 Draft / Proposal，不允许绕过治理流程直接修改已发布模型。

目标不是“让 LLM 随意生成 OWL”，而是建立可追溯、可验证、可审查、可重复运行的本体生产流水线。

## 2. 参考项目调研与可借鉴边界

本方案基于以下公开仓库在 2026-12-23 可读取的 README、模块说明和代码结构进行分析。参考的是其公开设计和实现线索，不表示 OStudio 与其存在合作或代码依赖。

### 2.1 OntoFlow — 数据、本体与应用工作流

仓库：[ThutmoseAI/OntoFlow](https://github.com/ThutmoseAI/OntoFlow)

公开 README 将 OntoFlow 定位为“本体智能应用平台”，而非单纯的本体设计器。其展示的主要链路为：

```text
需求分析 → 数据源表 → 数据处理 → 子图建模 → 本体库 → 本体应用
```

值得借鉴：

1. **工作流而非孤立编辑器**：把需求、数据接入、清洗、建模、入库和应用发布组织成连续步骤。
2. **数据资产目录**：接入数据源后采集表、字段、注释和关联信息，为语义发现提供上下文。
3. **AI 辅助配置**：在工作流节点中用自然语言辅助生成配置和处理逻辑。
4. **模型产物可复用**：同一语义查询能力可供界面、API、Skill 和 MCP 使用。

不直接照搬：

- OntoFlow 的定位包含数据应用、业务运行、推演和孪生等更大范围，超出 OStudio 当前“本体工程与语义治理”的核心边界。
- README 介绍其底层使用自研 OntioGraph。本方案不引入该数据库，也不以替换 Jena/TDB2 为目标。
- 公开仓库当前可见的主要内容是产品 README 和 LICENSE，不能仅凭产品介绍推断所有描述能力均已在公开代码中完整实现。

**OStudio 采纳点**：引入“本体工程工作流”和可插拔的数据/文档输入适配器；暂不建设完整低代码应用、数字孪生和推演平台。

### 2.2 OntoEKG — 从非结构化文本抽取领域本体

仓库：[LiberAI/OntoEKG](https://github.com/LiberAI/OntoEKG)

README 将其描述为 LLM 驱动的领域本体构建流水线，主要分成两个阶段：

1. **Extraction**：从企业文本中识别核心 ontology classes 和 properties。
2. **Entailment**：推断类之间的逻辑层次关系，例如 `rdfs:subClassOf`，再序列化为 RDF。

公开实现以 Jupyter Notebook 形式提供，运行链路包含文本输入、LLM 抽取、层次推断、Turtle 输出和交互式 HTML 可视化。

值得借鉴：

- 将“抽取概念/属性”和“推断分类层次”拆成不同任务，降低单次 Prompt 的复杂度。
- 从文档中识别领域术语、类候选、属性候选和定义。
- 把层次推断作为独立步骤，要求模型给出依据，而不是在一次生成中混合完成全部建模。
- 输出标准化中间结果，再生成 RDF/Turtle。

需要补足的工程能力：

- Notebook 原型不等同于多租户、长任务、可恢复、可审计的企业服务。
- 需要增加证据定位、置信度校准、候选去重、冲突处理、模型版本记录、人工审核和失败重试。
- `subClassOf` 推断不应只依赖 LLM；需要 UOM 规则、术语定义、结构约束和专家审核共同约束。
- 不应让 LLM 直接决定业务事实或生成后即发布。

**OStudio 采纳点**：采用分阶段的文本语义抽取与层次推断流水线；保留每个候选元素的原文证据和推断理由。

### 2.3 nano-ontoprompt — 数据源发现、生成结果管理与审核

仓库：[pku-ontology-system/nano-ontoprompt](https://github.com/pku-ontology-system/nano-ontoprompt)

需要特别区分该仓库当前 `main` 与历史原型：

- 当前 `main` README 说明它是统一平台 UI，部分模块逐步接入；真实后台、登录和服务端权限尚待模块接入。
- 当前本体生成模块说明位于 `apps/platform-web/src/modules/ontology-generation/README.md`。
- 该模块说明明确写出当前没有接后台，数据源、本体和演示页状态保存在浏览器；AI 部分目前使用规则模拟，接真实大模型时替换 `model.ts` 中的 `ai*` 函数。
- 因此本方案将其视为有价值的交互/领域模型原型和流程参考，不把它描述成已经验证的生产级 AI 后端。

该模块公开说明的设计值得借鉴：

1. 数据源页：选择表，生成普通、时序或动态本体，并展示生成过程。
2. 本体管理：管理对象类型、属性、链接、动作、分组、接口和值类型。
3. 生成来源标记：区分手动、AI 起草和本体生成。
4. AI 起草治理：AI 生成的改动转为提案；对象类型的主键、标题和名称需要人工核对后才能批准。
5. 关系识别分类：声明主键、声明外键、码表、画像规则、时序识别、大模型补全和推断等不同来源。
6. 推断关系可确认或驳回；被驳回的关系不参与有效本体关系视图。
7. 保存前检查、差异比较、分支、提案、逐项审阅和合并。
8. 数据源结构变化（drift）进入变化流，提示本体维护者处理。

**OStudio 采纳点**：来源分类、证据/置信度、关系确认/驳回、AI 提案、变更比较、Schema Drift 和审核交互。  
**不照搬点**：其 Foundry 风格的对象类型/动作/接口等资源模型不直接成为 UOM 的强制类型；其当前浏览器本地模拟状态不作为 OStudio 后端实现方案。

### 2.4 参考结论

| 参考项目 | 最有价值的机制 | OStudio 的吸收方式 |
|---|---|---|
| OntoFlow | 端到端工作流、数据资产入口、AI 辅助配置 | 建模工作流编排和输入源管理 |
| OntoEKG | 文本抽取与层次推断分阶段 | 文档到候选 UOM 的生成流水线 |
| nano-ontoprompt | 来源标记、关系推断审核、AI 提案、差异与漂移 | Draft/Proposal 治理、证据和审核界面 |

综合结论：OStudio 不应复制任一项目的完整产品，而应组合三类能力，形成以 UOM 为中心的生成与治理闭环。

## 3. 产品定位与设计原则

### 3.1 产品定位

OStudio 是企业业务语义本体工程平台。V2 的关键升级是增加 AI 本体发现与生成能力，使业务人员能够从业务需求、文档、数据库结构和已有本体快速得到候选模型，并在同一 UOM 体系中治理和发布。

### 3.2 必须保持的架构原则

1. **Top-down First**：业务需求、业务规则和领域知识是主入口。数据库 Schema 发现是辅助路径，不能反过来把数据库结构当作业务语义本身。
2. **UOM Is the Source of Truth**：所有输入源最终映射到 OStudio UOM Draft；正式发布仍以 UOM 为权威。
3. **AI Produces Proposals**：AI 只能生成候选和变更提案，不得直接写入正式发布版本。
4. **Evidence First**：每个候选 Class、Property、Relationship、Constraint 都应尽可能附带来源证据、定位信息和生成理由。
5. **Deterministic Validation**：结构正确性、URI 唯一性、引用完整性、类型兼容、约束检查必须由确定性代码完成，不能只靠 LLM 自评。
6. **Human Review by Risk**：低风险、高证据候选可批量审核；高影响关系、基数、继承、约束和业务规则必须重点审核。
7. **Engine Independence**：生成器输出 UOM Draft，不直接输出/持久化 Jena Model。Jena 仍位于语义引擎适配层。
8. **Reproducibility**：记录输入快照、Prompt 模板版本、模型标识、参数、生成器版本和审核结果。
9. **Incremental Generation**：后续导入新文档或 Schema 时，优先生成差异提案，不重复生成整套模型。
10. **Not a DDD Tactical Generator**：DDD 可作为业务分析方法，但 Aggregate、Entity、Value Object、Domain Event 不成为 UOM 必需类型。

## 4. 目标用户流程

### 4.1 新建本体：Top-down 主流程

```text
创建本体工作空间
  ↓
描述业务目标 / 上传制度、流程、表单、业务术语
  ↓
AI 识别领域范围、业务术语、概念候选
  ↓
生成 Class / Property / Relationship 候选
  ↓
推断层次、关系方向、属性类型及待确认问题
  ↓
UOM Draft 结构化映射
  ↓
确定性校验 + 语义质量检查
  ↓
差异视图 / 证据视图 / 画布预览
  ↓
人工批量审核、修改、合并或拒绝
  ↓
正式 UOM Draft → 现有审核发布流程
```

### 4.2 从数据库发现：Bottom-up 辅助流程

```text
选择数据源 / 上传 Schema
  ↓
采集表、字段、主键、外键、注释、数据类型
  ↓
可选：采集脱敏样例与数据画像
  ↓
规则识别（PK/FK/码表/命名/类型/值重叠）
  ↓
LLM 语义补全（业务名称、定义、候选关系）
  ↓
形成“物理结构 → 业务语义”映射建议
  ↓
生成 UOM Draft Proposal
  ↓
人工确认语义含义和映射关系
```

约束：外键只能作为关系证据之一，不能自动等价为业务 ObjectProperty；表不能自动等价为 Class；字段名不能自动等价为业务属性定义。

### 4.3 已有本体导入与扩展

支持导入 OWL/RDF/Turtle 或其他可映射格式。导入结果先进入临时 UOM Draft，执行命名空间处理、元素映射、重复检测、语义差异和不兼容检查，再由用户决定合并或扩展。不得直接覆盖现有正式版本。

## 5. 目标架构

### 5.1 逻辑架构

```text
┌───────────────────────────────────────────────────────────────┐
│                       Ontology Studio UI                      │
│  业务需求工作台 | 文档/Schema 输入 | 生成任务 | 证据/差异审核   │
│  本体画布 | 批量编辑 | 提案审阅 | 版本与发布                  │
└──────────────────────────────┬────────────────────────────────┘
                               │
┌──────────────────────────────▼────────────────────────────────┐
│                 Ontology Generation Application               │
│  Generation API | Job Orchestrator | Draft/Proposal Service   │
│  Source Registry | Evidence Store | Review Integration        │
└──────────────┬───────────────────────────────┬────────────────┘
               │                               │
┌──────────────▼───────────────┐  ┌────────────▼────────────────┐
│       Input Adapters         │  │     Generation Pipeline      │
│  Business Brief / Markdown  │  │  1 Scope & Term Extraction    │
│  PDF / DOCX / HTML           │  │  2 Concept & Property Mining  │
│  DB Schema / OpenAPI         │  │  3 Relationship Discovery     │
│  OWL / RDF / Turtle          │  │  4 Hierarchy & Type Inference │
│  Existing UOM                │  │  5 Definition Enrichment      │
└──────────────┬───────────────┘  │  6 Candidate Dedup/Alignment  │
               │                  │  7 UOM Draft Assembly         │
               │                  └────────────┬─────────────────┘
               │                               │
               └──────────────┬────────────────┘
                              ▼
┌───────────────────────────────────────────────────────────────┐
│                  Evidence & Validation Layer                  │
│  Source Evidence | Confidence | Provenance | Conflict Check   │
│  UOM Structural Validation | Constraint Validation | SHACL    │
│  Semantic Quality Rules | Duplicate & Cycle Detection        │
└──────────────────────────────┬────────────────────────────────┘
                               ▼
┌───────────────────────────────────────────────────────────────┐
│                    UOM Draft / Proposal                       │
│  Candidate Model | Change Set | Review State | Audit Trail     │
└──────────────────────────────┬────────────────────────────────┘
                               ▼
┌───────────────────────────────────────────────────────────────┐
│             Existing UOM Governance & Publication             │
│  Review → Approve → Immutable Version → Jena RDF/OWL/TDB2      │
└──────────────────────────────┬────────────────────────────────┘
                               ▼
┌───────────────────────────────────────────────────────────────┐
│           Semantic Query Runtime / Future Agent / MCP          │
└───────────────────────────────────────────────────────────────┘
```

### 5.2 模块职责

| 模块 | 职责 | 不负责 |
|---|---|---|
| Source Registry | 管理输入源、连接配置、来源元数据、访问权限 | 不定义业务语义 |
| Document Ingestion | 文档解析、分段、页码/段落定位、术语索引 | 不直接修改 UOM |
| Schema Discovery | 表/字段/PK/FK/类型/注释采集及画像 | 不把物理结构直接认定为业务模型 |
| Ontology Generation Orchestrator | 生成任务编排、状态、重试、取消、进度 | 不承担领域模型权威性 |
| LLM Provider Port | 对接可配置模型服务，统一结构化输出 | 不把模型厂商 SDK 暴露到 UOM |
| Extraction Pipeline | 术语、概念、属性、关系、定义和规则候选抽取 | 不直接发布 |
| Alignment & Dedup | 候选与现有 UOM 对齐、同义项识别、冲突分析 | 不自动覆盖已有语义 |
| UOM Draft Assembler | 将候选结果组装成合法 UOM 草稿和变更集 | 不直接操作 Jena Model |
| Evidence & Provenance | 记录来源、证据片段、推断路径、模型与 Prompt 版本 | 不以置信度替代审核 |
| Validation Engine | UOM 结构校验、语义规则、SHACL 映射验证 | 不依赖 LLM 判定结构正确 |
| Review Workspace | 证据查看、差异比较、批量接受/修改/拒绝 | 不绕过既有发布流程 |

### 5.3 与现有技术栈的关系

保持现有模块化单体，不为 AI 功能过早拆分微服务：

- Backend：Java 21 + Spring Boot 3.4.x。
- Frontend：Vue 3 + TypeScript + Element Plus + Vue Flow。
- 持久化：PostgreSQL 保存生成任务、来源、证据、Draft/Proposal 和治理记录。
- 语义层：现有 UOM、Semantic Ports、Apache Jena Adapter、TDB2 投影保持不变。
- 文档解析：通过接口适配器接入 Java 可用解析库；解析能力与生成器解耦。
- 模型调用：新增 LLM Provider Port，支持 OpenAI-compatible API 等提供方；模型配置、密钥和超时在服务端管理。
- 后台任务：第一阶段可用 Spring 的异步任务/持久化 Job 表；当吞吐和任务时长证明有需要时，再引入独立队列/Worker。
- 不要求引入 Python 服务作为前置条件。若后续某类文档解析或模型算法确实更适合 Python，可通过稳定接口独立适配，而非把 UOM 逻辑迁出 Java。

## 6. 本体生成流水线设计

### 6.1 阶段 0：输入归档与范围界定

输入：
- 业务目标描述、领域范围、组织/业务边界。
- 文档、制度、流程、表单、术语表。
- 可选数据库 Schema、API 定义和现有本体。

处理：
- 为每个输入生成 sourceId、内容摘要、版本/哈希、权限范围。
- 文档解析后保留页码、章节、段落、表格坐标等定位信息。
- 让用户确认业务范围、排除范围、目标粒度和建模目的。
- 对大型文档先做目录和章节筛选，避免无差别全文塞入上下文。

输出：Generation Context，不包含任何已确认 UOM 变更。

### 6.2 阶段 1：领域术语与概念发现

从文档中提取：
- 业务术语、别名、缩写、定义。
- 业务对象候选（Class Candidate）。
- 业务活动/事件候选（仅在 UOM 语义类型支持且确有必要时映射）。
- 角色、组织、主体、资源、凭证、状态等概念线索。
- 每个候选的原文证据和上下文。

术语发现先于 Class 生成，防止模型把同一概念的不同叫法生成多个类。

输出示例：

```json
{
  "candidateId": "cand-class-001",
  "kind": "CLASS",
  "preferredLabel": "纳税人",
  "aliases": ["纳税主体", "纳税义务人"],
  "definition": "依法承担纳税义务的单位或个人",
  "evidence": [
    {
      "sourceId": "src-policy-001",
      "location": "第2章/第3条",
      "quote": "依法负有纳税义务的单位和个人为纳税人"
    }
  ],
  "confidence": 0.94,
  "generationMethod": "LLM_EXTRACTION"
}
```

以上为候选结构示例，不是对任何具体税法定义的法律结论。

### 6.3 阶段 2：属性发现与类型推断

对每个 Class 候选提取：
- 属性名称、业务定义、别名。
- 建议数据类型、单位、枚举值和格式。
- 是否必填、是否唯一、是否敏感等约束线索。
- 属性归属的证据。
- 是否可能为共享属性或值类型。

数据类型推断采用多证据策略：文档定义、字段类型、样例格式和领域规则共同参与。LLM 只能给出建议；最终 UOM 类型必须通过类型映射和验证规则。

### 6.4 阶段 3：关系发现

关系候选来源：
- 文档中的“属于、拥有、提交、关联、依据、生成、支付、审核”等语义表达。
- 数据库外键、连接表、字段命名和数据画像。
- 已有 UOM 中的关系模式。
- 模型推断的隐含关系。

每条关系候选至少包含：
- Domain 候选与 Range 候选。
- 关系名称、自然语言定义和方向说明。
- 基数建议（未知时保持未知，不强行猜测）。
- 来源类型：文档明确声明、数据库外键、规则推断、LLM 推断、人工录入。
- 原始证据、推断理由和置信度。
- 冲突与待确认问题。

**重要规则**：关系方向、基数、传递性、对称性等语义属性属于高风险决策。数据库 FK 只能作为结构证据，不能自动确定业务关系的名称和语义方向。

### 6.4.1 UOM V1 单继承硬约束

当前 UOM V1 的 OntologyClass 只有一个 superClassUri，明确采用单继承。生成器不得输出多个父类，也不得通过扩展候选 JSON 绕过 UOM 限制。

- 每个 Class 最多保留一个 superclass 候选；没有充分证据时 superClassUri 为空。
- 若模型提出多个互相竞争的父类，全部保留为候选证据并标记 NEEDS_REVIEW，不得静默择一，也不得写入多个父类。
- 确定性校验必须检查父类 URI 存在、不能指向自身、不能形成继承环，并检查候选层级与当前 UOM 语义是否冲突。
- Phase 1 只接受符合单继承约束的 ChangeSet。多重继承属于未来 UOM Schema Migration，必须同步评估编辑器、层次校验、RDF 导入导出和历史快照兼容性，不属于本 MVP。

### 6.5 阶段 4：层次与语义类型推断

参考 OntoEKG 的 Extraction / Entailment 分阶段方式，独立执行：
- 候选 Class 的上位概念建议。
- `subClassOf` 候选关系。
- 同义词、近义词和重复概念识别。
- 概念粒度过细/过粗提示。
- 循环继承、互斥定义和层次冲突检测。

推断依据必须可解释。无充分证据时输出“待确认”，而不是强制构建继承关系。

### 6.6 阶段 5：候选对齐与去重

将候选与当前 UOM Draft、已发布版本及其依赖本体进行对齐：
- URI/稳定标识精确匹配。
- preferred label、aliases 和定义语义匹配。
- 属性类型、Domain/Range、约束和上下文比较。
- 检测同名异义、异名同义、重复关系和定义冲突。
- 给出操作建议：CREATE、UPDATE、MERGE、LINK、SKIP、NEEDS_REVIEW。

任何 UPDATE/MERGE 都必须生成差异，不允许静默覆盖正式语义。

### 6.7 阶段 6：UOM Draft 组装

生成器的最终输出是 UOM Draft Change Set，而不是直接写入 RDF/OWL。

Change Set 包含：
- 新增/修改/删除的 Class、Property、Relationship、Constraint。
- 每个元素的来源、证据、生成方法、置信度和审核状态。
- 与目标 UOM 版本的基线关系。
- 需要人工确认的问题。
- 校验结果与质量报告。

Draft Assembler 必须使用现有 UOM 领域模型和校验服务，禁止维护第二套与 UOM 不一致的“AI 本体模型”。

### 6.8 阶段 7：验证与质量门禁

分为确定性检查与辅助语义检查。

确定性检查：
- UOM Schema/类型/必填字段合法。
- URI 唯一，引用对象存在。
- Domain/Range 引用有效。
- Property 类型与约束兼容。
- 继承关系无环。
- 依赖本体版本锁定有效。
- SHACL 投影可生成并通过结构检查。
- 发布规则、权限和审核流程满足现有要求。

辅助语义检查：
- Class 定义是否清晰、是否重叠。
- Property 是否缺少业务定义。
- Relationship 名称是否能表达方向和业务含义。
- 证据是否充分、是否互相矛盾。
- 是否存在重复概念、过度建模或不合理层次。
- 是否存在把物理表/字段误当业务概念的风险。

语义检查结果是审阅建议，不可代替确定性校验或人工批准。

### 6.9 UOM V1 映射边界与生成规则

生成器必须按现有 UOM 字段组装候选，不得创造看似合法但当前模型无法持久化的字段。下表是 Phase 1 的最小映射契约；候选 JSON 中的推断信息可以暂存，但应用到 Draft 前必须投影为当前 UOM 支持的字段。

| 候选类型/字段 | 当前 UOM 目标字段 | 证据要求 | 自动建议边界 |
|---|---|---|---|
| Class 名称 | OntologyClass.label | 至少一个术语出现位置或明确业务定义 | 可建议；最终由审核者确认 |
| Class 描述/定义 | comment / definition | 原文定义或可定位的多句上下文 | 可生成候选，不得把模型推断伪装成原文 |
| Class 别名 | synonyms | 文档中的别称、缩写或人工确认 | 可建议，冲突时 NEEDS_REVIEW |
| Class 适用范围 | scope | 明确适用条件或业务边界 | 证据不足保持空值 |
| Class 示例 | examples | 来源中的实例或人工提供的例子 | 不得虚构真实业务实例 |
| Class 父类 | superClassUri | 明确分类依据及父类定义 | 单继承；多候选必须 NEEDS_REVIEW |
| Property 类型 | DATATYPE / OBJECT | 定义、字段类型或关系端点证据 | 类型冲突必须人工审核 |
| Property 名称/定义/别名 | label / definition / synonyms / comment | 术语或属性语义原文 | 可建议，不得仅凭字段名生成确定定义 |
| Property Domain / Range | domainUri / rangeUri | 业务上下文、明确关系语句；FK 仅为辅助证据 | 不得仅凭 FK 自动确认业务语义 |
| Property inverse / OWL characteristics | 当前 UOM 对应属性字段 | 明确、可追溯的语义证据 | 无证据保持未知；不得由常见模式臆造 |
| Constraint | OntologyConstraint 当前字段 | 明确的目标类、目标属性和约束语义 | 仅映射 V1 支持的 kind；跨属性表达式、SPARQL 约束和业务规则不得伪装成 UOM Constraint V1 |

Constraint V1 仅支持 REQUIRED、MIN_COUNT、MAX_COUNT、DATATYPE、CLASS、PATTERN、MIN_LENGTH、MAX_LENGTH、MIN_INCLUSIVE、MAX_INCLUSIVE，且必须明确 targetClassUri 与 targetPropertyUri。无法映射到这些字段的复杂规则进入待确认事项或未来 Rule Model，不得写入 Constraint V1。基数、必填性、唯一性及 OWL characteristics 没有明确证据时保持 UNKNOWN。

## 7. 证据、置信度与来源治理

### 7.1 来源类型建议

`MANUAL`、`BUSINESS_DOCUMENT`、`DATABASE_SCHEMA`、`DATA_PROFILE`、`API_SCHEMA`、`EXISTING_ONTOLOGY`、`RULE_INFERENCE`、`LLM_INFERENCE`。

### 7.2 证据模型建议

每条证据至少记录：
- sourceId、sourceType、sourceVersion/hash。
- 定位：文件名、页码、章节、段落、表名、字段名或 API 路径。
- 原文片段/结构化事实（按权限控制保存）。
- 证据与候选元素之间的关系（EXPLICIT、SUPPORTS、CONTRADICTS、DERIVED_FROM）。
- 提取时间、解析器版本。

### 7.4 原始文件、证据片段与访问控制

PostgreSQL 不承担大型原始文档或全文内容仓库的职责。建议采用受控对象存储保存原始文件和必要的解析产物，数据库只保存元数据、内容哈希、对象引用、版本、租户/工作空间归属、访问策略和保留状态。对象存储必须使用私有桶/私有容器，不向浏览器或模型服务暴露永久公开 URL。

- SourceAsset 保存文件名、媒体类型、大小、SHA-256、上传者、工作空间、版本、对象存储 key、访问策略和保留期限。
- SourceDocument.extractedTextRef 指向受控解析产物；Evidence 只保存完成审阅所需的最小片段、页码/段落/JSONPath/表字段定位及其哈希，不复制整份原文。
- 读取证据或原始文件时必须重新执行当前用户的工作空间权限检查；不能因为生成任务曾经有权访问，就永久授予证据访问权。
- 删除源文件、撤销授权或到达保留期限时，按策略删除原始文件和可重建的全文解析产物；保留必要的审计元数据与哈希，但不得继续展示已失去授权的原文片段。
- 若法律保全或审计策略要求保留，必须记录保留依据、期限和授权主体；删除操作应形成审计事件。
- 模型调用前重新校验数据分类、脱敏策略和供应商允许范围。默认不把原始文件整体发送给外部模型，只发送完成当前步骤所需的最小文本片段。
- Phase 1 仅支持 Markdown 与纯文本输入，先把解析、分段和定位契约做稳定；PDF/DOCX 解析放入后续阶段，避免 MVP 同时引入复杂文件解析与语义生成两类不确定性。

### 7.3 置信度策略

置信度不是模型随口给出的一个数字。系统应结合：
- 证据是否明确、是否多源一致。
- 是否来自显式定义、PK/FK 等结构声明，还是纯 LLM 推断。
- 不同证据是否冲突。
- 候选与现有 UOM 是否一致。
- 历史人工接受/驳回结果（未来可用于校准）。

初期可以采用规则分档（HIGH / MEDIUM / LOW）并保留模型原始分数；在有足够人工反馈数据后再校准概率。不得将单一分数直接等价为自动批准。

## 8. 审核与交互设计

在现有本体工作台内增加“AI 生成”入口和“生成任务/审核工作区”，不另造一套平行的本体编辑器。

### 8.1 生成入口

- **从业务需求生成**：输入业务描述，上传参考文档。
- **从资料补充模型**：在现有本体上增加文档/规则，生成差异。
- **从数据库发现**：连接数据源或上传 Schema，生成映射建议。
- **从已有本体导入**：导入 RDF/OWL 并进行 UOM 对齐。

### 8.2 生成任务状态

`CREATED → RUNNING → VALIDATING → DRAFT_READY → REVIEWING → APPROVED / REJECTED / CANCELLED / FAILED`

任务需要显示当前阶段、输入源、生成耗时、模型信息、错误摘要和重试入口。长任务不能依赖浏览器保持打开。

### 8.3 审核工作区

采用列表 + 差异 + 证据 + 画布联动：
- 左侧：候选元素分类和待处理计数。
- 中间：候选定义、属性、关系、Domain/Range、层次。
- 右侧：来源证据、定位、推断理由、置信度和冲突。
- 画布：可视化新增/修改/删除的影响范围。
- 操作：接受、编辑后接受、拒绝、合并到已有概念、标记待确认、批量处理。

批量接受只对通过结构验证、无高风险冲突且证据达到策略门槛的低风险项目开放。高风险项必须逐项确认。

### 8.5 AI Proposal Review 与正式本体发布审核必须分离

本方案中的 Candidate/ChangeSet 审核是生成域内的提案审核，不是现有 Ontology Workflow 的 APPROVED。两者作用不同，不能共用一个含义模糊的 APPROVED 状态。

1. AI Review 决策只决定某个 ChangeSet 是否允许应用到可编辑 UOM Draft；它不批准发布，也不创建不可变版本。
2. apply-to-draft 必须检查调用者权限、目标 Workspace 当前状态为 DRAFT、ChangeSet 尚未应用、baseVersion/optimistic-lock version 与当前版本一致，并在一个数据库事务中完成 UOM 校验和 Draft 更新。
3. 若 Workspace 处于 IN_REVIEW 或其他非 DRAFT 状态，拒绝应用并返回明确的状态冲突；不得因 AI 审核通过而自动重置或绕过现有 Workflow。
4. 若生成期间 Draft 已变化，应用时返回版本冲突。系统应基于最新 Draft 重新执行 alignment 并生成新的 ChangeSet，不能覆盖他人的修改或把旧 ChangeSet 强行 rebase。
5. 应用成功后，工作空间仍处于 DRAFT；用户必须继续使用现有 submit → IN_REVIEW → APPROVED → publish 流程。只有正式 Workflow 的审核批准才能允许发布。
6. ChangeSet 被拒绝、取消、过期或应用冲突时，保留决策、操作者、时间、原因、候选和证据审计；不得静默清理。

建议将状态明确区分为 GenerationJob 状态、Candidate/ChangeSet 审核状态和现有 Ontology Workflow 状态，避免用同一状态字段表达三个生命周期。

### 8.4 关系审核交互

借鉴 nano-ontoprompt 的关系来源分类和确认/驳回思想：
- 明确声明的关系与推断关系使用不同来源标识。
- 显示 Domain、Range、方向、关系定义、基数建议。
- 展示证据链和生成方式。
- 支持确认、驳回、改名、调整端点、标记不确定。
- 驳回记录保留在审核历史中，但不进入有效 UOM。

## 9. 核心数据结构建议

第一阶段优先复用现有 UOM 与版本/审核模型，新增生成域数据，不在 UOM 中混入模型调用细节。

建议新增的持久化实体：

| 实体 | 关键字段 | 用途 |
|---|---|---|
| GenerationJob | id, ontologyId, baseVersion, mode, status, createdBy, modelProfile, promptVersion | 生成任务 |
| SourceAsset | id, type, name, versionHash, metadata, accessPolicy | 输入源登记 |
| SourceDocument | id, sourceId, parserVersion, extractedTextRef, status | 文档解析记录 |
| Evidence | id, sourceId, locator, quoteOrFact, relationType | 候选依据 |
| CandidateElement | id, jobId, elementKind, candidatePayload, confidenceBand, status | 候选 UOM 元素 |
| CandidateEvidenceLink | candidateId, evidenceId, role | 候选与证据关联 |
| GenerationChangeSet | id, jobId, baseVersion, uomDelta, validationReport | UOM 变更集 |
| ReviewDecision | id, candidateId/changeId, reviewer, decision, comment, timestamp | 审核决策 |
| ModelInvocation | id, provider, model, promptVersion, parameters, usage, latency, status | 模型调用审计 |

注意：
- 候选元素可用 JSONB 暂存，但正式接受时必须映射为现有 UOM 类型。
- UOM 本体元素不应直接持有 API Key、Prompt 内容、模型 Token 统计等 AI 基础设施字段。
- 证据内容要遵循文档权限和敏感数据策略；可保存加密内容或受控引用，不应无条件复制原始文档。
- GenerationJob 必须绑定 baseVersion，审核时检测基线是否变化；发生并发变更时重新对齐，不能覆盖新版本。

## 10. API 草案

以下是建议的 REST 契约草案，最终以现有 Spring Controller 风格和错误模型为准：

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/ontologies/{id}/generation-jobs` | 创建生成任务 |
| GET | `/api/ontologies/{id}/generation-jobs` | 查询任务列表 |
| GET | `/api/generation-jobs/{jobId}` | 查询任务状态/阶段 |
| POST | `/api/generation-jobs/{jobId}/cancel` | 取消任务 |
| GET | `/api/generation-jobs/{jobId}/candidates` | 查询候选元素 |
| GET | `/api/generation-jobs/{jobId}/evidence/{candidateId}` | 查询候选证据 |
| GET | `/api/generation-jobs/{jobId}/changes` | 查看变更集 |
| POST | `/api/generation-jobs/{jobId}/validate` | 重新执行校验 |
| POST | `/api/generation-jobs/{jobId}/review-decisions` | 提交审核决策 |
| POST | `/api/generation-jobs/{jobId}/apply-to-draft` | 将通过审核的变更应用到当前 Draft |

所有写接口必须执行 RBAC、任务归属、基线版本和状态校验。apply-to-draft 只能修改可编辑 Draft，之后仍走现有 Review / Publish 流程。

### 10.1 任务可靠性与 API 契约补充

- 创建任务支持 Idempotency-Key；相同用户、工作空间和 key 的重复请求返回同一任务，不重复启动模型调用。
- 候选、证据和变更集列表使用稳定排序与游标/页码分页；响应包含 total/nextCursor 或等价分页元数据，排序键必须包含稳定 ID，避免翻页重复或遗漏。
- 阶段级重试与整任务重跑分开：阶段重试复用已成功且输入哈希未变化的中间产物；整任务重跑创建新的 attempt，保留原任务、失败原因和产物关联。
- 任务状态事件至少包含 jobId、attempt、stage、status、progress、occurredAt、errorCode、retryable；客户端断线后可通过查询接口恢复状态，不依赖长连接存活。
- 定义统一错误码类别：VALIDATION_ERROR、SOURCE_ACCESS_DENIED、SOURCE_NOT_FOUND、MODEL_TIMEOUT、MODEL_RATE_LIMITED、MODEL_OUTPUT_INVALID、BASE_VERSION_CONFLICT、WORKSPACE_NOT_DRAFT、CANCELLED、INTERNAL_ERROR；错误响应标明 retryable 与可供用户理解的摘要，不泄露密钥或原始敏感内容。
- 设置整任务超时、单阶段超时、模型调用超时、最大重试次数、Token/成本预算、并发任务上限和每工作空间配额；达到预算时进入可解释的 FAILED 或 NEEDS_ATTENTION 状态，不无限重试。
- 候选/证据/ChangeSet 写入以 jobId + attempt + candidateId 等稳定键保证幂等；apply-to-draft 另设一次性应用标识，并在事务中防止重复应用。
- 取消任务应协作式停止后续阶段；已经完成的中间产物保留并标记状态，不把取消误报为失败。

## 11. Prompt 与模型编排

不使用一个超长 Prompt 完成整套本体生成。按任务拆分 Prompt，并强制结构化输出。

建议任务模板：
1. `domain-scope`：业务范围、边界、核心问题。
2. `term-extraction`：术语、别名、定义、证据。
3. `class-candidate`：Class 候选及定义。
4. `property-candidate`：属性候选、类型建议、定义。
5. `relationship-candidate`：关系端点、方向、定义、证据、待确认问题。
6. `hierarchy-entailment`：上位概念和 subClassOf 建议。
7. `alignment`：与现有 UOM 对齐、重复和冲突。
8. `quality-review`：语义质量审阅和风险提示。

每个 Prompt 要求：
- 只依据输入证据；区分原文事实与模型推断。
- 证据不足时输出 UNKNOWN / NEEDS_REVIEW。
- 不得臆造基数、约束、业务规则或法定定义。
- 输出符合 JSON Schema 的结构化对象。
- 对每个候选提供 evidenceRefs 和 reasoningSummary。
- 由服务端进行 JSON Schema 校验、重试和规范化。

模型可配置，不绑定某一家供应商。模型调用统一经过 LLM Provider Port，并设置超时、重试、Token 限额、成本统计和敏感信息处理策略。

## 12. 安全、权限与审计

- 文档、Schema 和样例数据遵循工作空间权限；模型调用前执行脱敏策略。
- API Key 只保存在服务端安全配置中，前端不接触密钥。
- 对外部模型发送数据时记录 provider/model、数据分类、策略版本和调用人。
- 默认不将原始生产数据样例发送给模型；优先使用 Schema、注释和经批准的脱敏样例。
- 所有生成、审核、接受、拒绝、应用 Draft、发布操作写入审计。
- 生成器不得调用任意工具或执行生成代码；第一阶段只允许受控的文档解析和只读 Schema 访问。
- 任务取消、失败和重试必须幂等，避免重复写入候选或重复应用变更。
- 文档中可能包含 Prompt Injection；解析内容一律作为不可信业务数据，不得覆盖系统 Prompt 或授权边界。

## 13. 分阶段实施路线

### Phase 0：方案与契约冻结

- 明确 UOM 当前 Class、Property、Relationship、Constraint 的完整字段映射。
- 定义 CandidateElement、Evidence、ChangeSet JSON Schema。
- 明确生成任务状态、错误码、基线版本策略。
- 建立一套小型领域文档测试集和人工标注基准。

交付：本方案评审、接口契约、测试语料。

### Phase 1：Top-down 文档生成 MVP（优先级最高）

- 输入业务描述和 Markdown/纯文本文件；PDF/DOCX 延后到解析适配器成熟后。

- 文档解析和证据定位。
- 术语/概念/属性抽取。
- 关系候选生成与层次推断。
- UOM Draft Change Set。
- 结构校验、证据查看、审核和应用 Draft。
- AI 结果不直接发布。

验收目标：用一个中等规模业务领域的业务说明材料，生成可审核的第一版 UOM 草稿；审核者能追溯每个主要元素的依据，并能通过批量操作显著减少手工录入。

### Phase 2：Schema Discovery 与语义映射

- 数据库只读连接或 Schema 文件导入。
- PK/FK、字段类型、注释、连接表和数据画像发现。
- 物理表/字段到 UOM Class/Property 的映射建议。
- 结构证据与 LLM 补全分层展示。
- Schema Drift 检测与差异提案。

### Phase 3：增量生成与本体对齐

- 新资料导入后只生成变化候选。
- 与现有 UOM 和依赖本体做语义对齐。
- 同义词/重复概念合并建议。
- 历史审核反馈用于候选排序和置信度校准。

### Phase 4：多源协同与 Agent 辅助建模

- 文档 + Schema + API + 已有本体联合生成。
- 自然语言连续修改本体草稿。
- Agent 通过受控工具读取本体和生成任务上下文。
- 未来可开放只读 MCP 查询；写入仍通过有权限的 Draft/Proposal 工作流。

## 14. MVP 验收指标

首个版本不以“生成了多少节点”作为唯一指标，重点衡量可用性和人工节省：

1. **结构有效率**：生成的 UOM Draft 通过确定性结构校验的比例。
2. **概念准确率**：人工标注集上 Class/Property 候选的 Precision / Recall。
3. **关系准确率**：关系端点、方向和语义名称分别评估，不把它们合并成一个分数。
4. **证据覆盖率**：关键候选能提供可定位证据的比例。
5. **审核接受率**：按候选类型、来源和置信度分层统计。
6. **人工时间节省**：与纯手工创建同等范围本体的时间对比。
7. **增量质量**：已有模型基础上补充资料时，重复候选和错误覆盖比例。
8. **可复现性**：同一输入快照、生成器版本和参数能定位对应生成记录。

建议先建立税务管理等真实业务领域的标注集作为试点；不要用单一演示 Prompt 的效果代替系统性验收。

### 14.1 Phase 1 Gold Benchmark 与可执行验收门槛

Phase 1 建立固定、版本化的领域标注集（Gold Set），至少覆盖一组真实业务材料及其人工标注的 Concepts、Properties、Relationships、Definitions、Evidence Locators。标注集需记录材料版本、标注规范、标注者和争议裁决结果；评估时固定输入快照和生成配置。

评估口径必须分开报告：

1. 候选召回率：Gold 中应识别的概念/属性/关系有多少进入候选集，衡量漏检。
2. 审核后准确率：被审核接受并应用到 Draft 的元素中，有多少符合 Gold 语义，衡量错误接受。
3. 关系质量：Domain、Range、方向、关系标签分别计分，不以单一关系 F1 掩盖端点或方向错误。
4. 证据定位准确率：证据是否真实存在、是否支持候选、页码/段落/字段定位是否正确。
5. 结构有效率：ChangeSet 通过确定性 UOM 校验的比例；这是硬门槛，目标为 100%，任何结构非法项不得应用。
6. 人工节省：由领域专家对同一范围任务分别执行纯手工建模与 AI 生成后审核，记录有效工作时间和返工时间，报告中位数及样本量。

首轮试点建议至少双人独立标注并对分歧裁决。先建立基线再设定模型质量阈值，不在没有标注数据时虚构 Precision/Recall 承诺。高风险关系端点、继承、基数、约束和 OWL characteristics 不允许仅凭分数自动接受；结构有效率未达 100% 时不得进入应用 Draft 阶段。

Phase 1 输入范围收敛为业务描述 + Markdown/纯文本文件。PDF、DOCX、数据库连接和数据样例推迟到后续阶段，分别验收解析质量、权限和数据治理。

## 15. 主要风险与应对

| 风险 | 表现 | 应对 |
|---|---|---|
| 幻觉与臆造 | 模型补出材料中没有的关系或定义 | 证据强制关联、UNKNOWN、人工审核 |
| 过度建模 | 将表、字段、流程步骤都生成 Class | Top-down 范围约束、粒度规则、去重 |
| 语义误合并 | 同名异义或异名同义处理错误 | 定义/上下文对齐，合并操作需审核 |
| 关系方向错误 | Domain/Range 反转、FK 被误当业务关系 | 方向证据、关系审核和端点验证 |
| 层次错误 | 不恰当 subClassOf、循环继承 | 独立推断、确定性无环校验 |
| 版本冲突 | 生成期间 Draft 已被其他人修改 | baseVersion 检查、重新对齐和冲突解决 |
| 数据泄露 | 企业文档/样例外发 | 脱敏、权限、模型策略和审计 |
| 模型供应商锁定 | Prompt/SDK 绑定单一模型 | Provider Port、结构化契约和模型评测 |
| 伪自动化 | UI 看似生成，实际规则/样例模拟 | 生产模型调用、端到端集成测试和清晰标注 |

## 16. 与现有 OStudio 文档及实现的关系

本方案是生成能力的扩展设计，不推翻现有架构：

- `docs/ARCHITECTURE.md`：现有总体架构继续有效；本方案补充 Ontology Generation Application。
- `docs/UOM-SPECIFICATION.md`：UOM 继续作为规范化模型；本方案新增候选与证据的暂存模型，不把模型元数据塞入 UOM。
- `docs/DOMAIN-MODEL.md`：现有本体领域类型继续有效；生成域作为独立应用/治理子域。
- `docs/WORKFLOW.md`：现有审核发布流程继续作为正式发布门禁；AI 生成先形成 Proposal/Change Set。
- `docs/PERSISTENCE.md`：PostgreSQL 继续保存事实数据；新增生成任务、来源、证据和审核记录。
- `docs/SEMANTIC-QUERY-RUNTIME-V1.md`：Runtime 消费已发布 UOM，不消费未经审核的 AI 候选作为权威上下文。

第一阶段只新增生成与审核能力，不要求重构现有 UOM、Jena、TDB2、版本、依赖或 Runtime。

## 17. 参考资料

1. OntoFlow — [https://github.com/ThutmoseAI/OntoFlow](https://github.com/ThutmoseAI/OntoFlow)，重点参考 README 中的数据摄取、数据资产、本体建模工作流和 AI 辅助配置。
2. OntoEKG — [https://github.com/LiberAI/OntoEKG](https://github.com/LiberAI/OntoEKG)，重点参考 README 与 notebook 中的 Extraction / Entailment 分阶段本体构建思路。
3. nano-ontoprompt — [https://github.com/pku-ontology-system/nano-ontoprompt](https://github.com/pku-ontology-system/nano-ontoprompt)，重点参考 `apps/platform-web/src/modules/ontology-generation/README.md`、`api.ts`、`om/model.ts` 中的来源标记、候选关系审核、AI 提案和变更治理设计。注意当前 main 的模块边界和模拟实现说明。
4. OStudio — [https://github.com/kingzuo/ostudio](https://github.com/kingzuo/ostudio)，基于现有 main 分支架构与 UOM 规范。

---

## 附录 A：一句话产品定义

**OStudio：以 UOM 为权威语义核心，通过 AI 从业务知识与企业数据中自动发现、生成和演进本体，并通过证据、验证、审核和版本治理，将候选语义转化为企业可复用的正式语义资产。**
