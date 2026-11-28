package com.barriodigital.ms_requests.document;

import java.time.LocalDateTime;

import com.barriodigital.ms_requests.model.RequestEntity;
import com.barriodigital.ms_requests.model.RequestStatus;

/**
 * Datos de la solicitud que se imprimen en el PDF. El RUT llega completo y el generador lo enmascara.
 */
public record DocumentData(
        Long requestId,
        String procedureType,
        String description,
        RequestStatus status,
        String requesterName,
        String citizenRut,
        LocalDateTime createdAt) {

    public static DocumentData from(RequestEntity request) {
        return new DocumentData(request.getId(), request.getType(), request.getDescription(), request.getStatus(),
                request.getRequesterName(), request.getCitizenRut(), request.getCreatedAt());
    }
}
