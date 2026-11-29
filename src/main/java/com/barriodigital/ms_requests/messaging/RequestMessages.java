package com.barriodigital.ms_requests.messaging;

import java.util.Base64;
import java.util.List;

import com.barriodigital.ms_requests.document.DocumentType;
import com.barriodigital.ms_requests.dto.CrewAssignmentDto;
import com.barriodigital.ms_requests.model.RequestStatus;

/** Construye el contenido de los mensajes a partir de un cambio de estado. */
final class RequestMessages {

    private RequestMessages() {
    }

    static EmailNotificationEvent email(RequestStatusChangedEvent event) {
        String greeting = (event.requesterName() == null || event.requesterName().isBlank())
                ? "Hola" : "Hola " + event.requesterName();
        String body = "%s, tu trámite N° %d (%s) cambió al estado %s."
                .formatted(greeting, event.requestId(), event.type(), event.status().name().replace('_', ' '));
        if (event.reason() != null && !event.reason().isBlank()) {
            body += " Motivo: " + event.reason().trim();
        }
        return new EmailNotificationEvent(
                event.requesterEmail(), subject(event.status()), body, String.valueOf(event.requestId()));
    }

    static CrewTicketEvent crewTicket(RequestStatusChangedEvent event) {
        CrewAssignmentDto crew = event.staffAction() == null ? null : event.staffAction().crew();
        // Sin ubicación en el formulario (trámites sin campo «direccion») se usa el resumen de la solicitud.
        String location = event.location() != null ? event.location() : event.description();
        List<CrewTicketEvent.Detail> details = event.details().stream()
                .map(a -> new CrewTicketEvent.Detail(a.label(), a.value()))
                .toList();
        return new CrewTicketEvent(String.valueOf(event.requestId()), event.type(), location, "NORMAL",
                crew == null ? null : crew.name(), crew == null ? null : crew.members(),
                crew == null ? null : crew.email(), crew == null ? null : crew.vehiclePlate(),
                crew == null ? null : crew.vehicleType(), crew == null ? null : crew.contactPhone(), details);
    }

    static CertificateEvent certificate(RequestStatusChangedEvent event, DocumentType type, byte[] pdf) {
        return new CertificateEvent(event.requesterEmail(), event.requesterName(), event.requestId(), type.name(),
                type.fileName(event.requestId()), Base64.getEncoder().encodeToString(pdf));
    }

    private static String subject(RequestStatus status) {
        return switch (status) {
            case INGRESADO -> "Tu trámite fue ingresado";
            case ADMITIDO -> "Tu trámite fue admitido";
            case EN_GESTION -> "Tu trámite está en gestión";
            case EN_TERRENO -> "Tu trámite está en terreno";
            case RESUELTO -> "Tu trámite fue resuelto";
            case RECHAZADO -> "Tu trámite fue rechazado";
        };
    }
}