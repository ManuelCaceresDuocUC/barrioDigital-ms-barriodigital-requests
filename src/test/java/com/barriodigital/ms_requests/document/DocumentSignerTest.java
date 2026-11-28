package com.barriodigital.ms_requests.document;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DocumentSignerTest {

    private final DocumentSigner signer = new DocumentSigner(new DocumentProperties("clave-de-prueba-123456"));

    @Test
    void unCodigoFirmadoSeVerificaYDevuelveTramiteYTipo() {
        String code = signer.sign(15L, DocumentType.INGRESO);

        assertThat(code).startsWith("BD1.15.I.");
        assertThat(signer.verify(code)).contains(new DocumentSigner.SignedDocument(15L, DocumentType.INGRESO));
    }

    @Test
    void elMismoTramiteTieneFirmaDistintaSegunElTipo() {
        assertThat(signer.sign(15L, DocumentType.INGRESO)).isNotEqualTo(signer.sign(15L, DocumentType.RESOLUCION));
    }

    @Test
    void cambiarElNumeroOElTipoInvalidaLaFirma() {
        String code = signer.sign(15L, DocumentType.INGRESO);

        assertThat(signer.verify(code.replace("BD1.15.", "BD1.16."))).isEmpty();
        assertThat(signer.verify(code.replace(".I.", ".R."))).isEmpty();
    }

    @Test
    void unCodigoFirmadoConOtraClaveNoSirve() {
        DocumentSigner other = new DocumentSigner(new DocumentProperties("otra-clave-distinta-9999"));

        assertThat(signer.verify(other.sign(15L, DocumentType.INGRESO))).isEmpty();
    }

    @Test
    void codigosMalFormadosSeRechazanSinFallar() {
        assertThat(signer.verify(null)).isEmpty();
        assertThat(signer.verify("  ")).isEmpty();
        assertThat(signer.verify("cualquier-cosa")).isEmpty();
        assertThat(signer.verify("BD1.abc.I.firma")).isEmpty();
        assertThat(signer.verify("BD1.15.X.firma")).isEmpty();
        assertThat(signer.verify("BD2.15.I.firma")).isEmpty();
        assertThat(signer.verify("BD1.15.I")).isEmpty();
    }

    @Test
    void elCodigoToleraEspaciosAlPegarlo() {
        String code = signer.sign(7L, DocumentType.RESOLUCION);

        assertThat(signer.verify("  " + code + " \n")).isPresent();
    }
}
