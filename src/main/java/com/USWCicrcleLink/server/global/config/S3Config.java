package com.USWCicrcleLink.server.global.config;

import com.amazonaws.ClientConfiguration;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.auth.DefaultAWSCredentialsProviderChain;
import com.amazonaws.auth.InstanceProfileCredentialsProvider;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class S3Config {

    @Value("${cloud.aws.s3.credentials}")
    private String credentialsType;

    @Value("${cloud.aws.s3.region}")
    private String region;

    // 비어 있으면 AWS S3 를 쓴다. 값이 있으면 그 주소의 S3 호환 저장소를 쓴다(자체 호스팅용).
    @Value("${cloud.aws.s3.endpoint:}")
    private String endpoint;

    @Bean
    public AmazonS3 amazonS3() {
        AWSCredentialsProvider awsCredentialsProvider;

        if ("instance-profile".equals(credentialsType)) {
            awsCredentialsProvider = new InstanceProfileCredentialsProvider(false);
        } else {
            awsCredentialsProvider = new DefaultAWSCredentialsProviderChain();
        }

        AmazonS3ClientBuilder builder = AmazonS3ClientBuilder.standard()
                .withCredentials(awsCredentialsProvider);  // 선택된 자격 증명 공급자 적용

        if (endpoint == null || endpoint.isBlank()) {
            return builder.withRegion(region).build();
        }

        // S3 호환 저장소: 버킷 이름을 주소 뒤 경로로 붙이고(path-style), 서명 방식은 V4 로 고정한다.
        ClientConfiguration clientConfiguration = new ClientConfiguration();
        clientConfiguration.setSignerOverride("AWSS3V4SignerType");

        return builder
                .withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(endpoint.trim(), region))
                .withPathStyleAccessEnabled(true)
                .withClientConfiguration(clientConfiguration)
                .build();
    }
}
