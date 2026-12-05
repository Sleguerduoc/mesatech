#!/usr/bin/env bash
# Registra cada 2 s el lag por partición de un grupo hasta que el lag total vuelve a 0 (o se cumple el máximo).
# Salida CSV: fechaUtc,grupo,topico,particion,current_offset,log_end_offset,lag,consumer_id
# Uso: ./infra/kafka/medir-lag.sh <grupo> <archivo.csv> [max_segundos]
set -uo pipefail
GRUPO=$1; SALIDA=$2; MAX=${3:-600}
echo "fechaUtc,grupo,topico,particion,current_offset,log_end_offset,lag,consumer_id" > "$SALIDA"
INICIO=$(date +%s); VISTO_LAG=0
while true; do
  T=$(date -u +%Y-%m-%dT%H:%M:%SZ)
  FILAS=$(sudo docker exec mesatech-kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:29092 \
    --describe --group "$GRUPO" 2>/dev/null | awk -v t="$T" 'NR>1 && $2 ~ /mesatech/ {print t","$1","$2","$3","$4","$5","$6","$7}')
  echo "$FILAS" >> "$SALIDA"
  TOTAL=$(echo "$FILAS" | awk -F, '{s+=$7} END {print s+0}')
  echo "$T lag total=$TOTAL"
  [ "$TOTAL" -gt 0 ] && VISTO_LAG=1
  if [ "$VISTO_LAG" = 1 ] && [ "$TOTAL" -eq 0 ]; then echo "Recuperado en $(( $(date +%s) - INICIO )) s"; break; fi
  [ $(( $(date +%s) - INICIO )) -ge "$MAX" ] && { echo "Tiempo maximo alcanzado"; break; }
  sleep 2
done
