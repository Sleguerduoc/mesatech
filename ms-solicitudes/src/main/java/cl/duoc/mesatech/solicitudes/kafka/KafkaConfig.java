package cl.duoc.mesatech.solicitudes.kafka;

import cl.duoc.mesatech.solicitudes.kafka.eventos.SolicitudCreadaEvento;
import cl.duoc.mesatech.solicitudes.kafka.eventos.SolicitudEstadoEvento;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tópicos (3 particiones cada uno), fábricas de listeners con el DTO tipado por tópico y manejo de errores.
 *
 * Reintento acotado: ante un fallo transitorio (por ejemplo RDS no disponible) el mismo registro se reintenta
 * 3 veces cada 2 s. Si sigue fallando, o si el JSON no se puede leer, el registro se envía al tópico
 * mesatech.eventos.rechazados con el motivo y se continúa con el siguiente offset (no bloquea la partición).
 */
@Configuration
public class KafkaConfig {

	@Value("${spring.kafka.bootstrap-servers}")
	private String bootstrapServers;

	@Value("${app.kafka.topicos.solicitud-creada}")
	private String topicoCreada;

	@Value("${app.kafka.topicos.solicitud-estado}")
	private String topicoEstado;

	@Value("${app.kafka.topicos.rechazados}")
	private String topicoRechazados;

	// ---------- Tópicos: 3 particiones; replicas 1 porque hay un solo broker ----------

	@Bean
	public NewTopic topicoSolicitudCreada() {
		return TopicBuilder.name(topicoCreada).partitions(3).replicas(1).build();
	}

	@Bean
	public NewTopic topicoSolicitudEstado() {
		return TopicBuilder.name(topicoEstado).partitions(3).replicas(1).build();
	}

	@Bean
	public NewTopic topicoRechazados() {
		return TopicBuilder.name(topicoRechazados).partitions(3).replicas(1).build();
	}

	// ---------- Manejo de errores del consumidor ----------

	@Bean
	public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate, OperacionLog opLog,
			@Value("${spring.application.name}") String servicio) {
		DefaultErrorHandler handler = new DefaultErrorHandler((ConsumerRecord<?, ?> registro, Exception ex) -> {
			Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
			String motivo = causa.getClass().getSimpleName() + ": " + causa.getMessage();
			opLog.registro("ERROR", "CONSUMO").con("topico", registro.topic()).con("particion", registro.partition())
					.con("offset", registro.offset()).con("key", registro.key())
					.con("resultado", "RECHAZADO_ERROR").con("campo", "payload").con("motivo", motivo)
					.con("destino", topicoRechazados).escribir();
			Map<String, Object> rechazo = new LinkedHashMap<>();
			rechazo.put("servicio", servicio);
			rechazo.put("topicoOrigen", registro.topic());
			rechazo.put("particion", registro.partition());
			rechazo.put("offset", registro.offset());
			rechazo.put("campo", "payload");
			rechazo.put("motivo", motivo);
			kafkaTemplate.send(topicoRechazados, registro.key() == null ? null : registro.key().toString(),
					Json.MAPPER.writeValueAsString(rechazo));
		}, new FixedBackOff(2000L, 3L));
		return handler;
	}

	// ---------- Fábricas de listeners (una por DTO) ----------

	@Bean
	public ConcurrentKafkaListenerContainerFactory<String, SolicitudCreadaEvento> solicitudCreadaFactory(
			DefaultErrorHandler kafkaErrorHandler,
			@Value("${app.kafka.concurrencia.solicitud-creada}") int concurrencia) {
		return fabrica(SolicitudCreadaEvento.class, concurrencia, kafkaErrorHandler);
	}

	@Bean
	public ConcurrentKafkaListenerContainerFactory<String, SolicitudEstadoEvento> solicitudEstadoFactory(
			DefaultErrorHandler kafkaErrorHandler,
			@Value("${app.kafka.concurrencia.solicitud-estado}") int concurrencia) {
		return fabrica(SolicitudEstadoEvento.class, concurrencia, kafkaErrorHandler);
	}

	private <T> ConcurrentKafkaListenerContainerFactory<String, T> fabrica(Class<T> tipo, int concurrencia,
			DefaultErrorHandler errorHandler) {
		Map<String, Object> props = new HashMap<>();
		props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
		props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
		props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
		props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 20);
		DefaultKafkaConsumerFactory<String, T> consumerFactory = new DefaultKafkaConsumerFactory<>(props,
				new StringDeserializer(), new ErrorHandlingDeserializer<>(new JsonDtoDeserializer<>(tipo)));

		ConcurrentKafkaListenerContainerFactory<String, T> factory = new ConcurrentKafkaListenerContainerFactory<>();
		factory.setConsumerFactory(consumerFactory);
		// Un hilo consumidor por partición como máximo: con 3 particiones, concurrencia 3 = paralelismo completo
		factory.setConcurrency(concurrencia);
		// El offset se confirma registro a registro, después de que el listener retorna (ya guardó en RDS)
		factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
		factory.setCommonErrorHandler(errorHandler);
		return factory;
	}
}
