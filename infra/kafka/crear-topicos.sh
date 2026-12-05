#!/usr/bin/env bash
# Alternativa por línea de comandos a la creación desde Kafka UI: 3 particiones por tópico (EC2 D).
set -euo pipefail
K="sudo docker exec mesatech-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:29092"
for T in mesatech.solicitudes.creadas mesatech.solicitudes.estados mesatech.catalogo.prioridades mesatech.eventos.rechazados; do
  $K --create --if-not-exists --topic "$T" --partitions 3 --replication-factor 1
done
$K --describe | grep -E "Topic: mesatech" | grep PartitionCount
