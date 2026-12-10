#!/usr/bin/env bash
# Deploys the current main branch to the AWS VM: clone or pull, build the images there, restart the changed containers.
# Usage: aws/deploy.sh   (VM must be running; other SSH host: SSH_HOST=<host> aws/deploy.sh)
# Needs: SSH host entry with Session Manager ProxyCommand, Docker on the VM.
set -euo pipefail

SSH_HOST="${SSH_HOST:-coffee-vm}"   # Host entry in ~/.ssh/config
REPO_URL="https://github.com/chrisme86/coffee-tracker.git"
APP_DIR="coffee-tracker"   # relative to the home directory on the VM

# no port forwarding, so it works next to an open session that already holds the tunnel
ssh -o ClearAllForwardings=yes "$SSH_HOST" bash -s -- "$REPO_URL" "$APP_DIR" <<'REMOTE'
# from here on everything runs on the VM
set -euo pipefail
repo_url="$1"
app_dir="$2"

if [ ! -d "$app_dir/.git" ]; then
    git clone "$repo_url" "$app_dir"
fi
cd "$app_dir"
git pull --ff-only

# plain "docker compose ps/logs" on the VM then uses the same files and profile
printf 'COMPOSE_FILE=docker-compose.yml:docker-compose.aws.yml\nCOMPOSE_PROFILES=app\n' > .env

echo "== Deploying $(git log -1 --format='%h %s')"
docker compose up -d --build --wait --wait-timeout 300
docker image prune -f >/dev/null   # old images of earlier builds
docker compose ps --format 'table {{.Service}}\t{{.Status}}'
df -h / | tail -1
REMOTE
