#!/usr/bin/env bash
# GroceryGo v1.0 — compile and run helper. Requires JDK 17 or later.
set -euo pipefail
cd "$(dirname "$0")"

PORT="${1:-8080}"

echo "==> Compiling..."
rm -rf build && mkdir -p build
javac -d build $(find src/main/java -name '*.java')

echo "==> Staging static assets..."
mkdir -p build/static
cp -r src/main/resources/static/* build/static/

echo "==> Starting on port $PORT ..."
java -cp build com.grocerygo.GroceryGoApp --port "$PORT"
