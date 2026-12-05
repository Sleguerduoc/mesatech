package cl.duoc.mesatech.solicitudes.kafka;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Valida el DTO recibido por el listener con Bean Validation antes de aplicar la regla. Si hay violaciones
 * registra el rechazo con campo y motivo, lo publica en mesatech.eventos.rechazados y devuelve false:
 * el evento inválido no produce escritura de negocio y su offset se confirma para seguir con el siguiente.
 */
@Component
public class ValidadorEventos {

	private final Validator validator;
	private final OperacionLog opLog;
	private final KafkaTemplate<String, String> kafkaTemplate;
	private final String topicoRechazados;
	private final String servicio;

	public ValidadorEventos(Validator validator, OperacionLog opLog, KafkaTemplate<String, String> kafkaTemplate,
			@Value("${app.kafka.topicos.rechazados}") String topicoRechazados,
			@Value("${spring.application.name}") String servicio) {
		this.validator = validator;
		this.opLog = opLog;
		this.kafkaTemplate = kafkaTemplate;
		this.topicoRechazados = topicoRechazados;
		this.servicio = servicio;
	}

	public <T> boolean esValido(T evento, String eventId, String grupo, String topico, int particion, long offset,
			String key) {
		Set<ConstraintViolation<T>> violaciones = validator.validate(evento);
		if (violaciones.isEmpty()) {
			return true;
		}
		List<ConstraintViolation<T>> ordenadas = violaciones.stream()
				.sorted(Comparator.comparing(v -> v.getPropertyPath().toString())).toList();
		String campo = String.join(",", ordenadas.stream().map(v -> v.getPropertyPath().toString()).toList());
		String motivo = String.join("; ", ordenadas.stream()
				.map(v -> v.getPropertyPath() + " " + v.getMessage()).toList());

		opLog.registro("WARN", "CONSUMO").con("grupo", grupo).con("topico", topico).con("particion", particion)
				.con("offset", offset).con("key", key).con("eventId", eventId).con("resultado", "RECHAZADO_VALIDACION")
				.con("campo", campo).con("motivo", motivo).con("destino", topicoRechazados).escribir();

		Map<String, Object> rechazo = new LinkedHashMap<>();
		rechazo.put("servicio", servicio);
		rechazo.put("grupo", grupo);
		rechazo.put("topicoOrigen", topico);
		rechazo.put("particion", particion);
		rechazo.put("offset", offset);
		rechazo.put("eventId", eventId);
		rechazo.put("campo", campo);
		rechazo.put("motivo", motivo);
		kafkaTemplate.send(topicoRechazados, key, Json.MAPPER.writeValueAsString(rechazo));
		return false;
	}
}
