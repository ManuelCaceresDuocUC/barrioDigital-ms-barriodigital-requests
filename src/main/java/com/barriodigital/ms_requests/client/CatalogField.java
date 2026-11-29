package com.barriodigital.ms_requests.client;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Campo del formulario de un trámite, tal como lo define el catálogo. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CatalogField(String key, String label, String type, boolean required, List<String> options) {

    public List<String> optionsOrEmpty() {
        return options == null ? List.of() : options;
    }
}
