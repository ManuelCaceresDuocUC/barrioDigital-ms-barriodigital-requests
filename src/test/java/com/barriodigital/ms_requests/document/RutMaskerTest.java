package com.barriodigital.ms_requests.document;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RutMaskerTest {

    @Test
    void ocultaLosUltimosTresDigitosDelCuerpo() {
        assertThat(RutMasker.mask("12.345.678-9")).isEqualTo("12.345.***-9");
        assertThat(RutMasker.mask("12345678-9")).isEqualTo("12.345.***-9");
    }

    @Test
    void funcionaConRutDeSieteDigitosYDigitoK() {
        assertThat(RutMasker.mask("1.234.567-k")).isEqualTo("1.234.***-K");
    }

    @Test
    void unRutNuloVacioOMalFormadoNoSeMuestra() {
        assertThat(RutMasker.mask(null)).isEqualTo("***");
        assertThat(RutMasker.mask(" ")).isEqualTo("***");
        assertThat(RutMasker.mask("sin-formato")).isEqualTo("***");
        assertThat(RutMasker.mask("12345678")).isEqualTo("***");
    }
}
