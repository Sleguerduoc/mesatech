#!/usr/bin/env bash
# EP3: actualiza un microservicio existente (EC2 A o B) con Kafka.
# Agrega KAFKA_BOOTSTRAP_SERVERS a /etc/mesatech/<servicio>.env, crea la tabla de resultados en su RDS
# (pide la contraseña del usuario maestro admin) y recompila e instala el servicio.
# Uso (desde la raíz del repositorio): ./infra/deploy/actualizar-ep3.sh ms-catalogo|ms-solicitudes <ip-privada-kafka>
set -euo pipefail
SVC=$1; KAFKA_IP=$2
RAIZ=$(cd "$(dirname "$0")/../.." && pwd)
ENV=/etc/mesatech/${SVC}.env

sudo mkdir -p /opt/mesatech/logs
sudo chown -R ubuntu:ubuntu /opt/mesatech

set_var() {
  if sudo grep -q "^$1=" "$ENV"; then sudo sed -i "s|^$1=.*|$1=$2|" "$ENV"; else echo "$1=$2" | sudo tee -a "$ENV" >/dev/null; fi
}
set_var KAFKA_BOOTSTRAP_SERVERS "${KAFKA_IP}:9092"
case "$SVC" in
  ms-catalogo)    set_var SERVER_ADDRESS 0.0.0.0; SQL=03-kafka-catalogo.sql ;;
  ms-solicitudes) SQL=04-kafka-solicitudes.sql ;;
  *) echo "Servicio no reconocido: $SVC"; exit 1 ;;
esac
echo "== Variables de ${ENV} (contraseñas ocultas)"
sudo sed -E 's/(PASSWORD=).*/\1********/' "$ENV"

DB_HOST=$(sudo grep '^DB_HOST=' "$ENV" | cut -d= -f2)
echo "== Tabla de resultados en ${DB_HOST} (${SQL})"
mysql -h "$DB_HOST" -u admin -p < "${RAIZ}/infra/sql/${SQL}"

echo "== Compilación e instalación"
"${RAIZ}/infra/deploy/instalar-servicio.sh" "$SVC"
