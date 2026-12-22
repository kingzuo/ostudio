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
