#!/bin/sh
set -e
export GF_SERVER_HTTP_PORT="${PORT:-3000}"
export PROMETHEUS_URL="${PROMETHEUS_URL:-http://prometheus.railway.internal:9090}"
export GF_AUTH_ANONYMOUS_ENABLED="${GF_AUTH_ANONYMOUS_ENABLED:-true}"
export GF_AUTH_ANONYMOUS_ORG_ROLE="${GF_AUTH_ANONYMOUS_ORG_ROLE:-Viewer}"
export GF_DASHBOARDS_DEFAULT_HOME_DASHBOARD_PATH="/var/lib/grafana/dashboards/mantenimiento-microservicios.json"
exec /run.sh