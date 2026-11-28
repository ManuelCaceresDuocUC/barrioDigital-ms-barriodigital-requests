package com.barriodigital.ms_requests.document;

/** No se pudo construir el PDF de una solicitud. */
public class DocumentGenerationException extends RuntimeException {

    public DocumentGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
