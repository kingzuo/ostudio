# OStudio

**企业本体工程平台（Enterprise Ontology Studio）**，用于自顶向下定义、治理和服务企业业务语义。

OStudio 的核心不是把数据库表简单转换成 RDF，也不是生成一套完整的 DDD 战术模型，而是让企业从业务语义出发，规范地定义概念、属性、关系和约束，再通过版本治理与语义查询，为业务应用和 AI Agent 提供可信、可追溯的语义上下文。

- English: [README.md](README.md)
- 产品定位：[PRODUCT-OVERVIEW.md](docs/PRODUCT-OVERVIEW.md)
- 已实现功能：[FEATURES.md](docs/FEATURES.md)
- 产品路线图：[ROADMAP.md](docs/ROADMAP.md)
- 技术架构：[ARCHITECTURE.md](docs/ARCHITECTURE.md)

## 核心设计原则

1. **UOM 是业务语义的权威模型。** Unified Ontology Model 是 OStudio 自主定义的、与具体语义引擎无关的规范化企业业务语义模型。
2. **自顶向下是主线。** 先理解业务、定义语义，再关联数据库/API 等实际数据源。自底向上的 Schema 发现是辅助路径，不替代主线。
3. **Jena 是适配层，不是 UOM。** Apache Jena 负责 RDF/OWL 转换、Turtle 解析、图存储和推理等基础能力。
4. **语义治理是工程的一部分。** 草稿、审核、发布、不可变版本、依赖锁定、权限和审计共同构成语义资产生命周期。
5. **Agent 获取结构化且有边界的语义上下文。** 查询结果绑定已发布版本，保证来源可追溯。
6. **不是完整 DDD 平台。** DDD 可以作为分析方法参考，但 Aggregate、Entity、Value Object、Domain Event 不是 UOM 的必选元素。

## 当前已实现能力

- 中英文双语工作空间。
- 本体工作空间创建、管理和受保护的删除。
- 可视化建模：业务概念/类、数据属性、对象属性关系。
- 类层级和父类选择；关系方向箭头、画布网格和视图自动调整。
- 概念和属性的语义元数据：定义、同义词、适用范围、示例。
- 一等 UOM 约束模型，支持 10 种约束类型和严重级别。
- 通过 Apache Jena 适配层进行 RDF/OWL Turtle 导入导出，并映射 SKOS 语义注释。
- UOM 约束到 SHACL 的投影及验证 API。
- PostgreSQL 保存工作空间、可编辑 UOM 草稿和不可变版本快照。
- Jena TDB2 命名图投影，以及应用启动时的投影重建协调。
- 审核流程、版本发布、版本比较和恢复。
- 多本体依赖：IMPORT / EXTEND、版本锁定、依赖清单和组合语义视图。
- 用户认证、四种 RBAC 角色、审核人隔离、用户管理和追加式审计。
- Semantic Query Runtime V1：词法概念搜索、概念详情、属性/关系导航、约束查询和有界语义上下文组装。
- Docker Compose 部署及 GitHub Actions CI/CD 工作流。

具体边界和未实现项见[功能清单](docs/FEATURES.md)。“已实现”表示代码仓库已有对应能力，不代表最新版本已经成功部署到生产环境。

## 架构分层

| 层次 | 职责 |
|---|---|
| Ontology Studio | 本体建模、可视化、版本、审核和治理 |
| UOM | 业务概念、属性、关系、语义元数据和约束 |
| Application | 生命周期、验证、持久化协调、导入导出和运行时编排 |
| Semantic Ports | 与具体引擎无关的语义能力接口 |
| Apache Jena Adapters | RDF/OWL、Turtle、TDB2、SHACL 投影 |
| PostgreSQL | 工作空间、草稿、治理数据和不可变版本快照 |
| Semantic Query Runtime | 面向应用和 Agent 的版本化语义查询 |

业务规则 DSL、数据库/API 数据源映射、实际业务实例数据查询、MCP、AI 辅助本体草稿生成等属于后续规划，不应视为当前已完成能力。

## 技术栈

- 后端：Java 21、Spring Boot 3.4.x、Spring Data JPA、Flyway、Apache Jena 5.4.x。
- 前端：Vue 3、TypeScript、Vite、Element Plus、Vue Flow。
- 元数据与草稿存储：PostgreSQL 16。
- 语义图存储：Apache Jena TDB2。
- 部署：Docker Compose；GitHub Actions 负责 CI 和可选的生产部署。

## 本地开发

环境要求：JDK 21+、Maven 3.9+、Node.js 20+、Docker Compose。

启动 PostgreSQL：在仓库根目录执行 docker compose up -d postgres。开发环境默认数据库为 ostudio，用户和密码均为 ostudio。其他环境可通过 DB_URL、DB_USERNAME、DB_PASSWORD 覆盖。

启动后端：进入 backend 目录，设置 OSTUDIO_BOOTSTRAP_ADMIN_USERNAME 和至少 12 位的 OSTUDIO_BOOTSTRAP_ADMIN_PASSWORD，然后执行 mvn spring-boot:run。Flyway 会在启动时执行数据库迁移。TDB2 默认使用本地 ./data/tdb2，可通过 TDB2_LOCATION 修改。默认管理员仅在指定用户名不存在时创建，仓库不包含默认生产凭证。

后端健康检查：http://localhost:8080/api/health

启动前端：进入 frontend 目录，执行 npm install 和 npm run dev。前端地址：http://localhost:5173

## 数据持久化原则

PostgreSQL 是工作空间元数据、可编辑 UOM 草稿和已发布版本快照的事实来源。TDB2 保存由 UOM 投影生成的 RDF 命名图。两者不构成分布式事务；PostgreSQL 提交后同步 TDB2 投影，并在应用启动时进行重建协调。详见 [PERSISTENCE.md](docs/PERSISTENCE.md)。

## 测试

后端测试：mvn -B -f backend/pom.xml test。PostgreSQL 集成测试使用 Testcontainers，需要 Docker。前端类型检查与构建：进入 frontend 目录执行 npm install && npm run build。

## 生产部署

请参阅 [DEPLOYMENT-DOCKER.md](docs/DEPLOYMENT-DOCKER.md)。生产前端宿主机端口由 OSTUDIO_HTTP_PORT 配置，默认是 80；部署健康检查必须与该端口一致。不要将 PostgreSQL 和后端端口暴露到公网，生产环境应通过 HTTPS 提供服务。

## 文档索引

- [产品定位与设计理念](docs/PRODUCT-OVERVIEW.md)
- [功能清单与实现状态](docs/FEATURES.md)
- [产品路线图](docs/ROADMAP.md)
- [技术架构](docs/ARCHITECTURE.md)
- [UOM 规范](docs/UOM-SPECIFICATION.md)
- [领域模型](docs/DOMAIN-MODEL.md)
- [Semantic Query Runtime V1](docs/SEMANTIC-QUERY-RUNTIME-V1.md)
- [多本体依赖模型](docs/DEPENDENCY-MODEL.md)
- [审核工作流](docs/WORKFLOW.md)
- [持久化设计](docs/PERSISTENCE.md)
- [安全与审计](docs/SECURITY-AND-AUDIT.md)
- [Docker 部署](docs/DEPLOYMENT-DOCKER.md)

## License

TBD。
