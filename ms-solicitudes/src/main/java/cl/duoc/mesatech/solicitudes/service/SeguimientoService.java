package cl.duoc.mesatech.solicitudes.service;

import cl.duoc.mesatech.solicitudes.kafka.eventos.SolicitudCreadaEvento;
import cl.duoc.mesatech.solicitudes.kafka.eventos.SolicitudEstadoEvento;
import cl.duoc.mesatech.solicitudes.model.SeguimientoSolicitud;
import cl.duoc.mesatech.solicitudes.repository.SeguimientoSolicitudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

/**
 * Reglas de negocio de los eventos de solicitudes. Cada decisión se guarda en seguimiento_solicitudes
 * (RDS Solicitudes, propiedad de ms-solicitudes).
 */
@Service
public class SeguimientoService {

	/** Nivel desde el cual una solicitud requiere atención preferente: 3 = Alta, 4 = Crítica. */
	public static final int NIVEL_PRIORIDAD_ALTA = 3;

	/** Estados con los que la solicitud sale de atención. */
	private static final Set<String> ESTADOS_SALIDA = Set.of("RESUELTA", "CERRADA");

	private final SeguimientoSolicitudRepository repository;

	public SeguimientoService(SeguimientoSolicitudRepository repository) {
		this.repository = repository;
	}

	/** Devuelve vacío si el evento ya se había procesado (idempotencia por eventId). */
	@Transactional
	public Optional<SeguimientoSolicitud> registrarCreacion(SolicitudCreadaEvento e, String topico, int particion,
			long offset, String key) {
		if (repository.existsById(e.eventId())) {
			return Optional.empty();
		}
		boolean preferente = e.prioridadNivel() >= NIVEL_PRIORIDAD_ALTA;
		SeguimientoSolicitud s = base(e.eventId(), e.tipoEvento(), e.solicitudId(), e.ocurridoEn(), topico,
				particion, offset, key);
		s.setPrioridadNivel(e.prioridadNivel());
		s.setDecision(preferente ? "ATENCION_PREFERENTE" : "ATENCION_NORMAL");
		s.setDetalle(preferente
				? "Prioridad nivel " + e.prioridadNivel() + " (alta): requiere atencion preferente"
				: "Prioridad nivel " + e.prioridadNivel() + ": registrada para atencion normal");
		return Optional.of(repository.save(s));
	}

	@Transactional
	public Optional<SeguimientoSolicitud> registrarCambioEstado(SolicitudEstadoEvento e, String topico,
			int particion, long offset, String key) {
		if (repository.existsById(e.eventId())) {
			return Optional.empty();
		}
		boolean sale = ESTADOS_SALIDA.contains(e.estadoNuevo());
		SeguimientoSolicitud s = base(e.eventId(), e.tipoEvento(), e.solicitudId(), e.ocurridoEn(), topico,
				particion, offset, key);
		s.setEstadoAnterior(e.estadoAnterior());
		s.setEstadoNuevo(e.estadoNuevo());
		s.setDecision(sale ? "SALIO_DE_ATENCION" : "CONTINUA_EN_SEGUIMIENTO");
		s.setDetalle(e.estadoAnterior() + " -> " + e.estadoNuevo()
				+ (sale ? ": la solicitud salio de atencion" : ": la solicitud continua en seguimiento"));
		return Optional.of(repository.save(s));
	}

	private SeguimientoSolicitud base(String eventId, String tipo, Long solicitudId, String ocurridoEn,
			String topico, int particion, long offset, String key) {
		SeguimientoSolicitud s = new SeguimientoSolicitud();
		s.setEventId(eventId);
		s.setTipoEvento(tipo);
		s.setSolicitudId(solicitudId);
		s.setOcurridoEn(ocurridoEn);
		s.setTopico(topico);
		s.setParticion(particion);
		s.setOffsetKafka(offset);
		s.setKafkaKey(key);
		s.setProcesadoEn(LocalDateTime.now());
		return s;
	}
}
