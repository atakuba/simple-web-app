package com.singleserver.simplewebapp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

@ConfigurationProperties(prefix = "app.csv-import")
public record CsvImportProperties(
        boolean enabled,
        Resource violationsFile,
        Resource scofflawsFile
) {
}