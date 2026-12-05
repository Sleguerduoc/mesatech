package cl.duoc.mesatech.solicitudes.kafka;

import cl.duoc.mesatech.solicitudes.kafka.eventos.SolicitudCreadaEvento;
import cl.duoc.mesatech.solicitudes.kafka.eventos.SolicitudEstadoEvento;
import cl.duoc.mesatech.solicitudes.model.SeguimientoSolicitud;
import cl.duoc.mesatech.solicitudes.service.SeguimientoService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Consumidores de los tópicos de solicitudes. Cada listener recibe el DTO tipado, lo valida, aplica la regla en
 * SeguimientoService (que guarda en RDS Solicitudes) y registra el éxito solo después de guardar.
 */
@Component
public class SolicitudesKafkaListener {

	private final ValidadorEventos validador;
	private final SeguimientoService service;
	private final OperacionLog opLog;
	private final String grupoCreada;
	private final String grupoEstado;
	private final long demoraEstadoMs;

	public SolicitudesKafkaListener(ValidadorEventos validador, SeguimientoService service, OperacionLog opLog,
			@Value("${app.kafka.grupos.solicitud-creada}") String grupoCreada,
			@Value("${app.kafka.grupos.solicitud-estado}") String grupoEstado,
			@Value("${app.kafka.demora-ms.solicitud-estado}") long demoraEstadoMs) {
		this.validador = validador;
		this.service = service;
		this.opLog = opLog;
		this.grupoCreada = grupoCreada;
		this.grupoEstado = grupoEstado;
		this.demoraEstadoMs = demoraEstadoMs;
	}

	@KafkaListener(id = "solicitud-creada", topics = "${app.kafka.topicos.solicitud-creada}",
			groupId = "${app.kafka.grupos.solicitud-creada}", containerFactory = "solicitudCreadaFactory")
	public void onSolicitudCreada(@Payload SolicitudCreadaEvento evento,
			@Header(KafkaHeaders.RECEIVED_TOPIC) String topico,
			@Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
			@Header(KafkaHeaders.OFFSET) long offset,
			@Header(name = KafkaHeaders.RECEIVED_KEY, required = false) String key) {
		if (!validador.esValido(evento, evento.eventId(), grupoCreada, topico, particion, offset, key)) {
			return;
		}
		Optional<SeguimientoSolicitud> guardado = service.registrarCreacion(evento, topico, particion, offset, key);
		registrarResultado(guardado, evento.eventId(), evento.solicitudId(), grupoCreada, topico, particion, offset,
				key);
	}

	@KafkaListener(id = "solicitud-estado", topics = "${app.kafka.topicos.solicitud-estado}",
			groupId = "${app.kafka.grupos.solicitud-estado}", containerFactory = "solicitudEstadoFactory")
	public void onCambioEstado(@Payload SolicitudEstadoEvento evento,
			@Header(KafkaHeaders.RECEIVED_TOPIC) String topico,
			@Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
			@Header(KafkaHeaders.OFFSET) long offset,
			@Header(name = KafkaHeaders.RECEIVED_KEY, required = false) String key) throws InterruptedException {
		if (!validador.esValido(evento, evento.eventId(), grupoEstado, topico, particion, offset, key)) {
			return;
		}
		if (demoraEstadoMs > 0) {
			// Solo para la prueba de consumer lag: simula un procesamiento lento (0 en operación normal)
			Thread.sleep(demoraEstadoMs);
		}
		Optional<SeguimientoSolicitud> guardado = service.registrarCambioEstado(evento, topico, particion, offset,
				key);
		registrarResultado(guardado, evento.eventId(), evento.solicitudId(), grupoEstado, topico, particion, offset,
				key);
	}

	private void registrarResultado(Optional<SeguimientoSolicitud> guardado, String eventId, Long solicitudId,
			String grupo, String topico, int particion, long offset, String key) {
		if (guardado.isEmpty()) {
			opLog.registro("INFO", "CONSUMO").con("grupo", grupo).con("topico", topico).con("particion", particion)
					.con("offset", offset).con("key", key).con("eventId", eventId)
					.con("resultado", "DUPLICADO_IGNORADO").escribir();
			return;
		}
		SeguimientoSolicitud s = guardado.get();
		opLog.registro("INFO", "CONSUMO").con("grupo", grupo).con("topico", topico).con("particion", particion)
				.con("offset", offset).con("key", key).con("eventId", eventId).con("solicitudId", solicitudId)
				.con("resultado", "GUARDADO").con("decision", s.getDecision())
				.con("tabla", "seguimiento_solicitudes").escribir();
	}
}
