package com.barriodigital.ms_requests.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class DocumentPropertiesTest {

    @Test
    void aceptaUnaClaveDeAlMenosDieciseisCaracteres() {
        assertThat(new DocumentProperties("0123456789abcdef").signingSecret()).hasSize(16);
    }

    @Test
    void sinClaveLaAplicacionNoArranca() {
        assertThatThrownBy(() -> new DocumentProperties(" ")).hasMessageContaining("DOCUMENT_SIGNING_SECRET");
        assertThatThrownBy(() -> new DocumentProperties(null)).hasMessageContaining("signing-secret");
    }

    @Test
    void unaClaveCortaSeRechaza() {
        assertThatThrownBy(() -> new DocumentProperties("corta")).hasMessageContaining("al menos 16");
    }

    @Test
    void laClaveNuncaAparecePorToString() {
        assertThat(new DocumentProperties("0123456789abcdef").toString()).doesNotContain("0123456789abcdef");
    }
}
