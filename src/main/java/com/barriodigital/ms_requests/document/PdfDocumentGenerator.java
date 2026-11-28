package com.barriodigital.ms_requests.document;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Component;

import com.google.zxing.WriterException;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.google.zxing.qrcode.encoder.ByteMatrix;
import com.google.zxing.qrcode.encoder.Encoder;

import lombok.RequiredArgsConstructor;

/**
 * Construye el PDF del comprobante de ingreso y del certificado de resolución.
 *
 * <p>Usa solo las fuentes estándar de PDF (no depende de fuentes del sistema) y dibuja el QR como figuras
 * vectoriales, así que funciona igual en un contenedor mínimo. El RUT se imprime enmascarado.
 */
@Component
@RequiredArgsConstructor
public class PdfDocumentGenerator {

    private static final ZoneId DISPLAY_ZONE = ZoneId.of("America/Santiago");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private static final float MARGIN = 56f;
    private static final float LINE_HEIGHT = 14f;
    private static final float QR_SIZE = 120f;
    private static final int QR_QUIET_MODULES = 2;

    private final DocumentSigner signer;

    public byte[] generate(DocumentData data, DocumentType type) {
        String code = signer.sign(data.requestId(), type);
        try (PDDocument pdf = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            pdf.addPage(page);
            PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDFont regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            try (PDPageContentStream out = new PDPageContentStream(pdf, page)) {
                float width = page.getMediaBox().getWidth();
                float height = page.getMediaBox().getHeight();
                drawHeader(out, bold, regular, width, height);
                float y = height - 130f;
                y = drawTitle(out, bold, regular, type, data, y);
                y = drawIntro(out, regular, type, data, width, y);
                drawDetails(out, bold, regular, type, data, width, y);
                drawVerification(out, bold, regular, code, width);
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            pdf.save(bytes);
            return bytes.toByteArray();
        } catch (IOException | WriterException ex) {
            throw new DocumentGenerationException(
                    "No se pudo generar el PDF de la solicitud " + data.requestId(), ex);
        }
    }

    private void drawHeader(PDPageContentStream out, PDFont bold, PDFont regular, float width, float height)
            throws IOException {
        out.setNonStrokingColor(0.12f, 0.25f, 0.45f);
        out.addRect(0, height - 82f, width, 82f);
        out.fill();
        write(out, bold, 22, MARGIN, height - 44f, 1f, 1f, 1f, "BarrioDigital");
        write(out, regular, 10, MARGIN, height - 62f, 1f, 1f, 1f, "Plataforma de trámites comunales");
    }

    private float drawTitle(PDPageContentStream out, PDFont bold, PDFont regular, DocumentType type,
            DocumentData data, float y) throws IOException {
        write(out, bold, 18, MARGIN, y, 0.1f, 0.1f, 0.1f, type.title());
        write(out, regular, 11, MARGIN, y - 20f, 0.35f, 0.35f, 0.35f, "Folio N° " + data.requestId());
        return y - 56f;
    }

    private float drawIntro(PDPageContentStream out, PDFont regular, DocumentType type, DocumentData data,
            float width, float y) throws IOException {
        String text = type == DocumentType.INGRESO
                ? "Se deja constancia de que la solicitud indicada fue ingresada en BarrioDigital. Conserve este "
                        + "documento: el número de folio permite consultar su avance."
                : "Se certifica que la solicitud indicada fue resuelta por el municipio, según consta en los "
                        + "registros de BarrioDigital.";
        for (String line : wrap(text, regular, 11, width - 2 * MARGIN)) {
            write(out, regular, 11, MARGIN, y, 0.1f, 0.1f, 0.1f, line);
            y -= LINE_HEIGHT;
        }
        return y - 18f;
    }

    private void drawDetails(PDPageContentStream out, PDFont bold, PDFont regular, DocumentType type,
            DocumentData data, float width, float y) throws IOException {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] { "Tipo de trámite", orDash(data.procedureType()) });
        rows.add(new String[] { "Descripción", orDash(data.description()) });
        rows.add(new String[] { "Estado", data.status() == null ? "-" : data.status().name().replace('_', ' ') });
        rows.add(new String[] { "Fecha de ingreso", format(data.createdAt()) });
        rows.add(new String[] { "Solicitante", orDash(data.requesterName()) });
        rows.add(new String[] { "RUT", RutMasker.mask(data.citizenRut()) });
        if (type == DocumentType.RESOLUCION) {
            rows.add(new String[] { "Fecha de emisión", DATE_FORMAT.format(ZonedDateTime.now(DISPLAY_ZONE)) });
        }
        float valueX = MARGIN + 130f;
        float valueWidth = width - MARGIN - valueX;
        for (String[] row : rows) {
            write(out, bold, 10, MARGIN, y, 0.35f, 0.35f, 0.35f, row[0]);
            for (String line : wrap(row[1], regular, 11, valueWidth)) {
                write(out, regular, 11, valueX, y, 0.1f, 0.1f, 0.1f, line);
                y -= LINE_HEIGHT;
            }
            y -= 8f;
        }
    }

    private void drawVerification(PDPageContentStream out, PDFont bold, PDFont regular, String code, float width)
            throws IOException, WriterException {
        float qrBottom = 110f;
        ByteMatrix matrix = Encoder.encode(code, ErrorCorrectionLevel.M).getMatrix();
        int modules = matrix.getWidth() + 2 * QR_QUIET_MODULES;
        float cell = QR_SIZE / modules;
        out.setNonStrokingColor(0f, 0f, 0f);
        for (int row = 0; row < matrix.getHeight(); row++) {
            for (int col = 0; col < matrix.getWidth(); col++) {
                if (matrix.get(col, row) == 1) {
                    float x = MARGIN + (col + QR_QUIET_MODULES) * cell;
                    float y = qrBottom + QR_SIZE - (row + QR_QUIET_MODULES + 1) * cell;
                    out.addRect(x, y, cell, cell);
                }
            }
        }
        out.fill();

        float textX = MARGIN + QR_SIZE + 18f;
        write(out, bold, 11, textX, qrBottom + QR_SIZE - 24f, 0.1f, 0.1f, 0.1f, "Verificación del documento");
        float y = qrBottom + QR_SIZE - 42f;
        String help = "El personal municipal puede comprobar la autenticidad de este documento ingresando el "
                + "siguiente código en la sección Trámites de BarrioDigital:";
        for (String line : wrap(help, regular, 9, width - MARGIN - textX)) {
            write(out, regular, 9, textX, y, 0.35f, 0.35f, 0.35f, line);
            y -= 12f;
        }
        write(out, bold, 9, textX, y - 6f, 0.1f, 0.1f, 0.1f, code);
        write(out, regular, 8, MARGIN, 60f, 0.5f, 0.5f, 0.5f,
                "Documento emitido automáticamente por BarrioDigital. No requiere firma.");
    }

    private static void write(PDPageContentStream out, PDFont font, float size, float x, float y,
            float r, float g, float b, String text) throws IOException {
        out.beginText();
        out.setFont(font, size);
        out.setNonStrokingColor(r, g, b);
        out.newLineAtOffset(x, y);
        out.showText(printable(text));
        out.endText();
    }

    /** Parte el texto en líneas que caben en el ancho indicado. */
    private static List<String> wrap(String text, PDFont font, float size, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : printable(text).split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && font.getStringWidth(candidate) / 1000f * size > maxWidth) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines.isEmpty() ? List.of("-") : lines;
    }

    /**
     * Las fuentes estándar de PDF solo cubren Latin-1 (acentos y ñ incluidos). Un carácter fuera de ese
     * rango se reemplaza por "?" en lugar de hacer fallar la generación del documento.
     */
    static String printable(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder safe = new StringBuilder(text.length());
        text.codePoints().forEach(cp -> {
            if (cp == '\n' || cp == '\r' || cp == '\t') {
                safe.append(' ');
            } else if ((cp >= 0x20 && cp <= 0x7E) || (cp >= 0xA0 && cp <= 0xFF)) {
                safe.appendCodePoint(cp);
            } else {
                safe.append('?');
            }
        });
        return safe.toString();
    }

    private static String format(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "-";
        }
        // La fecha se guarda en la hora del servidor; se muestra en hora de Chile continental.
        return DATE_FORMAT.format(dateTime.atZone(ZoneId.systemDefault()).withZoneSameInstant(DISPLAY_ZONE));
    }

    private static String orDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
