#!/usr/bin/env bash
# 语舟更新服务器部署：把 version.json + apk 放到 nginx 站点 /www/wwwroot/yuzhou
set -euo pipefail
DEST=/www/wwwroot/yuzhou
mkdir -p "$DEST"
cp -f "$(dirname "$0")/version.json" "$DEST/version.json"
cp -f "$(dirname "$0")"/yuzhou-*.apk "$DEST/" 2>/dev/null || true
chown -R www:www "$DEST" 2>/dev/null || true
chmod -R 755 "$DEST"
echo "已部署到 $DEST"
ls -l "$DEST"
