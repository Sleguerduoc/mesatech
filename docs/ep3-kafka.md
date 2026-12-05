# EP3: seguimiento operativo con Apache Kafka

## Topología

| EC2 | IP privada | Rol |
|---|---|---|
| A mesatech-ec2-a-catalogo-bff | 172.31.29.78 | ms-catalogo (8082): productor y consumidor de `mesatech.catalogo.prioridades`, RDS Catálogo |
| B mesatech-ec2-b-solicitudes | 172.31.25.32 | ms-solicitudes (8081): productor y consumidor de `mesatech.solicitudes.creadas` y `mesatech.solicitudes.estados`, RDS Solicitudes |
| C mesatech-ec2-c-rabbitmq | 172.31.26.114 | RabbitMQ 4.3.7 (flujo de categorías de la EP2) |
| D mesatech-ec2-d-kafka | 172.31.18.68 | Apache Kafka 4.1.1 (KRaft) y Kafka UI (`infra/kafka/user-data-kafka.sh`) |
| E mesatech-ec2-e-web | Elastic IP 54.205.165.199 | React con Nginx por HTTPS (`infra/web/user-data-web.sh`) |
| F mesatech-ec2-f-bff | 172.31.25.197, Elastic IP 54.227.218.48 | BFF (8080), destino de API Gateway (`infra/deploy/user-data-bff.sh`) |

## Tópicos y grupos (3 particiones cada uno)

| Tópico | Key | Productor | Grupo consumidor | Tabla |
|---|---|---|---|---|
| mesatech.solicitudes.creadas | solicitud-{id} | ms-solicitudes | mesatech-solicitudes-creadas-grp | seguimiento_solicitudes |
| mesatech.solicitudes.estados | solicitud-{id} | ms-solicitudes | mesatech-solicitudes-estados-grp | seguimiento_solicitudes |
| mesatech.catalogo.prioridades | prioridad-{id} | ms-catalogo | mesatech-catalogo-prioridades-grp | revisiones_prioridad |
| mesatech.eventos.rechazados | key original | ambos | (revisión en Kafka UI) | - |

Concurrencia por defecto 3 (un hilo por partición). Variables: `KAFKA_CONCURRENCIA_CREADAS`, `KAFKA_CONCURRENCIA_ESTADOS`,
`KAFKA_CONCURRENCIA_PRIORIDADES` y, solo para la prueba de lag, `KAFKA_DEMORA_ESTADOS_MS`.

## Reglas

- Solicitud creada: `prioridadNivel >= 3` → `ATENCION_PREFERENTE`; si no, `ATENCION_NORMAL`.
- Cambio de estado: nuevo estado `RESUELTA` o `CERRADA` → `SALIO_DE_ATENCION`; otro cambio válido → `CONTINUA_EN_SEGUIMIENTO` (se guardan estado anterior y nuevo).
- Cambio de nombre de prioridad: si solo cambian mayúsculas o espacios → `CORRECCION_FORMATO`; si no → `REQUIERE_REVISION`.

## Contratos

DTOs: `SolicitudCreadaEvento`, `SolicitudEstadoEvento` (ms-solicitudes) y `PrioridadNombreEvento` (ms-catalogo).
Ejemplos válidos e inválidos en `infra/kafka/ejemplos/`.

## Despliegue reproducible

1. EC2 D: user data `infra/kafka/user-data-kafka.sh`; crear los tópicos en Kafka UI o con `infra/kafka/crear-topicos.sh`.
2. EC2 A y B (Session Manager):
   ```bash
   sudo -iu ubuntu
   git clone https://github.com/Sleguerduoc/mesatech.git ~/mesatech-ep3 && cd ~/mesatech-ep3
   ./infra/deploy/actualizar-ep3.sh ms-catalogo 172.31.18.68      # en A
   ./infra/deploy/actualizar-ep3.sh ms-solicitudes 172.31.18.68   # en B
   ```
3. EC2 F: user data `infra/deploy/user-data-bff.sh`; en A `sudo systemctl disable --now mesatech-bff`; reasociar la Elastic IP de API Gateway a F.
4. EC2 E: user data `infra/web/user-data-web.sh`; agregar `https://<ip>/` como redirect URI de la SPA y el origen en el CORS de API Gateway.

## Pruebas (EC2 D, desde `~/mesatech-ep3`)

```bash
# Validación: inválido y luego válido con la misma key
./infra/kafka/publicar-json.sh mesatech.solicitudes.creadas solicitud-900 infra/kafka/ejemplos/solicitud-creada-invalido.json
./infra/kafka/publicar-json.sh mesatech.solicitudes.creadas solicitud-900 infra/kafka/ejemplos/solicitud-creada-valido.json
# (igual para solicitud-estado-* y prioridad-nombre-* con key prioridad-2)

# Asignación de particiones y lag por grupo
./infra/kafka/describir-grupos.sh

# Incidente de lag (con KAFKA_DEMORA_ESTADOS_MS=100 en B y concurrencia 1 o 3)
./infra/kafka/medir-lag.sh mesatech-solicitudes-estados-grp ~/lag.csv 400 > ~/lag.out 2>&1 &
sleep 3; ./infra/kafka/publicar-lote.sh 600; wait; tail -3 ~/lag.out
```

## Operación

Log por servicio: `/opt/mesatech/logs/operacion-ms-catalogo.jsonl` y `/opt/mesatech/logs/operacion-ms-solicitudes.jsonl`
(una línea JSON por evento: fechaUtc, nivel, servicio, grupo, tópico, partición, offset, key, eventId, resultado, campo y motivo en rechazos).
Archivo de una ejecución real: `docs/evidencias-ep3/operacion.jsonl`.

Reconstruir un caso:
```bash
grep -h <eventId> /opt/mesatech/logs/*.jsonl
mysql -h <rds> -u admin -p -e "SELECT * FROM mesatech_solicitudes.seguimiento_solicitudes WHERE event_id='<eventId>'"
```
