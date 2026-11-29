package com.barriodigital.ms_requests.document;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.barriodigital.ms_requests.model.RequestStatus;

import tools.jackson.databind.json.JsonMapper;

class DocumentVerificationJsonTest {

    @Test
    void laFechaDeIngresoSeEntregaMarcadaComoUtc() {
        DocumentVerification verification = new DocumentVerification(true, 7L, "Certificado", "Poda",
                RequestStatus.INGRESADO, "Ana", LocalDateTime.of(2026, 11, 29, 3, 15, 42));

        String json = JsonMapper.builder().build().writeValueAsString(verification);

        assertThat(json).contains("\"createdAt\":\"2026-11-29T03:15:42Z\"");
    }
}
