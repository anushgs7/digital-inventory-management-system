#!/usr/bin/env bash
# Runs StockWise over HTTPS so that a phone on the same Wi-Fi can use its camera.
#
# It makes a self-signed certificate for this computer's address. The phone will warn
# that the certificate is unknown; choose "Advanced" and continue.
#
# Anyone on the same network can reach the app while this runs, so use your own Wi-Fi
# or hotspot and set your own passwords before the first run:
#   APP_OWNER_PASSWORD=... APP_DEMO_PASSWORD=... scripts/run-on-phone.sh
set -euo pipefail
cd "$(dirname "$0")/.."

# The address this computer uses to reach the network.
ip_address=$(ip -4 route get 1.1.1.1 | awk '{for (i = 1; i < NF; i++) if ($i == "src") print $(i + 1)}')
if [[ -z "$ip_address" ]]; then
    echo "No network connection found. Connect to Wi-Fi and try again." >&2
    exit 1
fi

keystore="$PWD/dev-cert.p12"
rm -f "$keystore"                 # remade each time, because the address can change
keytool -genkeypair -alias stockwise -keyalg RSA -keysize 2048 -validity 30 \
    -dname "CN=$ip_address" -ext "SAN=IP:$ip_address,IP:127.0.0.1,DNS:localhost" \
    -storetype PKCS12 -keystore "$keystore" -storepass changeit

docker compose up -d --wait db

echo
echo "On your phone, open:  https://$ip_address:8443"
echo
SERVER_PORT=8443 \
SERVER_SSL_KEY_STORE="file:$keystore" \
SERVER_SSL_KEY_STORE_PASSWORD=changeit \
exec mvn -q spring-boot:run
