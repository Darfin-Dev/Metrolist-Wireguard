#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TARGET="$ROOT/metroproto"
COMMIT="c65557e"
if [[ -d "$TARGET/.git" ]]; then
  git -C "$TARGET" fetch --depth 1 origin "$COMMIT"
  git -C "$TARGET" checkout --detach "$COMMIT"
else
  tmp="${TARGET}.tmp.$$"
  rm -rf "$tmp"
  git clone --filter=blob:none https://github.com/MetrolistGroup/metroproto.git "$tmp"
  git -C "$tmp" checkout --detach "$COMMIT"
  rm -rf "$TARGET"
  mv "$tmp" "$TARGET"
fi
printf 'metroproto prepared at commit %s\n' "$COMMIT"
