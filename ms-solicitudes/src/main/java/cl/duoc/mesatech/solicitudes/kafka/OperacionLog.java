package cl.duoc.mesatech.solicitudes.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Escribe una línea JSON por operación Kafka (logger OPERACION -> operacion.jsonl). Nunca se registran tokens,
 * contraseñas ni datos personales: solo identificadores técnicos, decisión y motivo.
 */
@Component
public class OperacionLog {

	private static final Logger log = LoggerFactory.getLogger("OPERACION");

	private final String servicio;

	public OperacionLog(@Value("${spring.application.name}") String servicio) {
		this.servicio = servicio;
	}

	public Registro registro(String nivel, String operacion) {
		return new Registro(nivel, operacion);
	}

	public final class Registro {
		private final Map<String, Object> campos = new LinkedHashMap<>();
		private final String nivel;

		private Registro(String nivel, String operacion) {
			this.nivel = nivel;
			campos.put("fechaUtc", Instant.now().toString());
			campos.put("nivel", nivel);
			campos.put("servicio", servicio);
			campos.put("operacion", operacion);
		}

		public Registro con(String clave, Object valor) {
			campos.put(clave, valor);
			return this;
		}

		public void escribir() {
			String linea = Json.MAPPER.writeValueAsString(campos);
			switch (nivel) {
				case "ERROR" -> log.error(linea);
				case "WARN" -> log.warn(linea);
				default -> log.info(linea);
			}
		}
	}
}
