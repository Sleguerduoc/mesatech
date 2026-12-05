package cl.duoc.mesatech.catalogo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Resultado de la regla aplicada a un cambio de nombre de prioridad (tabla revisiones_prioridad, RDS Catálogo).
 * La clave es el eventId: un evento repetido no genera una segunda fila.
 */
@Entity
@Table(name = "revisiones_prioridad")
public class RevisionPrioridad {

	@Id
	@Column(name = "event_id", length = 36)
	private String eventId;

	@Column(name = "prioridad_id", nullable = false)
	private Long prioridadId;

	@Column(name = "nombre_anterior", nullable = false, length = 50)
	private String nombreAnterior;

	@Column(name = "nombre_nuevo", nullable = false, length = 50)
	private String nombreNuevo;

	@Column(name = "decision", nullable = false, length = 40)
	private String decision;

	@Column(name = "detalle", nullable = false, length = 300)
	private String detalle;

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
	public Long getPrioridadId() { return prioridadId; }
	public void setPrioridadId(Long prioridadId) { this.prioridadId = prioridadId; }
	public String getNombreAnterior() { return nombreAnterior; }
	public void setNombreAnterior(String nombreAnterior) { this.nombreAnterior = nombreAnterior; }
	public String getNombreNuevo() { return nombreNuevo; }
	public void setNombreNuevo(String nombreNuevo) { this.nombreNuevo = nombreNuevo; }
	public String getDecision() { return decision; }
	public void setDecision(String decision) { this.decision = decision; }
	public String getDetalle() { return detalle; }
	public void setDetalle(String detalle) { this.detalle = detalle; }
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
