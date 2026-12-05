package cl.duoc.mesatech.catalogo.service;

import cl.duoc.mesatech.catalogo.kafka.eventos.PrioridadNombreEvento;
import cl.duoc.mesatech.catalogo.model.RevisionPrioridad;
import cl.duoc.mesatech.catalogo.repository.RevisionPrioridadRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

/**
 * Regla del cambio de nombre de una prioridad: si los nombres solo difieren en mayúsculas o espacios es una
 * corrección de formato; cualquier otra diferencia requiere revisión del responsable del catálogo.
 */
@Service
public class RevisionPrioridadService {

	private final RevisionPrioridadRepository repository;

	public RevisionPrioridadService(RevisionPrioridadRepository repository) {
		this.repository = repository;
	}

	/** Minúsculas, sin espacios al inicio o final y con espacios internos colapsados a uno. */
	static String normalizar(String nombre) {
		return nombre.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
	}

	@Transactional
	public Optional<RevisionPrioridad> registrar(PrioridadNombreEvento e, String topico, int particion, long offset,
			String key) {
		if (repository.existsById(e.eventId())) {
			return Optional.empty();
		}
		boolean soloFormato = normalizar(e.nombreAnterior()).equals(normalizar(e.nombreNuevo()));
		RevisionPrioridad r = new RevisionPrioridad();
		r.setEventId(e.eventId());
		r.setPrioridadId(e.prioridadId());
		r.setNombreAnterior(e.nombreAnterior());
		r.setNombreNuevo(e.nombreNuevo());
		r.setDecision(soloFormato ? "CORRECCION_FORMATO" : "REQUIERE_REVISION");
		r.setDetalle(soloFormato
				? "Solo cambian mayusculas o espacios: se registra como correccion de formato"
				: "El nombre cambia mas alla de mayusculas o espacios: requiere revision del catalogo");
		r.setTopico(topico);
		r.setParticion(particion);
		r.setOffsetKafka(offset);
		r.setKafkaKey(key);
		r.setOcurridoEn(e.ocurridoEn());
		r.setProcesadoEn(LocalDateTime.now());
		return Optional.of(repository.save(r));
	}
}
