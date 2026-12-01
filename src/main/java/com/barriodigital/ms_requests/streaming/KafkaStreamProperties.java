package com.barriodigital.ms_requests.streaming;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.Assert;

/**
 * Cliente hacia ms-barriodigital-kafkaadmin, el único que habla con Kafka, y nombres de los tópicos donde se
 * publican los eventos del trámite. En Docker la URL llega por la variable {@code KAFKAADMIN_SERVICE_URL}.
 */
@ConfigurationProperties(prefix = "barriodigital.kafka")
public record KafkaStreamProperties(
        @DefaultValue("true") boolean enabled,
        String url,
        @DefaultValue("2s") Duration connectTimeout,
        @DefaultValue("7s") Duration readTimeout,
        Topics topics) {

    public KafkaStreamProperties {
        Assert.notNull(topics, "barriodigital.kafka.topics es obligatorio");
        connectTimeout = connectTimeout == null ? Duration.ofSeconds(2) : connectTimeout;
        readTimeout = readTimeout == null ? Duration.ofSeconds(7) : readTimeout;
        if (enabled) {
            Assert.hasText(url, "barriodigital.kafka.url es obligatorio (KAFKAADMIN_SERVICE_URL)");
        }
    }

    public record Topics(String requestEvents, String auditTimeline) {

        public Topics {
            Assert.hasText(requestEvents, "topics.request-events es obligatorio");
            Assert.hasText(auditTimeline, "topics.audit-timeline es obligatorio");
        }
    }
}
