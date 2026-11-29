package com.barriodigital.ms_requests.model;

/**
 * Una respuesta del formulario del trámite. Guarda el título que tenía el campo al momento de responder,
 * así la solicitud sigue leyéndose bien aunque después el administrador cambie el formulario.
 *
 * @param key   clave del campo en el catálogo
 * @param label título del campo
 * @param value respuesta ya normalizada, como texto (casilla: «Sí» o «No»; fecha: AAAA-MM-DD)
 */
public record FormAnswer(String key, String label, String value) {
}
