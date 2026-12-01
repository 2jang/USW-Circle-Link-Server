#!/usr/bin/env bash
# 홈서버에서 한 번 실행해 .env.homeserver 를 만든다.
# 이미 있으면 그대로 둔다. 값은 화면에 출력하지 않는다.
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")/.."
f=.env.homeserver
db=../_infra/secrets/db-donggurami.env
files=../_infra/secrets/files.env
if [ -f "$f" ]; then
  echo "$f 이(가) 이미 있어 그대로 둡니다."
  exit 0
fi
if [ ! -f "$db" ]; then
  echo "먼저 ~/Servers/_infra/bin/provision-db.sh donggurami 를 실행하세요." >&2
  exit 1
fi
if [ ! -f "$files" ]; then
  echo "사진 저장소 접속 정보($files)가 없습니다." >&2
  exit 1
fi
umask 077
set -a; . "$db"; . "$files"; set +a
{
  echo "# 홈서버 전용 설정. 저장소에 올리지 않는다."
  echo "PROD_MYSQL_HOST=$DB_HOST"
  echo "PROD_MYSQL_PORT=$DB_PORT"
  echo "PROD_MYSQL_NAME=$DB_NAME"
  echo "PROD_MYSQL_USER=$DB_USER"
  echo "PROD_MYSQL_PASS=$DB_PASSWORD"
  echo "JWT_SECRET_KEY=$(openssl rand -hex 48)"
  echo "PROD_SERVER_URL=https://donggurami-api.2jang.dev"
  echo "# 화면 주소 (쉼표로 구분)"
  echo "CORS_ALLOWED_ORIGINS=https://donggurami.2jang.dev,https://donggurami-admin.2jang.dev,https://donggurami-api.2jang.dev"
  echo "# 사진 저장소 (S3 호환). 화면이 사진을 받아 가는 주소라서 공개 주소를 적는다."
  echo "SERVER_AWS_S3_ENDPOINT=https://donggurami-files.2jang.dev"
  echo "SERVER_AWS_S3_BUCKET=donggurami"
  echo "AWS_ACCESS_KEY_ID=$FILES_ACCESS_KEY"
  echo "AWS_SECRET_ACCESS_KEY=$FILES_SECRET_KEY"
  echo "# 넣지 않은 것: 메일 계정, Firebase 키. 메일 인증과 휴대폰 알림은 동작하지 않는다."
  echo "MAIL_USERNAME=not-configured"
  echo "MAIL_PASSWORD=not-configured"
  echo "SERVER_FIREBASE_CONFIG_PATH=/app/firebase-not-configured.json"
  echo "# 현장 인증 코드 (데모용)"
  echo "EVENT_CODE=$(openssl rand -hex 3)"
} > "$f"
echo "$f 을(를) 만들었습니다. 항목: $(grep -oE '^[A-Z_0-9]+' "$f" | tr '\n' ' ')"
