#!/usr/bin/env bash
# 把更新包搬到对象存储（阿里云 OSS），省掉 ECS 带宽与内存
# 用法：填好下面四个变量后执行 bash oss-migrate.sh
set -euo pipefail

OSS_BUCKET="your-bucket"            # 例如 yuzhou-releases
OSS_ENDPOINT="oss-cn-beijing.aliyuncs.com"
OSS_PREFIX="yuzhou"
LOCAL_DIR="/www/wwwroot/yuzhou"

command -v ossutil >/dev/null 2>&1 || { echo "先安装 ossutil：https://help.aliyun.com/zh/oss/developer-reference/ossutil"; exit 1; }

ossutil cp -r -f "${LOCAL_DIR}/" "oss://${OSS_BUCKET}/${OSS_PREFIX}/" --meta "Cache-Control:public,max-age=2592000"

BASE="https://${OSS_BUCKET}.${OSS_ENDPOINT}/${OSS_PREFIX}"
echo "上传完成，把 version.json 里的 url 改成："
echo "  ${BASE}/yuzhou-<版本>.apk"
echo "之后 App 端 8081 只需保留 version.json（约 500 字节）"
