#!/bin/sh
set -e

PORT_TO_USE="${PORT:-9090}"
EUREKA_HOST_PORT="${EUREKA_TARGET:-eureka-server.railway.internal:8761}"
GATEWAY_HOST_PORT="${GATEWAY_TARGET:-api-gateway.railway.internal:8080}"
CLIENTE_HOST_PORT="${CLIENTE_TARGET:-cliente-service.railway.internal:8081}"
EQUIPO_HOST_PORT="${EQUIPO_TARGET:-equipo-service.railway.internal:8082}"
ORDEN_HOST_PORT="${ORDEN_TARGET:-orden-servicio-service.railway.internal:8083}"
SCRAPE_SCHEME="${SCRAPE_SCHEME:-http}"

cat <<EOF > /tmp/prometheus.yml
global:
  scrape_interval: 5s
  evaluation_interval: 5s

scrape_configs:
  - job_name: 'eureka-server'
    scheme: '${SCRAPE_SCHEME}'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['${EUREKA_HOST_PORT}']
        labels:
          service: 'eureka-server'

  - job_name: 'api-gateway'
    scheme: '${SCRAPE_SCHEME}'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['${GATEWAY_HOST_PORT}']
        labels:
          service: 'api-gateway'

  - job_name: 'cliente-service'
    scheme: '${SCRAPE_SCHEME}'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['${CLIENTE_HOST_PORT}']
        labels:
          service: 'cliente-service'

  - job_name: 'equipo-service'
    scheme: '${SCRAPE_SCHEME}'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['${EQUIPO_HOST_PORT}']
        labels:
          service: 'equipo-service'

  - job_name: 'orden-servicio-service'
    scheme: '${SCRAPE_SCHEME}'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['${ORDEN_HOST_PORT}']
        labels:
          service: 'orden-servicio-service'
EOF

exec /bin/prometheus \
  --config.file=/tmp/prometheus.yml \
  --storage.tsdb.path=/tmp/prometheus-data \
  --web.listen-address="0.0.0.0:${PORT_TO_USE}"