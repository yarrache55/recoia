package com.recoia.catalog.grpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Starts the gRPC server (on its own port, 9092) next to the normal HTTP server (8082).
 */
@Component
public class GrpcServerRunner {

    private final CatalogGrpcService catalogGrpcService;
    private final int port;
    private Server server;

    public GrpcServerRunner(CatalogGrpcService catalogGrpcService, @Value("${recoia.grpc.port}") int port) {
        this.catalogGrpcService = catalogGrpcService;
        this.port = port;
    }

    @PostConstruct
    public void start() {
        try {
            server = ServerBuilder.forPort(port)
                    .addService(catalogGrpcService)
                    .build()
                    .start();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot start the gRPC server on port " + port, e);
        }
        System.out.println(">>> catalog-service: gRPC server started on port " + port);
    }

    @PreDestroy
    public void stop() {
        if (server != null) server.shutdown();
    }
}
