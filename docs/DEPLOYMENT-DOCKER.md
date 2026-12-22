# Production Deployment with Docker Compose

## Topology

- Nginx serves the Vue production build and reverse-proxies `/api/*` to Spring Boot.
- Spring Boot runs on the internal Docker network; port 8080 is not published to the Internet.
- PostgreSQL 16 persists ontology metadata, drafts and immutable versions.
- Jena TDB2 persists the derived RDF graph in a separate named volume.
- Only the frontend HTTP port (80 by default) is published.

## Requirements

A fresh Ubuntu/Debian Linux host with a supported 64-bit CPU, at least 2 CPU cores and 4 GB RAM (8 GB recommended), plus Docker Engine and the Docker Compose v2 plugin. Configure the cloud firewall/security group to allow TCP 22 from trusted IPs and TCP 80 from intended clients. Do not expose PostgreSQL 5432 or backend 8080.

## First deployment

1. Install Docker Engine and the Compose v2 plugin using Docker's official instructions for the host distribution.
2. Clone the repository and enter its directory:

   ```bash
   git clone https://github.com/kingzuo/ostudio.git
   cd ostudio
   git checkout main
   ```

3. Create a private environment file:

   ```bash
   cp .env.production.example .env
   chmod 600 .env
   ```

4. Replace both placeholder passwords in `.env` with different, unique, randomly generated values. The bootstrap administrator password must contain at least 12 characters. Do not commit or share this file.
5. Build images and start services:

   ```bash
   docker compose --env-file .env -f docker-compose.prod.yml up -d --build
   ```

6. Verify:

   ```bash
   docker compose --env-file .env -f docker-compose.prod.yml ps
   curl -fsS http://127.0.0.1/api/health
   ```

   Open `http://SERVER_IP/` in a browser. Sign in with the bootstrap administrator username/password from `.env`.

The bootstrap administrator is created only if the username does not already exist. Changing the bootstrap environment variable later does not reset an existing account's password. Use the administrator account-management feature to rotate credentials.

## Upgrade

Fetch the desired main commit and rebuild:

```bash
git pull --ff-only origin main
docker compose --env-file .env -f docker-compose.prod.yml up -d --build
docker image prune -f
```

Before upgrades, back up PostgreSQL and the TDB2 volume. PostgreSQL is the source of truth; TDB2 is a rebuildable projection, but keeping both volumes in backups simplifies recovery.

## Operations

```bash
docker compose --env-file .env -f docker-compose.prod.yml logs -f --tail=200
docker compose --env-file .env -f docker-compose.prod.yml restart
docker compose --env-file .env -f docker-compose.prod.yml down
```

Do not use `down -v` unless intentionally deleting all persistent database and TDB2 data.

## Security notes

- This baseline exposes HTTP only. Put the service behind HTTPS (for example, a reverse proxy with a trusted certificate) before sending credentials over untrusted networks.
- Keep `.env` out of Git and restrict it to root (`chmod 600`).
- Do not publish PostgreSQL or backend ports to the public Internet.
- Restrict SSH to trusted source IPs, rotate the initial server password, and prefer SSH keys.
- Configure cloud firewall rules independently of the host firewall.

## GitHub Actions CI/CD

The CI workflow builds and tests the backend and frontend, and also builds both production Docker images on every pull request and push to `main`. Images are validated but are not published to a registry; production builds happen on the target host.

### One-time server preparation

1. Install Docker Engine, the Docker Compose v2 plugin, Git, and `curl` on the Ubuntu/Debian host.
2. Create `/opt/ostudio/.env` from the repository's `.env.production.example`. Set unique values for `POSTGRES_PASSWORD` and `OSTUDIO_BOOTSTRAP_ADMIN_PASSWORD` (at least 12 characters). Keep this file on the server only and set permissions to `600`.
3. Create a dedicated deployment account (recommended) with permission to run Docker and write to `/opt/ostudio`. Do not use root for routine CI deployments.
4. Add a dedicated SSH public key to that account's `authorized_keys`. Restrict the key to this host/account and rotate it if exposed.
5. Record the server's SSH host key through a trusted channel. Do not blindly trust an unauthenticated `ssh-keyscan` result.

The deployment workflow initializes the Git repository inside `/opt/ostudio` when needed, while preserving the pre-created `.env`. The directory must be empty apart from `.env` on first initialization. Alternatively, you may clone the repository there yourself before the first deployment.

### GitHub repository configuration

Add these Actions repository secrets:

- `ALIYUN_HOST`: production host name or IP address.
- `ALIYUN_USER`: SSH deployment account (currently configured as `root`; a dedicated non-root account is recommended).
- `ALIYUN_SSH_KEY`: private key corresponding to the account's authorized public key.
- `SSH_KNOWN_HOSTS`: verified known-hosts entry for the host (include the port form `[host]:port` when using a non-default port).
- `SSH_PORT`: SSH port (optional; defaults to `22`).

The workflow uses strict SSH host-key checking. It never uses a password or disables host verification. The deployment account must be able to run Docker commands without an interactive password prompt.

### Deployment behavior

- Run **Actions → Deploy production → Run workflow** to deploy intentionally.
- To enable deployment automatically after successful changes reach `main`, add the repository Actions variable `DEPLOY_ENABLED=true`. Without this variable, pushes to `main` do not deploy automatically.
- The workflow deploys the latest `origin/main` to `/opt/ostudio`, builds images on the host, starts the Compose stack, and checks `/api/health`.
- The first run initializes the repository if needed; the server-side `.env` is not tracked by Git and is preserved by subsequent updates.
- The workflow does not install Docker, create production secrets, configure the cloud firewall, or configure HTTPS. Complete those one-time tasks before triggering deployment.

Never put SSH private keys, application passwords, or the server's `.env` in GitHub source files or workflow logs.
