package cl.duoc.mesatech.catalogo.kafka;

import cl.duoc.mesatech.catalogo.kafka.eventos.PrioridadNombreEvento;
import cl.duoc.mesatech.catalogo.model.RevisionPrioridad;
import cl.duoc.mesatech.catalogo.service.RevisionPrioridadService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Consumidor del tópico de prioridades: DTO tipado, validación, regla en el service y log tras guardar. */
@Component
public class PrioridadesKafkaListener {

	private final ValidadorEventos validador;
	private final RevisionPrioridadService service;
	private final OperacionLog opLog;
	private final String grupo;

	public PrioridadesKafkaListener(ValidadorEventos validador, RevisionPrioridadService service, OperacionLog opLog,
			@Value("${app.kafka.grupos.prioridad-nombre}") String grupo) {
		this.validador = validador;
		this.service = service;
		this.opLog = opLog;
		this.grupo = grupo;
	}

	@KafkaListener(id = "prioridad-nombre", topics = "${app.kafka.topicos.prioridad-nombre}",
			groupId = "${app.kafka.grupos.prioridad-nombre}", containerFactory = "prioridadNombreFactory")
	public void onCambioNombre(@Payload PrioridadNombreEvento evento,
			@Header(KafkaHeaders.RECEIVED_TOPIC) String topico,
			@Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
			@Header(KafkaHeaders.OFFSET) long offset,
			@Header(name = KafkaHeaders.RECEIVED_KEY, required = false) String key) {
		if (!validador.esValido(evento, evento.eventId(), grupo, topico, particion, offset, key)) {
			return;
		}
		Optional<RevisionPrioridad> guardado = service.registrar(evento, topico, particion, offset, key);
		if (guardado.isEmpty()) {
			opLog.registro("INFO", "CONSUMO").con("grupo", grupo).con("topico", topico).con("particion", particion)
					.con("offset", offset).con("key", key).con("eventId", evento.eventId())
					.con("resultado", "DUPLICADO_IGNORADO").escribir();
			return;
		}
		opLog.registro("INFO", "CONSUMO").con("grupo", grupo).con("topico", topico).con("particion", particion)
				.con("offset", offset).con("key", key).con("eventId", evento.eventId())
				.con("prioridadId", evento.prioridadId()).con("resultado", "GUARDADO")
				.con("decision", guardado.get().getDecision()).con("tabla", "revisiones_prioridad").escribir();
	}
}
