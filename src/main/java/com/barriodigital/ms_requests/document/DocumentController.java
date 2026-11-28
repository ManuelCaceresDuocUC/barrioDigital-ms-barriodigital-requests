package com.barriodigital.ms_requests.document;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.barriodigital.ms_requests.security.Requester;

import lombok.RequiredArgsConstructor;

/** Descarga del comprobante o certificado en PDF y verificación del código del QR. */
@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService service;

    // El Cliente descarga los de sus solicitudes; Operador y Admin, los de cualquiera. El Auditor es de solo
    // lectura y no recibe documentos con datos del vecino.
    @GetMapping("/{id}/document")
    @PreAuthorize("hasAnyAuthority('Cliente', 'Operador', 'Admin')")
    public ResponseEntity<byte[]> download(
            @PathVariable Long id,
            @RequestParam(defaultValue = "INGRESO") DocumentType type,
            @AuthenticationPrincipal Jwt jwt) {
        GeneratedDocument document = service.generate(id, type, Requester.from(jwt));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(document.fileName()).build().toString())
                .body(document.content());
    }

    // Solo el personal verifica documentos.
    @GetMapping("/documents/verify")
    @PreAuthorize("hasAnyAuthority('Operador', 'Admin')")
    public DocumentVerification verify(@RequestParam String code) {
        return service.verify(code);
    }
}
