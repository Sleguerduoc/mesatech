-- EP3. RDS Catálogo (mesatech-rds-catalogo). Resultado de la regla de cambio de nombre de prioridad.
-- Ejecutar con el usuario maestro desde la EC2 A. El usuario de aplicación ya tiene DML sobre la base.
USE mesatech_catalogo;

CREATE TABLE IF NOT EXISTS revisiones_prioridad (
  event_id         VARCHAR(36)  NOT NULL,
  prioridad_id     BIGINT       NOT NULL,
  nombre_anterior  VARCHAR(50)  NOT NULL,
  nombre_nuevo     VARCHAR(50)  NOT NULL,
  decision         VARCHAR(40)  NOT NULL,   -- REQUIERE_REVISION | CORRECCION_FORMATO
  detalle          VARCHAR(300) NOT NULL,
  topico           VARCHAR(100) NOT NULL,
  particion        INT          NOT NULL,
  offset_kafka     BIGINT       NOT NULL,
  kafka_key        VARCHAR(60)  NULL,
  ocurrido_en      VARCHAR(40)  NOT NULL,
  procesado_en     DATETIME(6)  NOT NULL,
  PRIMARY KEY (event_id),
  KEY ix_revisiones_prioridad (prioridad_id)
) ENGINE=InnoDB;
