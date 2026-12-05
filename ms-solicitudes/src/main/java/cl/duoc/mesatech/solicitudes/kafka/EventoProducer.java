package cl.duoc.mesatech.solicitudes.kafka;

import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Publica eventos de negocio y espera la confirmación del broker (acks=all). Los reintentos ante fallos
 * transitorios los hace el cliente Kafka (retries, acotados por delivery.timeout.ms). Si al final falla,
 * se registra ENVIO_FALLIDO: la operación de negocio ya quedó guardada y no se revierte.
 */
@Component
public class EventoProducer {

	private static final long ESPERA_CONFIRMACION_S = 20;

	private final KafkaTemplate<String, String> kafkaTemplate;
	private final OperacionLog opLog;

	public EventoProducer(KafkaTemplate<String, String> kafkaTemplate, OperacionLog opLog) {
		this.kafkaTemplate = kafkaTemplate;
		this.opLog = opLog;
	}

	public boolean publicar(String topico, String key, String eventId, Object evento) {
		try {
			String json = Json.MAPPER.writeValueAsString(evento);
			SendResult<String, String> resultado = kafkaTemplate.send(topico, key, json)
					.get(ESPERA_CONFIRMACION_S, TimeUnit.SECONDS);
			RecordMetadata meta = resultado.getRecordMetadata();
			opLog.registro("INFO", "PRODUCCION").con("topico", topico).con("particion", meta.partition())
					.con("offset", meta.offset()).con("key", key).con("eventId", eventId)
					.con("resultado", "ENVIO_CONFIRMADO").escribir();
			return true;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			registrarFallo(topico, key, eventId, e);
			return false;
		} catch (Exception e) {
			registrarFallo(topico, key, eventId, e);
			return false;
		}
	}

	private void registrarFallo(String topico, String key, String eventId, Exception e) {
		Throwable causa = e.getCause() != null ? e.getCause() : e;
		opLog.registro("ERROR", "PRODUCCION").con("topico", topico).con("key", key).con("eventId", eventId)
				.con("resultado", "ENVIO_FALLIDO")
				.con("motivo", causa.getClass().getSimpleName() + ": " + causa.getMessage()).escribir();
	}
}
