package cl.duoc.mesatech.solicitudes.kafka;

import cl.duoc.mesatech.solicitudes.kafka.eventos.SolicitudCreadaEvento;
import cl.duoc.mesatech.solicitudes.kafka.eventos.SolicitudEstadoEvento;
import cl.duoc.mesatech.solicitudes.model.EstadoSolicitud;
import cl.duoc.mesatech.solicitudes.model.Solicitud;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/** Arma los eventos de solicitudes a partir de la operación de negocio ya guardada y los publica. */
@Component
public class EventosSolicitudPublisher {

	private final EventoProducer producer;
	private final String topicoCreada;
	private final String topicoEstado;

	public EventosSolicitudPublisher(EventoProducer producer,
			@Value("${app.kafka.topicos.solicitud-creada}") String topicoCreada,
			@Value("${app.kafka.topicos.solicitud-estado}") String topicoEstado) {
		this.producer = producer;
		this.topicoCreada = topicoCreada;
		this.topicoEstado = topicoEstado;
	}

	/** Key de todos los eventos de una solicitud: así quedan en la misma partición y en orden. */
	public static String key(Long solicitudId) {
		return "solicitud-" + solicitudId;
	}

	public void solicitudCreada(Solicitud s, Integer prioridadNivel) {
		String eventId = UUID.randomUUID().toString();
		SolicitudCreadaEvento evento = new SolicitudCreadaEvento(eventId, "SOLICITUD_CREADA", s.getId(),
				s.getCategoriaId(), s.getPrioridadId(), prioridadNivel, s.getTitulo(), Instant.now().toString());
		producer.publicar(topicoCreada, key(s.getId()), eventId, evento);
	}

	public void estadoCambiado(Solicitud s, EstadoSolicitud anterior) {
		String eventId = UUID.randomUUID().toString();
		SolicitudEstadoEvento evento = new SolicitudEstadoEvento(eventId, "SOLICITUD_ESTADO_CAMBIADO", s.getId(),
				anterior.name(), s.getEstado().name(), Instant.now().toString());
		producer.publicar(topicoEstado, key(s.getId()), eventId, evento);
	}
}
