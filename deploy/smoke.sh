#!/usr/bin/env bash
set -euo pipefail
base="${1:-http://localhost:8080}"
for url in / /articles /knowledge /projects /resources /products /about /admin /search /rss.xml /sitemap.xml /robots.txt /api/health; do
  status=$(curl -sS -o /dev/null -w '%{http_code}' "$base$url")
  test "$status" = 200 || { echo "FAIL $url ($status)"; exit 1; }
  echo "PASS $url"
done
status=$(curl -sS -o /dev/null -w '%{http_code}' "$base/api/admin/articles")
test "$status" = 401
echo "PASS authenticated API boundary"
