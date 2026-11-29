package com.barriodigital.ms_requests.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

import com.barriodigital.ms_requests.client.CatalogClient;
import com.barriodigital.ms_requests.client.CatalogField;
import com.barriodigital.ms_requests.client.CatalogProcedure;
import com.barriodigital.ms_requests.dto.CreateRequestDto;
import com.barriodigital.ms_requests.messaging.RequestStatusChangedEvent;
import com.barriodigital.ms_requests.model.FormAnswers;
import com.barriodigital.ms_requests.model.RequestEntity;
import com.barriodigital.ms_requests.repository.RequestRepository;
import com.barriodigital.ms_requests.repository.RequestStatusHistoryRepository;
import com.barriodigital.ms_requests.security.Requester;

/** Alta de solicitudes con formulario propio por trámite. */
class RequestServiceFormTest {

    private final RequestRepository repository = mock(RequestRepository.class);
    private final CatalogClient catalog = mock(CatalogClient.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final RequestService service = new RequestService(repository, mock(RequestStatusHistoryRepository.class),
            catalog, events);

    private static final Requester VECINA = new Requester("oid-ana", "ana@municipio.cl", "Ana", Set.of("Cliente"));

    @BeforeEach
    void tramiteConFormulario() {
        CatalogProcedure luminaria = new CatalogProcedure(9L, "Reparación de luminaria pública", true, List.of(
                new CatalogField("direccion", "Dirección", "TEXT", true, List.of()),
                new CatalogField("problema", "Problema", "SELECT", true, List.of("No enciende", "Intermitente"))));
        when(catalog.getProcedure(9L, "token")).thenReturn(luminaria);
        when(catalog.getProcedure(3L, "token")).thenReturn(new CatalogProcedure(3L, "Antiguo", true));
        when(repository.save(any(RequestEntity.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void guardaLasRespuestasYArmaLaDescripcionConElResumen() {
        RequestEntity saved = service.createRequest(new CreateRequestDto(9L, null,
                Map.of("direccion", "Calle Larga 123", "problema", "No enciende"), null, null, null), VECINA, "token");

        assertThat(saved.getDescription()).isEqualTo("Dirección: Calle Larga 123 · Problema: No enciende");
        assertThat(saved.getAnswers()).hasSize(2);
        assertThat(FormAnswers.location(saved.getAnswers())).isEqualTo("Calle Larga 123");
    }

    @Test
    void elEventoDeIngresoLlevaLaUbicacionYLosDetalles() {
        service.createRequest(new CreateRequestDto(9L, null,
                Map.of("direccion", "Calle Larga 123", "problema", "Intermitente"), null, null, null), VECINA, "token");

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(captor.capture());
        RequestStatusChangedEvent event = (RequestStatusChangedEvent) captor.getValue();
        assertThat(event.location()).isEqualTo("Calle Larga 123");
        assertThat(event.details()).hasSize(2);
    }

    @Test
    void unaRespuestaInvalidaNoCreaLaSolicitud() {
        assertThatThrownBy(() -> service.createRequest(new CreateRequestDto(9L, null,
                Map.of("problema", "No enciende"), null, null, null), VECINA, "token"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("«Dirección» es obligatorio");

        verify(repository, never()).save(any(RequestEntity.class));
    }

    @Test
    void unTramiteSinFormularioSigueExigiendoDescripcion() {
        assertThatThrownBy(() -> service.createRequest(new CreateRequestDto(3L, " ", null, null, null, null),
                VECINA, "token")).isInstanceOf(ResponseStatusException.class);

        RequestEntity saved = service.createRequest(new CreateRequestDto(3L, "Texto libre", null, null, null, null),
                VECINA, "token");
        assertThat(saved.getDescription()).isEqualTo("Texto libre");
        assertThat(saved.getAnswers()).isEmpty();
    }
}
