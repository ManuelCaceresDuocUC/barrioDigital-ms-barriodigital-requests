package com.barriodigital.ms_requests.document;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Registra las propiedades de los documentos PDF. */
@Configuration
@EnableConfigurationProperties(DocumentProperties.class)
public class DocumentConfig {
}
