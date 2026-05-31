package com.example.hrms.bootstrap;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ApplicationUrlLogger {

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        System.out.println("\n----------------------------------------------------------");
        System.out.println("  UYGULAMA ERISIM BILGILERI");
        System.out.println("----------------------------------------------------------");
        System.out.println("  Backend  (Spring Boot) : http://localhost:8080");
        System.out.println("----------------------------------------------------------\n");
    }
}