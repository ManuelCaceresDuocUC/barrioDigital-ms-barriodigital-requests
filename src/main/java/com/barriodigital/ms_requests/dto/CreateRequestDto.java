package com.barriodigital.ms_requests.dto;

import java.util.Map;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos que el cliente envía para crear una solicitud. El nombre del tipo, el estado
 * y la fecha los define el servidor.
 *
 * @param description texto libre; solo se usa (y es obligatorio) en trámites sin formulario
 * @param answers respuestas del formulario del trámite, por clave de campo; el servidor las valida contra
 *               los campos que define el catálogo
 * @param userId solo lo respeta el servidor cuando quien crea es Operador o Admin (ingreso a nombre
 *               de un vecino, con el {@code oid} del vecino); para un Cliente se ignora y el dueño
 *               es siempre el {@code oid} de su JWT.
 * @param citizenEmail correo del vecino. Obligatorio cuando quien crea es Operador o Admin (ingreso
 *               a nombre de un vecino); para un Cliente se ignora y se usa el correo de su JWT.
 */
public record CreateRequestDto(
        @NotNull(message = "Debes elegir un tipo de trámite")
        Long procedureId,

        @Size(max = 255, message = "La descripción admite hasta {max} caracteres")
        String description,

        Map<String, Object> answers,

        String userId,

        @Size(max = 12, message = "El RUT admite hasta {max} caracteres")
        String citizenRut,

        @Email(message = "El correo del vecino no es válido")
        @Size(max = 254, message = "El correo admite hasta {max} caracteres")
        String citizenEmail
) {

    /** Solicitud con texto libre (trámites sin formulario). */
    public CreateRequestDto(Long procedureId, String description, String userId, String citizenRut,
            String citizenEmail) {
        this(procedureId, description, null, userId, citizenRut, citizenEmail);
    }
}
