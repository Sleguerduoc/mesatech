package cl.duoc.mesatech.catalogo.kafka;

import cl.duoc.mesatech.catalogo.kafka.eventos.PrioridadNombreEvento;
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
 * Tópico de prioridades (3 particiones), fábrica del listener con el DTO tipado y manejo de errores.
 * Reintento acotado: 3 reintentos cada 2 s ante fallos transitorios; luego el registro va a
 * mesatech.eventos.rechazados con el motivo y se sigue con el siguiente offset.
 */
@Configuration
public class KafkaConfig {

	@Value("${spring.kafka.bootstrap-servers}")
	private String bootstrapServers;

	@Value("${app.kafka.topicos.prioridad-nombre}")
	private String topicoPrioridad;

	@Value("${app.kafka.topicos.rechazados}")
	private String topicoRechazados;

	@Bean
	public NewTopic topicoPrioridadNombre() {
		return TopicBuilder.name(topicoPrioridad).partitions(3).replicas(1).build();
	}

	@Bean
	public NewTopic topicoRechazados() {
		return TopicBuilder.name(topicoRechazados).partitions(3).replicas(1).build();
	}

	@Bean
	public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate, OperacionLog opLog,
			@Value("${spring.application.name}") String servicio) {
		return new DefaultErrorHandler((ConsumerRecord<?, ?> registro, Exception ex) -> {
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
	}

	@Bean
	public ConcurrentKafkaListenerContainerFactory<String, PrioridadNombreEvento> prioridadNombreFactory(
			DefaultErrorHandler kafkaErrorHandler,
			@Value("${app.kafka.concurrencia.prioridad-nombre}") int concurrencia) {
		Map<String, Object> props = new HashMap<>();
		props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
		props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
		props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
		props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 20);
		DefaultKafkaConsumerFactory<String, PrioridadNombreEvento> consumerFactory = new DefaultKafkaConsumerFactory<>(
				props, new StringDeserializer(),
				new ErrorHandlingDeserializer<>(new JsonDtoDeserializer<>(PrioridadNombreEvento.class)));

		ConcurrentKafkaListenerContainerFactory<String, PrioridadNombreEvento> factory =
				new ConcurrentKafkaListenerContainerFactory<>();
		factory.setConsumerFactory(consumerFactory);
		factory.setConcurrency(concurrencia);
		factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
		factory.setCommonErrorHandler(kafkaErrorHandler);
		return factory;
	}
}
