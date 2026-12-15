#!/usr/bin/env bash
# 데모 데이터를 처음 상태로 되돌린다. 홈서버에서 매일 한 번 자동으로 실행된다(~/Servers/_infra/bin/reset-demo.sh).
#
# 학생 데모 계정은 포트폴리오 데모 화면(https://donggurami.2jang.dev, 2jang/USW-Circle-Link-APP)의
# 로그인 칸에 미리 들어 있는 공개 계정이라, 방문자가 지원하거나 프로필·비밀번호를 바꿀 수 있다.
#   1. 데모 덤프(../_infra/dumps/donggurami.demo.sql, 개인정보를 가짜 값으로 바꾼 것)를 다시 넣는다.
#   2. 데모 계정 세 개의 비밀번호를 ../_infra/secrets/demo-donggurami.txt 의 해시로 다시 맞춘다.
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")/.."
db=../_infra/secrets/db-donggurami.env
demo=../_infra/secrets/demo-donggurami.txt
dump=../_infra/dumps/donggurami.demo.sql
for f in "$db" "$demo" "$dump"; do
  [ -f "$f" ] || { echo "$f 이(가) 없어 되돌리지 않습니다." >&2; exit 1; }
done
set -a; . "$db"; . "$demo"; set +a

docker exec -i -e MYSQL_PWD="$DB_PASSWORD" servers-mysql \
  mysql --default-character-set=utf8mb4 -u"$DB_USER" "$DB_NAME" < "$dump"
docker exec -i -e MYSQL_PWD="$DB_PASSWORD" servers-mysql mysql -u"$DB_USER" "$DB_NAME" <<SQL
UPDATE user_table SET user_pw = '$DEMO_STUDENT_PW_HASH' WHERE user_account = '$DEMO_STUDENT_ACCOUNT';
UPDATE leader_table SET leader_pw = '$DEMO_LEADER_PW_HASH' WHERE leader_account = '$DEMO_LEADER_ACCOUNT';
UPDATE admin_table SET admin_pw = '$DEMO_ADMIN_PW_HASH' WHERE admin_account = '$DEMO_ADMIN_ACCOUNT';
DELETE ev FROM event_verification_table ev JOIN user_table u ON ev.user_uuid = u.uuid WHERE u.user_account = '$DEMO_STUDENT_ACCOUNT';
SQL
echo "동구라미 데모 데이터를 되돌렸습니다."
