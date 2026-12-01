package com.barriodigital.ms_requests.streaming;

import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import lombok.extern.slf4j.Slf4j;

/**
 * Publica pidiéndoselo a ms-barriodigital-kafkaadmin ({@code POST /internal/events}): este servicio no se
 * conecta a Kafka, así que no repite su configuración, su formato JSON ni sus nombres de tópico permitidos.
 * La publicación nunca lanza excepciones: un fallo solo se registra.
 */
@Slf4j
public class KafkaAdminEventStream implements EventStream {

    private static final String PUBLISH_PATH = "/internal/events";

    private final RestClient restClient;

    public KafkaAdminEventStream(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public void publish(String topic, String key, Object payload) {
        try {
            Published published = restClient.post()
                    .uri(PUBLISH_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new PublishRequest(topic, key, payload))
                    .retrieve()
                    .body(Published.class);
            if (published == null) {
                log.info("Evento en Kafka: tópico={}, clave={}", topic, key);
            } else {
                log.info("Evento en Kafka: tópico={}, clave={}, partición={}, offset={}",
                        topic, key, published.partition(), published.offset());
            }
        } catch (RuntimeException ex) {
            // Falla de red, 400 (tópico no permitido) o 502 (Kafka no respondió): el trámite ya está confirmado.
            log.error("No se pudo publicar el evento en Kafka (tópico={}, clave={})", topic, key, ex);
        }
    }

    /** Cuerpo que espera kafkaadmin; el contenido se publica tal cual. */
    record PublishRequest(String topic, String key, Object payload) {
    }

    /** Dónde quedó el evento, según la confirmación de Kafka. */
    record Published(String topic, String key, int partition, long offset) {
    }
}
