package com.barriodigital.ms_requests.client;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Vista de un tipo de trámite del catálogo: nombre, estado y campos de su formulario. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CatalogProcedure(Long id, String name, boolean active, List<CatalogField> fields) {

    public CatalogProcedure(Long id, String name, boolean active) {
        this(id, name, active, List.of());
    }

    public List<CatalogField> fieldsOrEmpty() {
        return fields == null ? List.of() : fields;
    }
}
