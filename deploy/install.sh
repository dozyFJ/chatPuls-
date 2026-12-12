#!/usr/bin/env bash
# chatPuls: установка и обновление интернет-сервера на VPS (Ubuntu 22.04/24.04, Debian 12).
#
#   curl -fsSL https://raw.githubusercontent.com/dozyFJ/chatPuls-/main/deploy/install.sh | bash
#   curl -fsSL https://raw.githubusercontent.com/dozyFJ/chatPuls-/main/deploy/install.sh | bash -s -- chat.example.com
#
# Без аргумента адрес будет <ip-через-дефисы>.sslip.io — бесплатное имя, которое указывает на IP сервера,
# так что HTTPS-сертификат Let's Encrypt выдаётся без покупки домена. Повторный запуск обновляет сервер
# до свежего main и ничего не стирает: данные лежат в /var/lib/chatpuls, ключ администратора — в /etc/chatpuls/env.
set -euo pipefail

REPO="https://github.com/dozyFJ/chatPuls-.git"
APP=/opt/chatpuls
DATA=/var/lib/chatpuls
CONF=/etc/chatpuls
PORT=3000

say() { printf '\n\033[1;36m==> %s\033[0m\n' "$*"; }
die() { printf '\033[1;31mОшибка: %s\033[0m\n' "$*" >&2; exit 1; }

[ "$(id -u)" -eq 0 ] || die "запустите от root (или через sudo)"
command -v apt-get >/dev/null || die "нужен Ubuntu или Debian"

DOMAIN="${1:-}"
if [ -z "$DOMAIN" ] && [ -f "$CONF/domain" ]; then
  DOMAIN="$(cat "$CONF/domain")"
fi

export DEBIAN_FRONTEND=noninteractive
say "Пакеты"
apt-get update -qq
apt-get install -y -qq curl git ca-certificates gnupg openssl ufw debian-keyring debian-archive-keyring apt-transport-https >/dev/null

if [ -z "$DOMAIN" ]; then
  IP="$(curl -4 -fsS --max-time 10 https://api.ipify.org || true)"
  [ -n "$IP" ] || IP="$(ip -4 route get 1.1.1.1 | awk '{for(i=1;i<=NF;i++) if($i=="src") print $(i+1)}')"
  [[ "$IP" =~ ^[0-9]+\.[0-9]+\.[0-9]+\.[0-9]+$ ]] || die "не удалось узнать IP, передайте домен аргументом"
  DOMAIN="${IP//./-}.sslip.io"
fi
[[ "$DOMAIN" =~ ^[A-Za-z0-9.-]+$ ]] || die "странный домен: $DOMAIN"

if ! swapon --show | grep -q .; then
  say "Файл подкачки 1 ГБ (на 1 ГБ RAM так спокойнее)"
  fallocate -l 1G /swapfile && chmod 600 /swapfile && mkswap /swapfile >/dev/null && swapon /swapfile
  grep -q '^/swapfile' /etc/fstab || echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi

NODE_MAJOR="$(node -v 2>/dev/null | sed 's/^v\([0-9]*\).*/\1/' || true)"
if [ -z "$NODE_MAJOR" ] || [ "$NODE_MAJOR" -lt 20 ]; then
  say "Node.js 22"
  curl -fsSL https://deb.nodesource.com/setup_22.x | bash - >/dev/null
  apt-get install -y -qq nodejs >/dev/null
fi

if ! command -v caddy >/dev/null; then
  say "Caddy (HTTPS)"
  curl -fsSL https://dl.cloudsmith.io/public/caddy/stable/gpg.key | gpg --dearmor --yes -o /usr/share/keyrings/caddy-stable-archive-keyring.gpg
  curl -fsSL https://dl.cloudsmith.io/public/caddy/stable/debian.deb.txt > /etc/apt/sources.list.d/caddy-stable.list
  apt-get update -qq
  apt-get install -y -qq caddy >/dev/null
fi

say "Код сервера"
id pulse >/dev/null 2>&1 || useradd --system --home "$DATA" --shell /usr/sbin/nologin pulse
if [ -d "$APP/.git" ]; then
  git -C "$APP" fetch -q --depth 1 origin main
  git -C "$APP" reset -q --hard FETCH_HEAD
else
  rm -rf "$APP"
  git clone -q --depth 1 --branch main "$REPO" "$APP"
fi

install -d -m 700 -o pulse -g pulse "$DATA"
install -d -m 700 "$CONF"
echo "$DOMAIN" > "$CONF/domain"
if [ ! -f "$CONF/env" ]; then
  umask 077
  cat > "$CONF/env" <<EOF
PORT=$PORT
PULSE_DATA=$DATA/data.json
PULSE_ADMIN_TOKEN=$(openssl rand -hex 32)
PULSE_TRUST_PROXY=1
EOF
fi
chmod 600 "$CONF/env"

# TURN для звонков через мобильный интернет (coturn). Логины временные: их выдаёт сервер chatPuls (/v1/turn) по общему секрету.
say "TURN для звонков (coturn)"
apt-get install -y -qq coturn >/dev/null
grep -q '^PULSE_TURN_SECRET=' "$CONF/env" || echo "PULSE_TURN_SECRET=$(openssl rand -hex 32)" >> "$CONF/env"
sed -i '/^PULSE_TURN_HOST=/d' "$CONF/env"
echo "PULSE_TURN_HOST=$DOMAIN" >> "$CONF/env"
TURN_SECRET="$(grep '^PULSE_TURN_SECRET=' "$CONF/env" | cut -d= -f2)"
PUBLIC_IP="$(curl -4 -fsS --max-time 10 https://api.ipify.org || true)"
{
  echo "listening-port=3478"
  echo "fingerprint"
  echo "use-auth-secret"
  echo "static-auth-secret=$TURN_SECRET"
  echo "realm=$DOMAIN"
  [ -n "$PUBLIC_IP" ] && echo "external-ip=$PUBLIC_IP"
  echo "min-port=49160"
  echo "max-port=49999"
  echo "no-cli"
  echo "no-tls"
  echo "no-dtls"
  echo "no-multicast-peers"
  echo "no-loopback-peers"
  for range in 0.0.0.0-0.255.255.255 10.0.0.0-10.255.255.255 100.64.0.0-100.127.255.255 127.0.0.0-127.255.255.255 \
               169.254.0.0-169.254.255.255 172.16.0.0-172.31.255.255 192.168.0.0-192.168.255.255; do
    echo "denied-peer-ip=$range"
  done
  echo "user-quota=12"
  echo "total-quota=300"
  echo "stale-nonce=600"
} > /etc/turnserver.conf
chmod 640 /etc/turnserver.conf
chgrp turnserver /etc/turnserver.conf 2>/dev/null || true
if [ -f /etc/default/coturn ]; then
  sed -i 's/^#\?TURNSERVER_ENABLED=.*/TURNSERVER_ENABLED=1/' /etc/default/coturn
fi
systemctl enable -q coturn
systemctl restart coturn

say "Служба chatpuls"
cat > /etc/systemd/system/chatpuls.service <<EOF
[Unit]
Description=chatPuls server
After=network-online.target
Wants=network-online.target

[Service]
User=pulse
Group=pulse
EnvironmentFile=$CONF/env
WorkingDirectory=$APP/server
ExecStart=/usr/bin/node server.js
Restart=always
RestartSec=3
NoNewPrivileges=true
ProtectSystem=strict
ProtectHome=true
PrivateTmp=true
ReadWritePaths=$DATA

[Install]
WantedBy=multi-user.target
EOF
systemctl daemon-reload
systemctl enable -q chatpuls
systemctl restart chatpuls

say "HTTPS для $DOMAIN"
cat > /etc/caddy/Caddyfile <<EOF
$DOMAIN {
    encode gzip
    reverse_proxy 127.0.0.1:$PORT
}
EOF
systemctl enable -q caddy
systemctl restart caddy

say "Файрвол: SSH, 80, 443, TURN"
ufw allow OpenSSH >/dev/null
ufw allow 80/tcp >/dev/null
ufw allow 443/tcp >/dev/null
ufw allow 3478/udp >/dev/null
ufw allow 3478/tcp >/dev/null
ufw allow 49160:49999/udp >/dev/null
ufw --force enable >/dev/null

say "Проверка"
ok=""
for _ in $(seq 1 30); do
  code="$(curl -s -o /dev/null -w '%{http_code}' --max-time 5 "https://$DOMAIN/v1/me" || true)"
  if [ "$code" = "401" ] || [ "$code" = "200" ]; then ok=1; break; fi
  sleep 3
done
systemctl is-active -q chatpuls || die "служба не запустилась: journalctl -u chatpuls -n 50"
systemctl is-active -q coturn || echo "Внимание: TURN (coturn) не запустился — звонки через мобильный интернет могут не соединяться: journalctl -u coturn -n 50"

TOKEN="$(grep '^PULSE_ADMIN_TOKEN=' "$CONF/env" | cut -d= -f2)"
echo
echo "=============================================================="
if [ -n "$ok" ]; then
  echo " Готово! Адрес сервера для приложения:  https://$DOMAIN"
else
  echo " Сервер запущен, но HTTPS пока не отвечает (сертификат может"
  echo " выдаваться пару минут). Проверьте: https://$DOMAIN"
  echo " Если не заработает — откройте порты 80 и 443 в панели хостинга."
fi
echo
echo " Ключ для chatPuls Admin (никому не показывайте):"
echo " $TOKEN"
echo
echo " Обновить сервер:  запустите эту же команду ещё раз"
echo " Логи:             journalctl -u chatpuls -f"
echo " Данные:           $DATA (делайте копии data.json)"
echo "=============================================================="
