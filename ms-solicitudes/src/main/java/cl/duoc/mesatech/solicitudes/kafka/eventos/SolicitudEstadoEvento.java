package cl.duoc.mesatech.solicitudes.kafka.eventos;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/**
 * Contrato del tópico mesatech.solicitudes.estados. Key: "solicitud-{solicitudId}" (la misma key que la
 * creación, para que todos los eventos de una solicitud queden en la misma partición y en orden).
 */
public record SolicitudEstadoEvento(
		@NotBlank(message = "es obligatorio")
		@Pattern(regexp = Formatos.UUID, message = "debe ser un UUID")
		String eventId,

		@NotBlank(message = "es obligatorio")
		@Pattern(regexp = "SOLICITUD_ESTADO_CAMBIADO", message = "debe ser SOLICITUD_ESTADO_CAMBIADO")
		String tipoEvento,

		@NotNull(message = "es obligatorio")
		@Positive(message = "debe ser mayor que 0")
		Long solicitudId,

		@NotBlank(message = "es obligatorio")
		@Pattern(regexp = Formatos.ESTADO, message = "debe ser un estado válido (CREADA, ASIGNADA, EN_PROCESO, RESUELTA, CERRADA, CANCELADA)")
		String estadoAnterior,

		@NotBlank(message = "es obligatorio")
		@Pattern(regexp = Formatos.ESTADO, message = "debe ser un estado válido (CREADA, ASIGNADA, EN_PROCESO, RESUELTA, CERRADA, CANCELADA)")
		String estadoNuevo,

		@NotBlank(message = "es obligatorio")
		@Pattern(regexp = Formatos.FECHA_UTC, message = "debe ser fecha ISO-8601 en UTC (ej. 2026-12-05T22:10:00Z)")
		String ocurridoEn) {

	/** Un cambio de estado debe pasar a un estado distinto del anterior. */
	@JsonIgnore
	@AssertTrue(message = "estadoNuevo debe ser distinto de estadoAnterior")
	public boolean isCambioReal() {
		return estadoAnterior == null || estadoNuevo == null || !estadoAnterior.equals(estadoNuevo);
	}
}
