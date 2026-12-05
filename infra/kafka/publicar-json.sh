#!/usr/bin/env bash
# Publica un archivo JSON de ejemplo en un tópico con la key indicada (EC2 D, desde la raíz del repositorio).
# Asigna un eventId nuevo y la hora UTC actual para que cada ejecución sea un evento distinto y trazable.
# Uso: ./infra/kafka/publicar-json.sh <topico> <key> <archivo.json>
set -euo pipefail
TOPICO=$1; KEY=$2; ARCHIVO=$3
LINEA=$(python3 - "$ARCHIVO" <<'PY'
import json, sys, uuid, datetime
d = json.load(open(sys.argv[1], encoding="utf-8"))
d["eventId"] = str(uuid.uuid4())
d["ocurridoEn"] = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
print(json.dumps(d, ensure_ascii=False))
PY
)
echo "${KEY}|${LINEA}" | sudo docker exec -i mesatech-kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server localhost:29092 --topic "${TOPICO}" \
  --property parse.key=true --property key.separator='|' --producer-property acks=all
echo "Publicado en ${TOPICO} key=${KEY}: ${LINEA}"
