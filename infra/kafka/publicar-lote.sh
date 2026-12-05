#!/usr/bin/env bash
# Lote para la prueba de consumer lag: N eventos válidos de cambio de estado repartidos en 30 keys fijas
# (solicitud-9001 .. solicitud-9030), siempre la misma distribución de keys en cada ejecución.
# Uso: ./infra/kafka/publicar-lote.sh <cantidad> [etiqueta]
set -euo pipefail
N=${1:-300}; ETQ=${2:-lote}
python3 - "$N" <<'PY' > /tmp/lote.txt
import json, sys, uuid, datetime
n = int(sys.argv[1])
pares = [("CREADA","ASIGNADA"),("ASIGNADA","EN_PROCESO"),("EN_PROCESO","RESUELTA"),("RESUELTA","CERRADA")]
ahora = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
for i in range(n):
    sid = 9001 + (i % 30)
    a, b = pares[(i // 30) % 4]
    ev = {"eventId": str(uuid.uuid4()), "tipoEvento": "SOLICITUD_ESTADO_CAMBIADO", "solicitudId": sid,
          "estadoAnterior": a, "estadoNuevo": b, "ocurridoEn": ahora}
    print(f"solicitud-{sid}|{json.dumps(ev)}")
PY
echo "$(date -u +%Y-%m-%dT%H:%M:%SZ) inicio publicacion ${ETQ}: ${N} eventos"
sudo docker exec -i mesatech-kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:29092 \
  --topic mesatech.solicitudes.estados --property parse.key=true --property key.separator='|' < /tmp/lote.txt
echo "$(date -u +%Y-%m-%dT%H:%M:%SZ) fin publicacion ${ETQ}"
