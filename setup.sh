#!/usr/bin/env bash
set -e

echo "🏰 War Chess Reborn — Setup"
echo "================================"

# 1. Full GPL v3
if grep -q "FULL LICENSE TEXT" LICENSE 2>/dev/null; then
  echo "📜 Downloading full GPL v3..."
  curl -sL https://www.gnu.org/licenses/gpl-3.0.txt > LICENSE && echo "✅ LICENSE updated"
fi

# 2. Gradle wrapper
if [ ! -f "gradlew" ]; then
  if command -v gradle >/dev/null 2>&1; then
    gradle wrapper --gradle-version 8.11.1
  else
    echo "❌ Install Gradle 8.11.1 or open project in Android Studio"
    exit 1
  fi
fi
chmod +x gradlew

# 3. Generate placeholder glTF (optional)
if command -v python3 >/dev/null 2>&1; then
  echo "🎨 Generating placeholder 3D assets..."
  python3 app/src/main/assets/scripts/generate_placeholders.py || true
fi

echo "✅ Done. Run: ./gradlew assembleDebug"
