package com.barriodigital.ms_requests.messaging;

/**
 * Pedido a notify para enviar un documento PDF por correo.
 *
 * @param to            correo del vecino (el solicitante de la solicitud)
 * @param documentType  INGRESO o RESOLUCION
 * @param fileName      nombre del archivo adjunto
 * @param contentBase64 el PDF ya generado, en base64 (pesa pocos KB)
 */
public record CertificateEvent(String to, String requesterName, Long requestId, String documentType,
        String fileName, String contentBase64) { }
