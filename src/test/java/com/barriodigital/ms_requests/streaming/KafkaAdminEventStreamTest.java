package com.barriodigital.ms_requests.streaming;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class KafkaAdminEventStreamTest {

    private static final String BASE = "http://kafkaadmin:8087";

    private MockRestServiceServer server;
    private KafkaAdminEventStream stream;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        stream = new KafkaAdminEventStream(builder.build());
    }

    @Test
    void enviaElEventoComoJsonAKafkaadminConLaClaveDelTramite() {
        server.expect(requestTo(BASE + "/internal/events"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.topic").value("requests.events"))
                .andExpect(jsonPath("$.key").value("7"))
                .andExpect(jsonPath("$.payload.requestId").value(7))
                .andExpect(jsonPath("$.payload.status").value("INGRESADO"))
                .andExpect(jsonPath("$.payload.eventType").value("REQUEST_CREATED"))
                .andRespond(withStatus(HttpStatus.ACCEPTED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"topic\":\"requests.events\",\"key\":\"7\",\"partition\":1,\"offset\":42}"));

        stream.publish("requests.events", "7", new RequestEventMessage("e1", RequestEventMessage.CREATED,
                "2026-11-15T00:00:00Z", 7L, "Poda", null, "INGRESADO"));

        server.verify();
    }

    @Test
    void unaRespuestaSinCuerpoTambienSeAcepta() {
        server.expect(requestTo(BASE + "/internal/events")).andRespond(withStatus(HttpStatus.ACCEPTED));

        assertThatCode(() -> stream.publish("requests.events", "7", "evento")).doesNotThrowAnyException();

        server.verify();
    }

    @Test
    void siKafkaadminRechazaElEventoSoloSeRegistra() {
        server.expect(requestTo(BASE + "/internal/events")).andRespond(withBadRequest());

        assertThatCode(() -> stream.publish("otro.topico", "7", "evento")).doesNotThrowAnyException();
    }

    @Test
    void siKafkaNoRespondeSoloSeRegistra() {
        server.expect(requestTo(BASE + "/internal/events")).andRespond(withServerError());

        assertThatCode(() -> stream.publish("requests.events", "7", "evento")).doesNotThrowAnyException();
    }

    @Test
    void conKafkaDeshabilitadoElEventoSeDescarta() {
        assertThatCode(() -> new NoOpEventStream().publish("t", "k", "x")).doesNotThrowAnyException();
    }
}
