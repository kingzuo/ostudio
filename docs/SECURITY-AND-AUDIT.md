# Security and audit / 安全与审计

## Authentication / 身份认证

The API uses Spring Security HTTP Basic with BCrypt password hashes and stateless requests. User accounts and one assigned role are stored in PostgreSQL. No default credentials are committed.

Set `OSTUDIO_BOOTSTRAP_ADMIN_USERNAME` and `OSTUDIO_BOOTSTRAP_ADMIN_PASSWORD` to provision the first administrator at startup. The bootstrap password must be at least 12 characters. The initializer only creates the account when that username does not already exist.

管理员通过 `POST /api/admin/users` 创建账号，角色只能是 `ADMIN`、`MODELER`、`REVIEWER` 或 `VIEWER`。密码长度至少 12 位，数据库只保存 BCrypt 哈希。

## Role matrix / 角色权限

| Role | Read | Edit / import | Submit | Review | Publish / restore | Manage users |
|---|---:|---:|---:|---:|---:|---:|
| ADMIN | yes | yes | yes | yes | yes | yes |
| MODELER | yes | yes | yes | no | yes | no |
| REVIEWER | yes | no | no | yes | no | no |
| VIEWER | yes | no | no | no | no | no |

权限在服务端 Spring Security 过滤链执行，不依赖前端隐藏按钮。

## Reviewer separation / 审核人隔离

The workspace stores `submitted_by` and `reviewed_by`. A reviewer cannot approve or reject a submission they created. This is enforced while holding the workspace pessimistic lock.

## Audit / 审计

The audit event table records ontology create, draft update, Turtle import, review submission, approval/rejection, publish, and restore. Actor identity comes from the authenticated SecurityContext. Events are append-only at database level; updates and deletes are rejected by a trigger.

## Operational boundary / 部署边界

HTTP Basic must be served only over TLS outside local development. Keep bootstrap credentials in a secret manager/environment variables and remove bootstrap variables after first account creation. Administrators can manage users in the bilingual UI: create accounts, change roles, enable/disable accounts, and reset passwords. An administrator cannot change their own role or disable their own account. Audit details intentionally avoid storing full ontology payloads or credentials.


## Account administration / 账号管理

Read the current identity with `GET /api/auth/me`. Administrators create accounts with `POST /api/admin/users`, using JSON fields `username`, `password`, and `role`. Supported roles are `ADMIN`, `MODELER`, `REVIEWER`, and `VIEWER`; passwords must be at least 12 characters. `GET /api/admin/users` lists usernames, roles, and enabled status only, never password hashes. `PUT /api/admin/users/{username}` changes role and enabled status. `POST /api/admin/users/{username}/password` resets a password. Passwords must contain at least 12 characters. The final enabled administrator cannot be demoted or disabled.

The web UI keeps the HTTP Basic token in tab-scoped session storage. Base64 is encoding, not encryption; use HTTPS and maintain strong XSS protections. No password reset or self-service password change flow is included in this MVP.


## PostgreSQL integration tests / PostgreSQL 集成测试

The backend test suite includes a Testcontainers-backed PostgreSQL integration test. It starts a real PostgreSQL 16 container, applies all Flyway migrations, starts the Spring application context, and verifies authentication, role enforcement, user lifecycle operations, ontology persistence, audit actor attribution, and append-only audit enforcement. Docker is required to run this integration test. It is not silently skipped: CI first verifies Docker availability and then fails if Testcontainers cannot connect or the PostgreSQL scenario fails.
