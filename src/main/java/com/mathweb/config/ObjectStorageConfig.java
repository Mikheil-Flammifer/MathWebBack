package com.mathweb.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

import java.net.URI;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "file.upload.s3.enabled", havingValue = "true")
class ObjectStorageConfig {
    @Bean
    S3Client mediaS3Client(@Value("${file.upload.s3.region}") String region,
                           @Value("${file.upload.s3.endpoint}") String endpoint) {
        if (region.isBlank()) throw new IllegalStateException("MEDIA_S3_REGION is required");
        var builder = S3Client.builder().region(Region.of(region));
        if (!endpoint.isBlank()) {
            URI uri = URI.create(endpoint);
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
                throw new IllegalStateException("MEDIA_S3_ENDPOINT must be an HTTPS endpoint");
            }
            builder.endpointOverride(uri)
                    .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                    .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                    .serviceConfiguration(S3Configuration.builder()
                            .pathStyleAccessEnabled(true)
                            .chunkedEncodingEnabled(false)
                            .build());
        }
        return builder.build();
    }
}
