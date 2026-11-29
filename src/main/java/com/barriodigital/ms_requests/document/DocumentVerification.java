package com.barriodigital.ms_requests.document;

import java.time.LocalDateTime;

import com.barriodigital.ms_requests.model.RequestStatus;
import com.barriodigital.ms_requests.dto.UtcTime;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Resultado de verificar el código de un documento. Si no es auténtico solo se informa {@code valid=false};
 * si lo es, se devuelven los datos mínimos para compararlos con el papel (sin correo ni RUT).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DocumentVerification(
        boolean valid,
        Long requestId,
        String documentType,
        String procedureType,
        RequestStatus currentStatus,
        String requesterName,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = UtcTime.PATTERN) LocalDateTime createdAt) {

    public static DocumentVerification invalid() {
        return new DocumentVerification(false, null, null, null, null, null, null);
    }
}
