#!/usr/bin/env bash
set -euo pipefail

if [[ $(id -u) -ne 0 ]]; then
  echo '请以 root 用户运行。' >&2
  exit 1
fi
if ! command -v htpasswd >/dev/null || ! command -v mysql >/dev/null; then
  echo '缺少 htpasswd 或 mysql。' >&2
  exit 1
fi
if [[ $(mysql -N -e "SELECT COUNT(*) FROM campus_activity.users WHERE username='admin';") != 1 ]]; then
  echo '数据库中没有唯一的 admin 账号。' >&2
  exit 1
fi

read -r -s -p '输入新的管理员密码（至少 12 位）: ' new_password
echo
if [[ ${#new_password} -lt 12 ]]; then
  echo '密码至少需要 12 位。' >&2
  exit 1
fi
read -r -s -p '再次输入新密码: ' confirmation
echo
if [[ $new_password != "$confirmation" ]]; then
  echo '两次输入不一致。' >&2
  exit 1
fi

hash=$(htpasswd -nbBC 12 admin "$new_password" | cut -d: -f2)
mysql -e "UPDATE campus_activity.users SET password_hash='$hash' WHERE username='admin';"
umask 077
printf 'username: admin\npassword: %s\n' "$new_password" > /root/campus-admin-credentials
unset new_password confirmation hash
echo '管理员密码已更新。请勿将密码或凭据文件发给他人。'
