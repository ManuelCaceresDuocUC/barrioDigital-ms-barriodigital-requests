package com.barriodigital.ms_requests.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.barriodigital.ms_requests.model.RequestEntity;
import com.barriodigital.ms_requests.model.RequestStatus;
import com.barriodigital.ms_requests.repository.RequestRepository;
import com.barriodigital.ms_requests.security.Requester;
import com.barriodigital.ms_requests.service.RequestService;

class DocumentServiceTest {

    private final RequestService requests = mock(RequestService.class);
    private final RequestRepository repository = mock(RequestRepository.class);
    private final PdfDocumentGenerator generator = mock(PdfDocumentGenerator.class);
    private final DocumentSigner signer = new DocumentSigner(new DocumentProperties("clave-de-prueba-123456"));
    private final DocumentService service = new DocumentService(requests, repository, generator, signer);

    private final Requester cliente = new Requester("oid-ana", "ana@x.cl", "Ana", Set.of("Cliente"));

    private RequestEntity request(RequestStatus status) {
        RequestEntity request = new RequestEntity();
        request.setId(15L);
        request.setType("Certificado de residencia");
        request.setStatus(status);
        request.setRequesterName("Ana");
        return request;
    }

    @Test
    void elComprobanteDeIngresoSeGeneraConElNombreDeArchivoEsperado() {
        when(requests.getRequestById(15L, cliente)).thenReturn(request(RequestStatus.INGRESADO));
        when(generator.generate(any(), eq(DocumentType.INGRESO))).thenReturn(new byte[] { 9 });

        GeneratedDocument document = service.generate(15L, DocumentType.INGRESO, cliente);

        assertThat(document.fileName()).isEqualTo("comprobante-ingreso-15.pdf");
        assertThat(document.content()).containsExactly(9);
    }

    @Test
    void elCertificadoDeResolucionNoSeEmiteSiLaSolicitudNoEstaResuelta() {
        when(requests.getRequestById(15L, cliente)).thenReturn(request(RequestStatus.ADMITIDO));

        assertThatThrownBy(() -> service.generate(15L, DocumentType.RESOLUCION, cliente))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verifyNoInteractions(generator);
    }

    @Test
    void elCertificadoDeResolucionSeEmiteSiEstaResuelta() {
        when(requests.getRequestById(15L, cliente)).thenReturn(request(RequestStatus.RESUELTO));
        when(generator.generate(any(), eq(DocumentType.RESOLUCION))).thenReturn(new byte[] { 1 });

        assertThat(service.generate(15L, DocumentType.RESOLUCION, cliente).fileName())
                .isEqualTo("certificado-resolucion-15.pdf");
    }

    @Test
    void elAccesoLoDecideElServicioDeSolicitudes() {
        when(requests.getRequestById(2L, cliente))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Trámite no encontrado"));

        assertThatThrownBy(() -> service.generate(2L, DocumentType.INGRESO, cliente))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verifyNoInteractions(generator);
    }

    @Test
    void unCodigoAutenticoDevuelveLosDatosMinimosDelTramite() {
        when(repository.findById(15L)).thenReturn(Optional.of(request(RequestStatus.RESUELTO)));

        DocumentVerification result = service.verify(signer.sign(15L, DocumentType.INGRESO));

        assertThat(result.valid()).isTrue();
        assertThat(result.requestId()).isEqualTo(15L);
        assertThat(result.documentType()).isEqualTo("Comprobante de ingreso");
        assertThat(result.currentStatus()).isEqualTo(RequestStatus.RESUELTO);
        assertThat(result.requesterName()).isEqualTo("Ana");
    }

    @Test
    void unCodigoFalsoOdeUnTramiteInexistenteNoEsValido() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThat(service.verify("BD1.15.I.firma-falsa").valid()).isFalse();
        assertThat(service.verify(signer.sign(99L, DocumentType.INGRESO)).valid()).isFalse();
        assertThat(service.verify(null).valid()).isFalse();
    }
}
