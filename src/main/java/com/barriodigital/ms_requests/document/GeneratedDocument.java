package com.barriodigital.ms_requests.document;

/** PDF listo para entregar: el nombre sugerido del archivo y su contenido. */
public record GeneratedDocument(String fileName, byte[] content) {
}
