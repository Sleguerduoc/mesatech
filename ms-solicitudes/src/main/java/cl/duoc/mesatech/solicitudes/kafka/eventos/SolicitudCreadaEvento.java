package cl.duoc.mesatech.solicitudes.kafka.eventos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Contrato del tópico mesatech.solicitudes.creadas. Key: "solicitud-{solicitudId}".
 * No incluye datos personales del solicitante (oid, correo): no son necesarios para la decisión.
 */
public record SolicitudCreadaEvento(
		@NotBlank(message = "es obligatorio")
		@Pattern(regexp = Formatos.UUID, message = "debe ser un UUID")
		String eventId,

		@NotBlank(message = "es obligatorio")
		@Pattern(regexp = "SOLICITUD_CREADA", message = "debe ser SOLICITUD_CREADA")
		String tipoEvento,

		@NotNull(message = "es obligatorio")
		@Positive(message = "debe ser mayor que 0")
		Long solicitudId,

		@NotNull(message = "es obligatorio")
		@Positive(message = "debe ser mayor que 0")
		Long categoriaId,

		@NotNull(message = "es obligatorio")
		@Positive(message = "debe ser mayor que 0")
		Long prioridadId,

		// Niveles del catálogo: 1 Baja, 2 Media, 3 Alta, 4 Crítica
		@NotNull(message = "es obligatorio")
		@Min(value = 1, message = "debe estar entre 1 y 4")
		@Max(value = 4, message = "debe estar entre 1 y 4")
		Integer prioridadNivel,

		@NotBlank(message = "es obligatorio")
		@Size(max = 150, message = "no puede superar 150 caracteres")
		String titulo,

		@NotBlank(message = "es obligatorio")
		@Pattern(regexp = Formatos.FECHA_UTC, message = "debe ser fecha ISO-8601 en UTC (ej. 2026-12-05T22:10:00Z)")
		String ocurridoEn) {
}
