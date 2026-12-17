#!/usr/bin/env bash
set -euo pipefail

# Run as root after building backend/target/*.jar and frontend/dist,
# installing local MySQL, and creating /etc/campus-activity.env.
root=/opt/campus-activity-platform
jar="$root/backend/target/campus-activity-api-1.0.0.jar"
env_file=/etc/campus-activity.env
if [[ $(id -u) -ne 0 ]]; then echo 'Run as root.' >&2; exit 1; fi
if [[ ! -f $jar || ! -f $root/frontend/dist/index.html || ! -s $env_file ]]; then
  echo 'Missing built jar, frontend/dist, or /etc/campus-activity.env.' >&2; exit 1
fi

apt-get update
apt-get install -y nginx apache2-utils
id campusapp >/dev/null 2>&1 || useradd --system --no-create-home --shell /usr/sbin/nologin campusapp
install -d -m 755 /var/www/html
cp -a "$root/frontend/dist/." /var/www/html/

cat > /etc/systemd/system/campus-api.service <<EOF
[Unit]
Description=Campus Activity API
Wants=network-online.target
After=network-online.target mysql.service
Requires=mysql.service

[Service]
User=campusapp
Group=campusapp
WorkingDirectory=$root/backend
EnvironmentFile=$env_file
Environment=SERVER_ADDRESS=127.0.0.1
ExecStart=/usr/bin/java -jar $jar
Restart=on-failure
RestartSec=5
NoNewPrivileges=true

[Install]
WantedBy=multi-user.target
EOF

cat > /etc/nginx/sites-available/campus-activity <<'EOF'
server {
    listen 80 default_server;
    server_name _;
    root /var/www/html;
    index index.html;

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        # The browser calls this nginx origin; Spring sees the internal upstream origin.
        proxy_set_header Origin "";
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_read_timeout 60s;
    }
    location / {
        try_files $uri $uri/ /index.html;
    }
}
EOF
rm -f /etc/nginx/sites-enabled/default
ln -sfn /etc/nginx/sites-available/campus-activity /etc/nginx/sites-enabled/campus-activity
nginx -t
# The repository contains a public demo administrator password. Replace it once.
if [[ ! -e /root/campus-admin-credentials ]]; then
  admin_password=$(openssl rand -hex 18)
  admin_hash=$(htpasswd -nbBC 12 admin "$admin_password" | cut -d: -f2)
  mysql -e "UPDATE campus_activity.users SET password_hash='$admin_hash' WHERE username='admin';"
  umask 077
  printf 'username: admin\npassword: %s\n' "$admin_password" > /root/campus-admin-credentials
  unset admin_password admin_hash
fi

systemctl daemon-reload
systemctl enable --now campus-api nginx
systemctl restart campus-api
systemctl reload nginx

echo 'Deployment configured. Check: systemctl is-active campus-api nginx'
echo 'Then check: curl -I http://127.0.0.1/ and curl -I http://127.0.0.1/api/activities'
echo 'Admin credentials are in /root/campus-admin-credentials; keep them private.'
