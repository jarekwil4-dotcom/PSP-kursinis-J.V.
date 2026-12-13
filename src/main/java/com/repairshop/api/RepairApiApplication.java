package com.repairshop.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Phase III: the repair order system as a SaaS REST API.
 * <p>
 * Run locally: {@code mvn spring-boot:run} (needs the JWT_SECRET environment variable),
 * or in a container: {@code docker compose up --build} (see README).
 * <p>
 * The API is only a thin layer: every rule is still checked in {@code RepairOrderService},
 * exactly as in the desktop program.
 */
@SpringBootApplication
public class RepairApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(RepairApiApplication.class, args);
    }
}
