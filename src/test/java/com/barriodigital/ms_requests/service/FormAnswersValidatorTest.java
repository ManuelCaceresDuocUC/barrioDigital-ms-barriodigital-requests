package com.barriodigital.ms_requests.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.barriodigital.ms_requests.client.CatalogField;
import com.barriodigital.ms_requests.model.FormAnswer;

class FormAnswersValidatorTest {

    private final FormAnswersValidator validator = new FormAnswersValidator();

    private static final CatalogField DIRECCION = new CatalogField("direccion", "Dirección", "TEXT", true, List.of());
    private static final CatalogField MOTIVO =
            new CatalogField("motivo", "Motivo", "SELECT", true, List.of("Uno", "Dos"));
    private static final CatalogField DIAS = new CatalogField("dias", "Días", "NUMBER", false, List.of());
    private static final CatalogField DESDE = new CatalogField("desde", "Desde", "DATE", false, List.of());
    private static final CatalogField ACCESO = new CatalogField("acceso", "Acceso", "CHECKBOX", false, List.of());

    @Test
    void normalizaYConservaElOrdenDelFormulario() {
        List<FormAnswer> result = validator.validate(List.of(DIRECCION, MOTIVO, DIAS, DESDE, ACCESO), Map.of(
                "direccion", "  Calle Larga 123 ", "motivo", "Dos", "dias", "3,50", "desde", "2026-12-01",
                "acceso", true, "otroCampo", "se descarta"));

        assertThat(result).extracting(FormAnswer::key).containsExactly("direccion", "motivo", "dias", "desde", "acceso");
        assertThat(result).extracting(FormAnswer::value)
                .containsExactly("Calle Larga 123", "Dos", "3.5", "2026-12-01", "Sí");
    }

    @Test
    void losCamposOpcionalesVaciosNoSeGuardan() {
        List<FormAnswer> result = validator.validate(List.of(DIRECCION, DIAS), Map.of("direccion", "Calle 1"));

        assertThat(result).extracting(FormAnswer::key).containsExactly("direccion");
    }

    @Test
    void juntaTodosLosErroresEnUnSoloMensaje() {
        assertThatThrownBy(() -> validator.validate(List.of(DIRECCION, MOTIVO, DIAS, DESDE),
                Map.of("motivo", "Tres", "dias", "abc", "desde", "01/12/2026")))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(ex.getReason()).contains("«Dirección» es obligatorio")
                            .contains("«Motivo» tiene una opción que no existe")
                            .contains("«Días» debe ser un número")
                            .contains("«Desde» debe ser una fecha válida");
                });
    }

    @Test
    void unaCasillaObligatoriaDebeEstarMarcada() {
        CatalogField acepta = new CatalogField("acepta", "Acepto las condiciones", "CHECKBOX", true, List.of());

        assertThatThrownBy(() -> validator.validate(List.of(acepta), Map.of("acepta", false)))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(validator.validate(List.of(acepta), Map.of("acepta", true))).hasSize(1);
    }

    @Test
    void rechazaTextosMasLargosQueElLimite() {
        String largo = "x".repeat(FormAnswersValidator.TEXT_MAX + 1);

        assertThatThrownBy(() -> validator.validate(List.of(DIRECCION), Map.of("direccion", largo)))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void sinRespuestasLosCamposObligatoriosFallan() {
        assertThatThrownBy(() -> validator.validate(List.of(DIRECCION), null))
                .isInstanceOf(ResponseStatusException.class);
    }
}
