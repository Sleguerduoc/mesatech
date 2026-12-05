package cl.duoc.mesatech.catalogo.kafka.eventos;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Contrato del tópico mesatech.catalogo.prioridades. Key: "prioridad-{prioridadId}", para que los cambios de
 * una misma prioridad queden en la misma partición y se procesen en orden.
 */
public record PrioridadNombreEvento(
		@NotBlank(message = "es obligatorio")
		@Pattern(regexp = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
				message = "debe ser un UUID")
		String eventId,

		@NotBlank(message = "es obligatorio")
		@Pattern(regexp = "PRIORIDAD_NOMBRE_CAMBIADO", message = "debe ser PRIORIDAD_NOMBRE_CAMBIADO")
		String tipoEvento,

		@NotNull(message = "es obligatorio")
		@Positive(message = "debe ser mayor que 0")
		Long prioridadId,

		// Mismas reglas que el nombre de una prioridad en el catálogo (columna VARCHAR(50))
		@NotBlank(message = "es obligatorio")
		@Size(max = 50, message = "no puede superar 50 caracteres")
		String nombreAnterior,

		@NotBlank(message = "es obligatorio")
		@Size(max = 50, message = "no puede superar 50 caracteres")
		String nombreNuevo,

		@NotBlank(message = "es obligatorio")
		@Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d{1,9})?Z$",
				message = "debe ser fecha ISO-8601 en UTC (ej. 2026-12-05T22:10:00Z)")
		String ocurridoEn) {

	/** Si el texto es idéntico no hubo cambio de nombre y el evento no corresponde. */
	@JsonIgnore
	@AssertTrue(message = "nombreNuevo debe ser distinto de nombreAnterior")
	public boolean isNombreCambiado() {
		return nombreAnterior == null || nombreNuevo == null || !nombreAnterior.equals(nombreNuevo);
	}
}
