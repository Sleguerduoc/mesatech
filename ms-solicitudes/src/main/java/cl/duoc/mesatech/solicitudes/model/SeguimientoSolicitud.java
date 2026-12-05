package cl.duoc.mesatech.solicitudes.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Resultado de aplicar la regla de negocio a un evento Kafka de solicitudes (tabla seguimiento_solicitudes,
 * RDS Solicitudes). La clave es el eventId: un evento repetido no genera una segunda fila.
 */
@Entity
@Table(name = "seguimiento_solicitudes")
public class SeguimientoSolicitud {

	@Id
	@Column(name = "event_id", length = 36)
	private String eventId;

	@Column(name = "tipo_evento", nullable = false, length = 40)
	private String tipoEvento;

	@Column(name = "solicitud_id", nullable = false)
	private Long solicitudId;

	@Column(name = "decision", nullable = false, length = 40)
	private String decision;

	@Column(name = "detalle", nullable = false, length = 300)
	private String detalle;

	@Column(name = "prioridad_nivel")
	private Integer prioridadNivel;

	@Column(name = "estado_anterior", length = 20)
	private String estadoAnterior;

	@Column(name = "estado_nuevo", length = 20)
	private String estadoNuevo;

	@Column(name = "topico", nullable = false, length = 100)
	private String topico;

	@Column(name = "particion", nullable = false)
	private Integer particion;

	@Column(name = "offset_kafka", nullable = false)
	private Long offsetKafka;

	@Column(name = "kafka_key", length = 60)
	private String kafkaKey;

	@Column(name = "ocurrido_en", nullable = false, length = 40)
	private String ocurridoEn;

	@Column(name = "procesado_en", nullable = false)
	private LocalDateTime procesadoEn;

	public String getEventId() { return eventId; }
	public void setEventId(String eventId) { this.eventId = eventId; }
	public String getTipoEvento() { return tipoEvento; }
	public void setTipoEvento(String tipoEvento) { this.tipoEvento = tipoEvento; }
	public Long getSolicitudId() { return solicitudId; }
	public void setSolicitudId(Long solicitudId) { this.solicitudId = solicitudId; }
	public String getDecision() { return decision; }
	public void setDecision(String decision) { this.decision = decision; }
	public String getDetalle() { return detalle; }
	public void setDetalle(String detalle) { this.detalle = detalle; }
	public Integer getPrioridadNivel() { return prioridadNivel; }
	public void setPrioridadNivel(Integer prioridadNivel) { this.prioridadNivel = prioridadNivel; }
	public String getEstadoAnterior() { return estadoAnterior; }
	public void setEstadoAnterior(String estadoAnterior) { this.estadoAnterior = estadoAnterior; }
	public String getEstadoNuevo() { return estadoNuevo; }
	public void setEstadoNuevo(String estadoNuevo) { this.estadoNuevo = estadoNuevo; }
	public String getTopico() { return topico; }
	public void setTopico(String topico) { this.topico = topico; }
	public Integer getParticion() { return particion; }
	public void setParticion(Integer particion) { this.particion = particion; }
	public Long getOffsetKafka() { return offsetKafka; }
	public void setOffsetKafka(Long offsetKafka) { this.offsetKafka = offsetKafka; }
	public String getKafkaKey() { return kafkaKey; }
	public void setKafkaKey(String kafkaKey) { this.kafkaKey = kafkaKey; }
	public String getOcurridoEn() { return ocurridoEn; }
	public void setOcurridoEn(String ocurridoEn) { this.ocurridoEn = ocurridoEn; }
	public LocalDateTime getProcesadoEn() { return procesadoEn; }
	public void setProcesadoEn(LocalDateTime procesadoEn) { this.procesadoEn = procesadoEn; }
}
