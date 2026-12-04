#!/usr/bin/env bash
set -euo pipefail
: "$SERVER_HOST" "$SERVER_USER" "$SERVER_PORT" "$SERVER_SSH_KEY" "$SERVER_KNOWN_HOSTS" "$GITHUB_SHA"

stage=$(mktemp -d)
trap 'rm -rf -- "$stage"' EXIT
umask 077
printf '%s\n' "$SERVER_SSH_KEY" > "$stage/key"
printf '%s\n' "$SERVER_KNOWN_HOSTS" > "$stage/known_hosts"
unset SERVER_SSH_KEY

kind=$1
case "$kind" in
  backend) payload=AyeezBlog-Backend/blog-server/target/blog-server-0.0.1-SNAPSHOT.jar ;;
  runtime) payload=deploy/prod/runtime/runtime-config.yml ;;
  frontend|adminpanel)
    if [[ "$kind" == frontend ]]; then
      dist=AyeezBlog-Frontend/dist
    else
      dist=AyeezBlog-AdminPanel/dist
    fi
    test -s "$dist/index.html"
    payload="$stage/site.tar.gz"
    tar -czf "$payload" -C "$dist" .
    ;;
  *) exit 2 ;;
esac

digest=$(sha256sum "$payload" | cut -d' ' -f1)
ssh -i "$stage/key" -p "$SERVER_PORT" -o BatchMode=yes -o IdentitiesOnly=yes \
  -o StrictHostKeyChecking=yes -o UserKnownHostsFile="$stage/known_hosts" \
  -o ConnectTimeout=15 -o ServerAliveInterval=15 -o ServerAliveCountMax=3 \
  "$SERVER_USER@$SERVER_HOST" "$kind $GITHUB_SHA $digest" < "$payload"
