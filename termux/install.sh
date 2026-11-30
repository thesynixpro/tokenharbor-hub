#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

SOURCE_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$HOME/tokenharbor-rotator"
DEST_DIR="$PROJECT_DIR/android-manager"

if [ ! -f "$PROJECT_DIR/server.cjs" ]; then
  echo "ERROR: $PROJECT_DIR/server.cjs পাওয়া যায়নি। আপনার Token Harbor project folder আগে তৈরি থাকতে হবে।"
  exit 1
fi

mkdir -p "$DEST_DIR"
cp "$SOURCE_DIR/manager.cjs" "$DEST_DIR/manager.cjs"
cp "$SOURCE_DIR/termux-start.sh" "$DEST_DIR/termux-start.sh"
chmod 700 "$DEST_DIR/manager.cjs" "$DEST_DIR/termux-start.sh"

mkdir -p "$HOME/.termux"
PROPERTIES="$HOME/.termux/termux.properties"
touch "$PROPERTIES"
if grep -qE '^[[:space:]]*allow-external-apps[[:space:]]*=' "$PROPERTIES"; then
  sed -i -E 's/^[[:space:]]*allow-external-apps[[:space:]]*=.*/allow-external-apps = true/' "$PROPERTIES"
else
  printf '\nallow-external-apps = true\n' >> "$PROPERTIES"
fi
termux-reload-settings >/dev/null 2>&1 || true

printf '\nToken Harbor Manager files installed.\n'
printf 'Project: %s\n' "$PROJECT_DIR"
printf 'Manager: %s\n' "$DEST_DIR/manager.cjs"
printf '\nএখন Termux বন্ধ করে আবার খুলুন, তারপর Android Settings থেকে Token Harbor Manager অ্যাপকে\n'
printf '"Run commands in Termux environment" permission দিন।\n'
printf 'এই permission কেবল নিজের তৈরি/বিশ্বস্ত APK-কে দেবেন।\n'
printf '\nপ্রথমবার ম্যানুয়ালি চালাতে: bash %s\n' "$DEST_DIR/termux-start.sh"
