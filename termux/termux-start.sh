#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

PROJECT_DIR="$HOME/tokenharbor-rotator"
MANAGER_FILE="$PROJECT_DIR/android-manager/manager.cjs"

if [ ! -f "$PROJECT_DIR/server.cjs" ]; then
  echo "ERROR: $PROJECT_DIR/server.cjs পাওয়া যায়নি। আগে Token Harbor project রাখুন।" >&2
  exit 1
fi
if [ ! -f "$MANAGER_FILE" ]; then
  echo "ERROR: $MANAGER_FILE পাওয়া যায়নি। setup guide অনুসরণ করে manager files install করুন।" >&2
  exit 1
fi

cd "$PROJECT_DIR"
exec "$PREFIX/bin/node" "$MANAGER_FILE"
