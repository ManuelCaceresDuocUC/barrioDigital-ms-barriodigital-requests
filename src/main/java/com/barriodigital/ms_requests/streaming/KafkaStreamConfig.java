package com.barriodigital.ms_requests.streaming;

import java.net.http.HttpClient;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** requests no se conecta a Kafka: pide la publicación a kafkaadmin, igual que con RabbitMQ y rabbitadmin. */
@Configuration
@EnableConfigurationProperties(KafkaStreamProperties.class)
public class KafkaStreamConfig {

    @Bean
    EventStream eventStream(KafkaStreamProperties properties) {
        if (!properties.enabled()) {
            return new NoOpEventStream();
        }
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        RestClient client = RestClient.builder()
                .baseUrl(properties.url())
                .requestFactory(requestFactory)
                .build();
        return new KafkaAdminEventStream(client);
    }
}
