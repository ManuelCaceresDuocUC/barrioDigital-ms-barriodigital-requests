package com.barriodigital.ms_requests.document;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.Assert;

/**
 * Clave con la que se firma el código del QR de cada documento. Es obligatoria: sin ella cualquiera podría
 * fabricar códigos que parecen auténticos, así que la aplicación no arranca si falta o es demasiado corta.
 */
@ConfigurationProperties(prefix = "barriodigital.documents")
public record DocumentProperties(String signingSecret) {

    static final int MIN_SECRET_LENGTH = 16;

    public DocumentProperties {
        Assert.hasText(signingSecret,
                "barriodigital.documents.signing-secret es obligatoria (variable DOCUMENT_SIGNING_SECRET)");
        Assert.isTrue(signingSecret.length() >= MIN_SECRET_LENGTH,
                "barriodigital.documents.signing-secret debe tener al menos " + MIN_SECRET_LENGTH + " caracteres");
    }

    /** No incluye la clave, para que nunca llegue a un log. */
    @Override
    public String toString() {
        return "DocumentProperties[signingSecret=***]";
    }
}
