package com.barriodigital.ms_requests.document;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

/**
 * Firma y verifica el código que lleva el QR de cada documento: {@code BD1.<N° trámite>.<I|R>.<firma>}.
 *
 * <p>La firma es un HMAC-SHA256 con la clave del servicio, así que solo este sistema puede emitir códigos
 * válidos y cualquier cambio en el número o en el tipo de documento invalida la firma.
 */
@Component
public class DocumentSigner {

    private static final String VERSION = "BD1";
    private static final String ALGORITHM = "HmacSHA256";
    /** 16 bytes de firma (22 caracteres): suficiente para no ser adivinable y corto para el QR. */
    private static final int SIGNATURE_BYTES = 16;

    private final byte[] key;

    public DocumentSigner(DocumentProperties properties) {
        this.key = properties.signingSecret().getBytes(StandardCharsets.UTF_8);
    }

    /** Documento cuyo código resultó auténtico. */
    public record SignedDocument(Long requestId, DocumentType type) {
    }

    public String sign(Long requestId, DocumentType type) {
        return VERSION + "." + requestId + "." + type.code() + "." + signature(requestId, type);
    }

    /** Devuelve el documento solo si el código está bien formado y su firma coincide. */
    public Optional<SignedDocument> verify(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String[] parts = code.trim().split("\\.", -1);
        if (parts.length != 4 || !VERSION.equals(parts[0])) {
            return Optional.empty();
        }
        Long requestId;
        try {
            requestId = Long.parseLong(parts[1]);
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
        Optional<DocumentType> type = DocumentType.fromCode(parts[2]);
        if (type.isEmpty()) {
            return Optional.empty();
        }
        byte[] expected = signature(requestId, type.get()).getBytes(StandardCharsets.UTF_8);
        byte[] received = parts[3].getBytes(StandardCharsets.UTF_8);
        // Comparación en tiempo constante: no filtra cuántos caracteres de la firma coinciden.
        if (!MessageDigest.isEqual(expected, received)) {
            return Optional.empty();
        }
        return Optional.of(new SignedDocument(requestId, type.get()));
    }

    private String signature(Long requestId, DocumentType type) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(key, ALGORITHM));
            byte[] full = mac.doFinal((VERSION + "|" + requestId + "|" + type.code()).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(Arrays.copyOf(full, SIGNATURE_BYTES));
        } catch (GeneralSecurityException ex) {
            // HmacSHA256 viene en toda JVM: si falta, el entorno está roto.
            throw new IllegalStateException("No se pudo calcular la firma del documento", ex);
        }
    }
}
