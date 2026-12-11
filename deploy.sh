#!/bin/bash

set -euo pipefail


# package & push
bash package-and-push.sh latest
# deploy
ssh bancassurance-server << EOF
    set -e
    cd /var/www/bancassurance-infra/backend
    docker compose pull
    docker compose down -v
    docker compose up -d && sleep 60 && docker compose restart internal-gateway
    docker image prune -f
EOF
