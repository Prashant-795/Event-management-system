package com.eventmgmt;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main Spring Boot entry point for the Online Event Management System.
 * Enables scheduled background jobs (such as expiring stale pending ticket orders)
 * and initializes the embedded Servlet container (Tomcat + Spring DispatcherServlet).
 */
@SpringBootApplication
@EnableScheduling
public class EventManagementApplication {

    /**
     * Launches the Spring Boot web application.
     *
     * @param args optional command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(EventManagementApplication.class, args);
    }
}
