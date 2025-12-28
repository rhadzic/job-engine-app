package com.clickup.sync;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * ClickUp Sync Service - Webhook-based task synchronization
 *
 * Architecture: Hexagonal / Ports & Adapters
 * - Domain: Pure business logic (domain/model)
 * - Application: Use cases & ports (application/port, application/usecase)
 * - Adapters: External integrations (adapter/in, adapter/out)
 */
@SpringBootApplication
@EnableScheduling
public class ClickUpSyncApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClickUpSyncApplication.class, args);
    }
}

