package cl.duoc.mesatech.catalogo.kafka;

import cl.duoc.mesatech.catalogo.kafka.eventos.PrioridadNombreEvento;
import cl.duoc.mesatech.catalogo.model.Prioridad;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/** Publica PRIORIDAD_NOMBRE_CAMBIADO cuando la actualización de una prioridad cambia su nombre. */
@Component
public class EventosPrioridadPublisher {

	private final EventoProducer producer;
	private final String topico;

	public EventosPrioridadPublisher(EventoProducer producer,
			@Value("${app.kafka.topicos.prioridad-nombre}") String topico) {
		this.producer = producer;
		this.topico = topico;
	}

	public static String key(Long prioridadId) {
		return "prioridad-" + prioridadId;
	}

	public void nombreCambiado(Prioridad p, String nombreAnterior) {
		String eventId = UUID.randomUUID().toString();
		PrioridadNombreEvento evento = new PrioridadNombreEvento(eventId, "PRIORIDAD_NOMBRE_CAMBIADO", p.getId(),
				nombreAnterior, p.getNombre(), Instant.now().toString());
		producer.publicar(topico, key(p.getId()), eventId, evento);
	}
}
