package com.barriodigital.ms_requests.dto;

/**
 * Formato con el que la API entrega las fechas. La base guarda {@code LocalDateTime} en UTC (los
 * contenedores corren en UTC), así que se marcan con la «Z» para que el navegador las convierta a su hora.
 */
public final class UtcTime {

    public static final String PATTERN = "yyyy-MM-dd'T'HH:mm:ss'Z'";

    private UtcTime() {
    }
}
