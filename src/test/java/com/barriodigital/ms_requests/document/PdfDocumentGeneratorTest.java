package com.barriodigital.ms_requests.document;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import com.barriodigital.ms_requests.model.RequestStatus;

class PdfDocumentGeneratorTest {

    private final DocumentSigner signer = new DocumentSigner(new DocumentProperties("clave-de-prueba-123456"));
    private final PdfDocumentGenerator generator = new PdfDocumentGenerator(signer);

    private static DocumentData data(String rut) {
        return new DocumentData(15L, "Certificado de residencia", "Calle Larga 123, Ñuñoa", RequestStatus.INGRESADO,
                "Ana Pérez", rut, LocalDateTime.of(2026, 11, 20, 10, 30));
    }

    private static String textOf(byte[] pdf) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertThat(document.getNumberOfPages()).isEqualTo(1);
            return new PDFTextStripper().getText(document);
        }
    }

    @Test
    void generaUnPdfValido() {
        byte[] pdf = generator.generate(data("12.345.678-9"), DocumentType.INGRESO);

        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    @Test
    void elComprobanteDeIngresoLlevaLosDatosYElCodigoDeVerificacion() throws Exception {
        String text = textOf(generator.generate(data("12.345.678-9"), DocumentType.INGRESO));

        assertThat(text).contains("Comprobante de ingreso", "Folio N° 15", "Certificado de residencia",
                "Calle Larga 123, Ñuñoa", "Ana Pérez", "INGRESADO")
                .contains(signer.sign(15L, DocumentType.INGRESO));
    }

    @Test
    void elRutSeImprimeEnmascaradoYNuncaCompleto() throws Exception {
        String text = textOf(generator.generate(data("12.345.678-9"), DocumentType.INGRESO));

        assertThat(text).contains("12.345.***-9").doesNotContain("678-9");
    }

    @Test
    void elCertificadoDeResolucionTieneSuPropioTituloYFirma() throws Exception {
        String text = textOf(generator.generate(data(null), DocumentType.RESOLUCION));

        assertThat(text).contains("Certificado de resolución", "Fecha de emisión")
                .contains(signer.sign(15L, DocumentType.RESOLUCION))
                .doesNotContain(signer.sign(15L, DocumentType.INGRESO));
    }

    @Test
    void unaDescripcionLargaYConCaracteresRarosNoHaceFallarLaGeneracion() throws Exception {
        DocumentData weird = new DocumentData(16L, "Trámite", ("palabra ".repeat(120)) + "\n€ 😀 日本",
                RequestStatus.INGRESADO, null, null, null);

        byte[] pdf = generator.generate(weird, DocumentType.INGRESO);

        assertThat(textOf(pdf)).contains("Folio N° 16");
    }

    @Test
    void soloLosCaracteresLatin1SePasanTalCual() {
        assertThat(PdfDocumentGenerator.printable("áéíóú ñ ¿?")).isEqualTo("áéíóú ñ ¿?");
        assertThat(PdfDocumentGenerator.printable("a\nb€c")).isEqualTo("a b?c");
        assertThat(PdfDocumentGenerator.printable(null)).isEmpty();
    }
}
