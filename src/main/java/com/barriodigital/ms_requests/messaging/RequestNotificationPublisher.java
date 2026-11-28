package com.barriodigital.ms_requests.messaging;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.barriodigital.ms_requests.document.DocumentData;
import com.barriodigital.ms_requests.document.DocumentGenerationException;
import com.barriodigital.ms_requests.document.DocumentType;
import com.barriodigital.ms_requests.document.PdfDocumentGenerator;
import com.barriodigital.ms_requests.model.RequestStatus;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class RequestNotificationPublisher {

    private final MessageGateway gateway;
    private final MessagingProperties messaging;
    private final PdfDocumentGenerator documents;

    // AFTER_COMMIT evita avisar de cambios que luego se revierten; fallbackExecution cubre
    // el alta de trámites, que no corre dentro de una transacción propia.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onStatusChanged(RequestStatusChangedEvent event) {
        if (event.isInternalOnly()) {
            log.info("Trámite {} vuelve a gestión desde terreno: sin correo al solicitante ni ticket",
                    event.requestId());
            return;
        }

        String traceId = UUID.randomUUID().toString();

        if (hasText(event.requesterEmail())) {
            send(messaging.routingKeys().email(), EventTypes.EMAIL_NOTIFICATION, event, traceId,
                    RequestMessages.email(event));
        } else {
            log.warn("Trámite {} sin correo del solicitante: no se envía el email", event.requestId());
        }

        if (event.status() == RequestStatus.EN_TERRENO) {
            send(messaging.routingKeys().crew(), EventTypes.CREW_TICKET, event, traceId,
                    RequestMessages.crewTicket(event));
        }

        // Comprobante al ingresar y certificado al resolver: el PDF se genera aquí (único generador) y viaja
        // por la cola de certificados hasta notify, que lo envía como adjunto al correo del vecino.
        if (event.status() == RequestStatus.INGRESADO) {
            sendDocument(event, DocumentType.INGRESO, traceId);
        } else if (event.status() == RequestStatus.RESUELTO) {
            sendDocument(event, DocumentType.RESOLUCION, traceId);
        }
    }

    private void sendDocument(RequestStatusChangedEvent event, DocumentType type, String traceId) {
        if (!hasText(event.requesterEmail())) {
            log.warn("Trámite {} sin correo del solicitante: no se envía el documento {}", event.requestId(), type);
            return;
        }
        byte[] pdf;
        try {
            pdf = documents.generate(new DocumentData(event.requestId(), event.type(), event.description(),
                    event.status(), event.requesterName(), event.citizenRut(), event.createdAt()), type);
        } catch (DocumentGenerationException ex) {
            // Un PDF que no se pudo armar no debe afectar el trámite ya confirmado.
            log.error("No se pudo generar el documento {} del trámite {}", type, event.requestId(), ex);
            return;
        }
        send(messaging.routingKeys().certificate(), EventTypes.CERTIFICATE_REQUEST, event, traceId,
                RequestMessages.certificate(event, type, pdf));
    }

    private void send(String routingKey, String type, RequestStatusChangedEvent event, String traceId,
                      Object payload) {
        try {
            gateway.publish(routingKey, type, String.valueOf(event.requestId()), traceId, payload);
            log.info("Evento publicado: trámite={}, estado={}, tipo={}, routingKey={}",
                    event.requestId(), event.status(), type, routingKey);
        } catch (MessagePublishException ex) {
            log.error("No se pudo publicar el evento del trámite {} (tipo={}, routingKey={})",
                    event.requestId(), type, routingKey, ex);
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
