package com.instabuy.oms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point for the InstaBuy Order Management System (OMS) Spring Boot application.
 * Enables async execution and scheduled task support.
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class InstaBuyOmsApplication {

    /** Bootstraps the Spring application context. */
    public static void main(String[] args) {
        SpringApplication.run(InstaBuyOmsApplication.class, args);
    }
}
