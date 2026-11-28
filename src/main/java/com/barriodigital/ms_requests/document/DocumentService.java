package com.barriodigital.ms_requests.document;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.barriodigital.ms_requests.model.RequestEntity;
import com.barriodigital.ms_requests.model.RequestStatus;
import com.barriodigital.ms_requests.repository.RequestRepository;
import com.barriodigital.ms_requests.security.Requester;
import com.barriodigital.ms_requests.service.RequestService;

import lombok.RequiredArgsConstructor;

/** Genera los PDF de una solicitud y verifica el código de un documento ya emitido. */
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final RequestService requests;
    private final RequestRepository repository;
    private final PdfDocumentGenerator generator;
    private final DocumentSigner signer;

    /**
     * Misma regla de acceso que consultar la solicitud: un Cliente solo obtiene los documentos de las suyas
     * (las de otro vecino responden 404). El certificado de resolución solo existe si ya está RESUELTA.
     */
    public GeneratedDocument generate(Long requestId, DocumentType type, Requester requester) {
        RequestEntity request = requests.getRequestById(requestId, requester);
        if (type == DocumentType.RESOLUCION && request.getStatus() != RequestStatus.RESUELTO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El certificado de resolución solo se emite cuando la solicitud está resuelta");
        }
        return new GeneratedDocument(type.fileName(requestId), generator.generate(DocumentData.from(request), type));
    }

    /** Un código falso, alterado o de una solicitud inexistente responde {@code valid=false}, sin detalle. */
    public DocumentVerification verify(String code) {
        return signer.verify(code)
                .flatMap(signed -> repository.findById(signed.requestId())
                        .map(request -> new DocumentVerification(true, request.getId(), signed.type().title(),
                                request.getType(), request.getStatus(), request.getRequesterName(),
                                request.getCreatedAt())))
                .orElseGet(DocumentVerification::invalid);
    }
}
