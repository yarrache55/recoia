package com.recoia.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Technical service n°2: Discovery (Eureka).
 * Every microservice registers here with its name and address (IP + port).
 * The gateway and Feign ask Eureka "where is user-service?" instead of
 * hard-coding the address. Dashboard: http://localhost:8761
 */
@SpringBootApplication
@EnableEurekaServer
public class DiscoveryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServiceApplication.class, args);
    }
}
