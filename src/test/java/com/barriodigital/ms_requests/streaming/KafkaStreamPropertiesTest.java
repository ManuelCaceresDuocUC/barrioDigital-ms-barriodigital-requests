package com.barriodigital.ms_requests.streaming;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class KafkaStreamPropertiesTest {

    private static final KafkaStreamProperties.Topics TOPICS =
            new KafkaStreamProperties.Topics("requests.events", "audit.timeline");

    @Test
    void habilitadoExigeLaUrlDeKafkaadmin() {
        assertThatThrownBy(() -> new KafkaStreamProperties(true, " ", null, null, TOPICS))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("KAFKAADMIN_SERVICE_URL");
    }

    @Test
    void deshabilitadoNoNecesitaLaUrl() {
        KafkaStreamProperties properties = new KafkaStreamProperties(false, null, null, null, TOPICS);

        assertThat(properties.connectTimeout()).isEqualTo(Duration.ofSeconds(2));
        assertThat(properties.readTimeout()).isEqualTo(Duration.ofSeconds(7));
    }

    @Test
    void losTopicosSonObligatorios() {
        assertThatThrownBy(() -> new KafkaStreamProperties.Topics("requests.events", ""))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
