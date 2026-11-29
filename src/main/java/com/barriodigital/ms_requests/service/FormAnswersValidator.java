package com.barriodigital.ms_requests.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.barriodigital.ms_requests.client.CatalogField;
import com.barriodigital.ms_requests.model.FormAnswer;

/**
 * Valida las respuestas contra los campos que el catálogo define para el trámite. Las respuestas a campos
 * que el trámite no tiene se descartan; los errores se juntan para avisar todos a la vez.
 */
public class FormAnswersValidator {

    static final int TEXT_MAX = 200;
    static final int TEXTAREA_MAX = 1000;
    private static final BigDecimal NUMBER_MAX = new BigDecimal("1000000000");

    public List<FormAnswer> validate(List<CatalogField> fields, Map<String, Object> answers) {
        Map<String, Object> given = answers == null ? Map.of() : answers;
        List<FormAnswer> result = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        for (CatalogField field : fields) {
            String value = normalize(field, given.get(field.key()), errors);
            if (value != null) {
                result.add(new FormAnswer(field.key(), field.label(), value));
            }
        }
        if (!errors.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, String.join("; ", errors));
        }
        return result;
    }

    /** @return el valor normalizado, o nulo si el campo quedó vacío (y no era obligatorio) o tiene error */
    private String normalize(CatalogField field, Object raw, List<String> errors) {
        String label = field.label();
        String type = field.type() == null ? "TEXT" : field.type();

        if ("CHECKBOX".equals(type)) {
            boolean checked = raw instanceof Boolean b ? b : "true".equalsIgnoreCase(String.valueOf(raw));
            if (field.required() && !checked) {
                errors.add("Debes marcar «" + label + "»");
                return null;
            }
            return checked ? "Sí" : "No";
        }

        String text = raw == null ? "" : String.valueOf(raw).trim();
        if (text.isEmpty()) {
            if (field.required()) {
                errors.add("«" + label + "» es obligatorio");
            }
            return null;
        }

        switch (type) {
            case "NUMBER" -> {
                try {
                    BigDecimal number = new BigDecimal(text.replace(',', '.'));
                    if (number.signum() < 0 || number.compareTo(NUMBER_MAX) > 0) {
                        errors.add("«" + label + "» debe ser un número entre 0 y 1.000.000.000");
                        return null;
                    }
                    return number.stripTrailingZeros().toPlainString();
                } catch (NumberFormatException ex) {
                    errors.add("«" + label + "» debe ser un número");
                    return null;
                }
            }
            case "DATE" -> {
                try {
                    return LocalDate.parse(text).toString();
                } catch (DateTimeParseException ex) {
                    errors.add("«" + label + "» debe ser una fecha válida");
                    return null;
                }
            }
            case "SELECT" -> {
                if (!field.optionsOrEmpty().contains(text)) {
                    errors.add("«" + label + "» tiene una opción que no existe");
                    return null;
                }
                return text;
            }
            case "TEXTAREA" -> {
                return limit(label, text, TEXTAREA_MAX, errors);
            }
            default -> {
                return limit(label, text, TEXT_MAX, errors);
            }
        }
    }

    private static String limit(String label, String text, int max, List<String> errors) {
        if (text.length() > max) {
            errors.add("«" + label + "» admite hasta " + max + " caracteres");
            return null;
        }
        return text;
    }
}
