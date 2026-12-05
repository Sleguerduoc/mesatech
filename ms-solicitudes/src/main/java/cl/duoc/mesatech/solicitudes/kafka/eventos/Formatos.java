package cl.duoc.mesatech.solicitudes.kafka.eventos;

/** Expresiones regulares compartidas por los contratos de eventos. */
public final class Formatos {

	public static final String UUID = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$";
	public static final String FECHA_UTC = "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d{1,9})?Z$";
	public static final String ESTADO = "^(CREADA|ASIGNADA|EN_PROCESO|RESUELTA|CERRADA|CANCELADA)$";

	private Formatos() {
	}
}
