package com.barriodigital.ms_requests.messaging;

import java.util.List;

/**
 * Orden de visita para la cuadrilla. notify la guarda y la envía por correo a {@code crewEmail}.
 *
 * @param ticketId  número de la solicitud
 * @param category  nombre del trámite
 * @param location  dirección de la visita; puede ser nula si el trámite no la pide
 * @param priority  NORMAL por ahora
 * @param details   respuestas del formulario del vecino
 */
public record CrewTicketEvent(
        String ticketId,
        String category,
        String location,
        String priority,
        String crewName,
        String crewMembers,
        String crewEmail,
        String vehiclePlate,
        String vehicleType,
        String contactPhone,
        List<Detail> details) {

    /** Una respuesta del formulario: título y valor. */
    public record Detail(String label, String value) {
    }
}
