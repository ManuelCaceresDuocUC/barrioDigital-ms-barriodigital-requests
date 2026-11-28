package com.barriodigital.ms_requests.document;

/** Oculta parte del RUT antes de ponerlo en un documento que viaja por correo: 12.345.678-9 pasa a 12.345.***-9. */
public final class RutMasker {

    private static final String UNKNOWN = "***";

    private RutMasker() {
    }

    public static String mask(String rut) {
        if (rut == null || rut.isBlank()) {
            return UNKNOWN;
        }
        String compact = rut.replace(".", "").replace(" ", "").toUpperCase();
        int dash = compact.indexOf('-');
        if (dash < 0 || dash != compact.lastIndexOf('-') || dash == compact.length() - 1) {
            return UNKNOWN;
        }
        String body = compact.substring(0, dash);
        String check = compact.substring(dash + 1);
        if (!body.matches("\\d{7,8}") || !check.matches("[\\dK]")) {
            return UNKNOWN;
        }
        // Se ocultan los últimos tres dígitos del cuerpo; los demás se muestran con puntos de miles.
        String visible = body.substring(0, body.length() - 3);
        String grouped = visible.length() > 3
                ? visible.substring(0, visible.length() - 3) + "." + visible.substring(visible.length() - 3)
                : visible;
        return grouped + ".***-" + check;
    }
}
