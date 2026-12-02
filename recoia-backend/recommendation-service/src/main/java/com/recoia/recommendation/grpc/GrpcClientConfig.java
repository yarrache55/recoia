package com.recoia.recommendation.grpc;

import com.recoia.grpc.activity.ActivityServiceGrpc;
import com.recoia.grpc.catalog.CatalogServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * gRPC clients.
 * A "channel" = the connection to a gRPC server.
 * A "stub"    = the generated Java object we call like a normal method:
 *               catalogStub.listBooks(request)
 * usePlaintext() = no TLS (OK for local development).
 */
@Configuration
public class GrpcClientConfig {

    @Bean(destroyMethod = "shutdown")
    public ManagedChannel catalogChannel(@Value("${recoia.grpc.catalog.host}") String host,
                                         @Value("${recoia.grpc.catalog.port}") int port) {
        return ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
    }

    @Bean(destroyMethod = "shutdown")
    public ManagedChannel activityChannel(@Value("${recoia.grpc.activity.host}") String host,
                                          @Value("${recoia.grpc.activity.port}") int port) {
        return ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
    }

    @Bean
    public CatalogServiceGrpc.CatalogServiceBlockingStub catalogStub(@Qualifier("catalogChannel") ManagedChannel channel) {
        return CatalogServiceGrpc.newBlockingStub(channel);
    }

    @Bean
    public ActivityServiceGrpc.ActivityServiceBlockingStub activityStub(@Qualifier("activityChannel") ManagedChannel channel) {
        return ActivityServiceGrpc.newBlockingStub(channel);
    }
}
