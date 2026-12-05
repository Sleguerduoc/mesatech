package cl.duoc.mesatech.solicitudes.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CrearSolicitudRequest(
		@NotBlank(message = "el título es obligatorio")
		@Size(max = 150, message = "el título no puede superar 150 caracteres")
		String titulo,

		@NotBlank(message = "la descripción es obligatoria")
		@Size(max = 2000, message = "la descripción no puede superar 2000 caracteres")
		String descripcion,

		@NotNull(message = "la categoría es obligatoria")
		Long categoriaId,

		@NotNull(message = "la prioridad es obligatoria")
		Long prioridadId,

		@NotBlank(message = "el identificador del solicitante es obligatorio")
		String solicitanteOid,

		String solicitanteEmail,

		// Nivel de la prioridad (lo envía el BFF desde ms-catalogo); se usa en el evento SOLICITUD_CREADA
		@Min(value = 1, message = "el nivel de prioridad debe estar entre 1 y 4")
		@Max(value = 4, message = "el nivel de prioridad debe estar entre 1 y 4")
		Integer prioridadNivel) {
}
