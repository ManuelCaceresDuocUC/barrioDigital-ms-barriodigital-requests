package com.barriodigital.ms_requests.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import com.barriodigital.ms_requests.config.SecurityConfig;
import com.barriodigital.ms_requests.document.DocumentController;
import com.barriodigital.ms_requests.document.DocumentService;
import com.barriodigital.ms_requests.document.DocumentType;
import com.barriodigital.ms_requests.document.DocumentVerification;
import com.barriodigital.ms_requests.document.GeneratedDocument;
import com.barriodigital.ms_requests.exception.GlobalExceptionHandler;
import com.barriodigital.ms_requests.security.Requester;

/** Descarga y verificación de documentos: acceso por rol y forma de la respuesta. */
@SpringJUnitWebConfig(classes = DocumentControllerTest.TestConfig.class)
class DocumentControllerTest {

    @Configuration
    @EnableWebMvc
    @Import({ SecurityConfig.class, GlobalExceptionHandler.class, DocumentController.class })
    static class TestConfig {

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> {
                throw new BadJwtException("decoder de prueba");
            };
        }

        @Bean
        DocumentService documentService() {
            return mock(DocumentService.class);
        }
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private DocumentService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        reset(service);
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private static RequestPostProcessor token(String oid, String role) {
        return jwt()
                .jwt(jwt -> jwt.claim("oid", oid).claim("roles", List.of(role)).claim("name", role))
                .authorities(new SimpleGrantedAuthority(role));
    }

    @Test
    void elClienteDescargaElPdfConNombreDeArchivoYElServicioRecibeSuOid() throws Exception {
        when(service.generate(eq(15L), eq(DocumentType.INGRESO), any()))
                .thenReturn(new GeneratedDocument("comprobante-ingreso-15.pdf", new byte[] { 37, 80, 68, 70 }));

        mockMvc.perform(get("/api/requests/15/document").with(token("oid-ana", "Cliente")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(result -> assertThat(result.getResponse().getHeader("Content-Disposition"))
                        .contains("comprobante-ingreso-15.pdf"))
                .andExpect(content().bytes(new byte[] { 37, 80, 68, 70 }));

        ArgumentCaptor<Requester> captor = ArgumentCaptor.forClass(Requester.class);
        verify(service).generate(eq(15L), eq(DocumentType.INGRESO), captor.capture());
        assertThat(captor.getValue().userId()).isEqualTo("oid-ana");
    }

    @Test
    void sePuedePedirElCertificadoDeResolucion() throws Exception {
        when(service.generate(eq(15L), eq(DocumentType.RESOLUCION), any()))
                .thenReturn(new GeneratedDocument("certificado-resolucion-15.pdf", new byte[] { 1 }));

        mockMvc.perform(get("/api/requests/15/document?type=RESOLUCION").with(token("oid-o", "Operador")))
                .andExpect(status().isOk());
    }

    @Test
    void unTipoDeDocumentoDesconocidoEsUnaPeticionInvalida() throws Exception {
        mockMvc.perform(get("/api/requests/15/document?type=OTRO").with(token("oid-ana", "Cliente")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void elAuditorNoDescargaDocumentos() throws Exception {
        mockMvc.perform(get("/api/requests/15/document").with(token("oid-u", "Auditor")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void sinTokenSeResponde401() throws Exception {
        mockMvc.perform(get("/api/requests/15/document")).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @Test
    void laSolicitudAjenaSeResponde404() throws Exception {
        when(service.generate(eq(2L), any(), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Trámite no encontrado"));

        mockMvc.perform(get("/api/requests/2/document").with(token("oid-ana", "Cliente")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Trámite no encontrado"));
    }

    @Test
    void elPersonalVerificaUnCodigo() throws Exception {
        when(service.verify("BD1.15.I.abc")).thenReturn(DocumentVerification.invalid());

        mockMvc.perform(get("/api/requests/documents/verify?code=BD1.15.I.abc").with(token("oid-o", "Operador")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false));
        mockMvc.perform(get("/api/requests/documents/verify?code=BD1.15.I.abc").with(token("oid-a", "Admin")))
                .andExpect(status().isOk());
    }

    @Test
    void elClienteYElAuditorNoVerificanCodigos() throws Exception {
        mockMvc.perform(get("/api/requests/documents/verify?code=x").with(token("oid-ana", "Cliente")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/requests/documents/verify?code=x").with(token("oid-u", "Auditor")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }
}
