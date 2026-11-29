package com.barriodigital.ms_requests.model;

import java.util.List;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Conversión y lectura de las respuestas de un formulario. */
public final class FormAnswers {

    /** Campo del catálogo cuya respuesta es la ubicación de la visita en terreno. */
    public static final String LOCATION_KEY = "direccion";

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<List<FormAnswer>> LIST = new TypeReference<>() { };

    private FormAnswers() {
    }

    public static String toJson(List<FormAnswer> answers) {
        return JSON.writeValueAsString(answers);
    }

    /** Lee las respuestas guardadas; vacío si la solicitud no tiene formulario (solicitudes anteriores). */
    public static List<FormAnswer> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        return JSON.readValue(json, LIST);
    }

    /** Resumen de una línea («Dirección: X · Motivo: Y»), recortado a {@code max} caracteres. */
    public static String summary(List<FormAnswer> answers, int max) {
        StringBuilder sb = new StringBuilder();
        for (FormAnswer a : answers) {
            if (a.value() == null || a.value().isBlank()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(a.label()).append(": ").append(a.value());
        }
        String text = sb.toString();
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    /** Ubicación de la visita: la respuesta del campo {@link #LOCATION_KEY}, o nulo si no hay. */
    public static String location(List<FormAnswer> answers) {
        return answers.stream()
                .filter(a -> LOCATION_KEY.equals(a.key()) && a.value() != null && !a.value().isBlank())
                .map(FormAnswer::value)
                .findFirst()
                .orElse(null);
    }
}
