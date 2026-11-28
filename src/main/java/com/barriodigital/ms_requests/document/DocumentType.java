package com.barriodigital.ms_requests.document;

import java.util.Arrays;
import java.util.Optional;

/**
 * Documentos PDF que emite el sistema para una solicitud.
 *
 * <p>{@code INGRESO}: comprobante que se entrega al crear la solicitud. {@code RESOLUCION}: certificado que
 * se entrega cuando la solicitud queda RESUELTA. El {@code code} es una letra corta que viaja dentro del
 * código firmado del QR.
 */
public enum DocumentType {

    INGRESO("I", "Comprobante de ingreso", "comprobante-ingreso"),
    RESOLUCION("R", "Certificado de resolución", "certificado-resolucion");

    private final String code;
    private final String title;
    private final String filePrefix;

    DocumentType(String code, String title, String filePrefix) {
        this.code = code;
        this.title = title;
        this.filePrefix = filePrefix;
    }

    public String code() {
        return code;
    }

    public String title() {
        return title;
    }

    /** Nombre del archivo que se descarga o se adjunta, por ejemplo {@code comprobante-ingreso-15.pdf}. */
    public String fileName(Long requestId) {
        return filePrefix + "-" + requestId + ".pdf";
    }

    public static Optional<DocumentType> fromCode(String code) {
        return Arrays.stream(values()).filter(type -> type.code.equals(code)).findFirst();
    }
}
