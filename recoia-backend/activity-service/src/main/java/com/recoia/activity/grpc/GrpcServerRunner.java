package com.recoia.activity.grpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;

/** Starts the gRPC server (port 9093) next to the HTTP server (8083). */
@Component
public class GrpcServerRunner {

    private final ActivityGrpcService activityGrpcService;
    private final int port;
    private Server server;

    public GrpcServerRunner(ActivityGrpcService activityGrpcService, @Value("${recoia.grpc.port}") int port) {
        this.activityGrpcService = activityGrpcService;
        this.port = port;
    }

    @PostConstruct
    public void start() {
        try {
            server = ServerBuilder.forPort(port)
                    .addService(activityGrpcService)
                    .build()
                    .start();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot start the gRPC server on port " + port, e);
        }
        System.out.println(">>> activity-service: gRPC server started on port " + port);
    }

    @PreDestroy
    public void stop() {
        if (server != null) server.shutdown();
    }
}
