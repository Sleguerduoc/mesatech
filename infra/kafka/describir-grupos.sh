#!/usr/bin/env bash
# Muestra por grupo y partición: CURRENT-OFFSET, LOG-END-OFFSET, LAG y el miembro asignado (EC2 D).
set -euo pipefail
G="sudo docker exec mesatech-kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:29092"
for GRUPO in mesatech-solicitudes-creadas-grp mesatech-solicitudes-estados-grp mesatech-catalogo-prioridades-grp; do
  echo "===== $(date -u +%Y-%m-%dT%H:%M:%SZ) grupo ${GRUPO}"
  $G --describe --group "$GRUPO"
  $G --describe --group "$GRUPO" --members
done
