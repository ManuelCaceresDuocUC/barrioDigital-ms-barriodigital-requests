package com.barriodigital.ms_requests.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.barriodigital.ms_requests.dto.UtcTime;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "requests")
public class RequestEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Id del tipo de trámite en ms-barriodigital-catalog. */
    @Column(name = "procedure_id")
    private Long procedureId;

    /** Nombre del tipo de trámite al momento de crear la solicitud (copia del catálogo). */
    private String type;

    /** Resumen de una línea de lo que el vecino respondió (o su texto libre, en trámites sin formulario). */
    private String description;

    /** Respuestas del formulario del trámite, como JSON de {@link FormAnswer}. Nulo en solicitudes anteriores. */
    @JsonIgnore
    @Lob
    @Column(name = "form_data")
    private String formData;

    @Enumerated(EnumType.STRING)
    private RequestStatus status;

    /** Dueño de la solicitud: el {@code oid} del JWT (o el del vecino, si la ingresó un Operador/Admin). */
    private String userId;

    /**
     * Correo del solicitante: el del JWT si lo creó el propio vecino, o el que indicó el Operador/Admin
     * si ingresó la solicitud a nombre de un vecino. Se usa para notificar y para mostrar al personal.
     */
    @Column(name = "requester_email")
    private String requesterEmail;

    /** Nombre del solicitante (JWT). Vacío si la solicitud la ingresó el personal a nombre de un vecino. */
    @Column(name = "requester_name")
    private String requesterName;

    @CreationTimestamp
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = UtcTime.PATTERN)
    private LocalDateTime createdAt;

    /** RUT del ciudadano (opcional). Solo para emitir certificados: no se expone por la API. */
    @JsonIgnore
    @Column(name = "citizen_rut")
    private String citizenRut;

    /** Respuestas del formulario, ya leídas, para la API. */
    @JsonProperty("answers")
    public List<FormAnswer> getAnswers() {
        return FormAnswers.fromJson(formData);
    }
}
