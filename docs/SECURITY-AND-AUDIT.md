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

HTTP Basic must be served only over TLS outside local development. Keep bootstrap credentials in a secret manager/environment variables and remove bootstrap variables after first account creation. The current UI does not yet provide an account administration console; use the documented APIs. Audit details intentionally avoid storing full ontology payloads or credentials.


## Account administration / 账号管理

Read the current identity with `GET /api/auth/me`. Administrators create accounts with `POST /api/admin/users`, using JSON fields `username`, `password`, and `role`. Supported roles are `ADMIN`, `MODELER`, `REVIEWER`, and `VIEWER`; passwords must be at least 12 characters. `GET /api/admin/users` lists usernames and roles only, never password hashes.

The web UI keeps the HTTP Basic token in tab-scoped session storage. Base64 is encoding, not encryption; use HTTPS and maintain strong XSS protections. No password reset or self-service password change flow is included in this MVP.
