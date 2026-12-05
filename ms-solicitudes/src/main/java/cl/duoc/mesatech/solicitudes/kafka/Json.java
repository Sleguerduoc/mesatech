package cl.duoc.mesatech.solicitudes.kafka;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** Mapper JSON compartido por productor, deserializador y log operativo. */
public final class Json {

	public static final JsonMapper MAPPER = JsonMapper.builder()
			.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
			.build();

	private Json() {
	}
}
