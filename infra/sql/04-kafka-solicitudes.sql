-- EP3. RDS Solicitudes (mesatech-rds-solicitudes). Resultado de las reglas de creación y cambio de estado.
-- Ejecutar con el usuario maestro desde la EC2 B. El usuario de aplicación ya tiene DML sobre la base.
USE mesatech_solicitudes;

CREATE TABLE IF NOT EXISTS seguimiento_solicitudes (
  event_id         VARCHAR(36)  NOT NULL,
  tipo_evento      VARCHAR(40)  NOT NULL,   -- SOLICITUD_CREADA | SOLICITUD_ESTADO_CAMBIADO
  solicitud_id     BIGINT       NOT NULL,
  decision         VARCHAR(40)  NOT NULL,   -- ATENCION_PREFERENTE | ATENCION_NORMAL | SALIO_DE_ATENCION | CONTINUA_EN_SEGUIMIENTO
  detalle          VARCHAR(300) NOT NULL,
  prioridad_nivel  INT          NULL,
  estado_anterior  VARCHAR(20)  NULL,
  estado_nuevo     VARCHAR(20)  NULL,
  topico           VARCHAR(100) NOT NULL,
  particion        INT          NOT NULL,
  offset_kafka     BIGINT       NOT NULL,
  kafka_key        VARCHAR(60)  NULL,
  ocurrido_en      VARCHAR(40)  NOT NULL,
  procesado_en     DATETIME(6)  NOT NULL,
  PRIMARY KEY (event_id),
  KEY ix_seguimiento_solicitud (solicitud_id)
) ENGINE=InnoDB;
