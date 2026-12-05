package cl.duoc.mesatech.solicitudes.kafka;

import org.apache.kafka.common.serialization.Deserializer;

/**
 * Convierte el JSON del mensaje en el DTO tipado del tópico. Si el JSON está mal formado lanza una
 * excepción que captura ErrorHandlingDeserializer y el mensaje se envía al error handler (rechazo).
 */
public class JsonDtoDeserializer<T> implements Deserializer<T> {

	private final Class<T> tipo;

	public JsonDtoDeserializer(Class<T> tipo) {
		this.tipo = tipo;
	}

	@Override
	public T deserialize(String topic, byte[] data) {
		if (data == null) {
			return null;
		}
		return Json.MAPPER.readValue(data, tipo);
	}
}
