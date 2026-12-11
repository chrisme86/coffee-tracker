#!/usr/bin/env bash
# Deploys to the AWS VM: pull the compose files, pull the images that CI pushed to ghcr.io, restart the changed containers.
# Usage: aws/deploy.sh [IMAGE_TAG]   (latest or a short commit SHA, eg. a0067ff; VM must be running)
# Other SSH host: SSH_HOST=<host> aws/deploy.sh. Needs: SSH host entry with Session Manager ProxyCommand, Docker on the VM.
set -euo pipefail

IMAGE_TAG="${1:-latest}"
SSH_HOST="${SSH_HOST:-coffee-vm}"   # Host entry in ~/.ssh/config
REPO_URL="https://github.com/chrisme86/coffee-tracker.git"
APP_DIR="coffee-tracker"   # relative to the home directory on the VM

# no port forwarding, so it works next to an open session that already holds the tunnel
ssh -o ClearAllForwardings=yes "$SSH_HOST" bash -s -- "$REPO_URL" "$APP_DIR" "$IMAGE_TAG" <<'REMOTE'
# from here on everything runs on the VM
set -euo pipefail
repo_url="$1"
app_dir="$2"
image_tag="$3"

if [ ! -d "$app_dir/.git" ]; then
    git clone "$repo_url" "$app_dir"
fi
cd "$app_dir"
git pull --ff-only

# plain "docker compose ps/logs/up" on the VM then uses the same files, profile and image tag
printf 'COMPOSE_FILE=docker-compose.yml:docker-compose.aws.yml\nCOMPOSE_PROFILES=app\nIMAGE_TAG=%s\n' "$image_tag" > .env

echo "== Deploying images $image_tag (compose files from $(git log -1 --format='%h'))"
docker compose pull
docker compose up -d --wait --wait-timeout 300
docker image prune -f >/dev/null   # untagged images, eg. the previous latest
docker compose ps --format 'table {{.Service}}\t{{.Image}}\t{{.Status}}'
df -h / | tail -1
REMOTE
