package com.zesko.paralela.messaging;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
@Profile({"master", "worker"})
public class PodReadinessMarker {

    @EventListener(ApplicationReadyEvent.class)
    public void marcarListo() {
        try {
            Path marker = Paths.get(System.getProperty("java.io.tmpdir"), "app-ready");
            Files.writeString(marker, "READY\n");
        } catch (IOException e) {
            System.err.println("No se pudo crear el marcador de readiness: " + e.getMessage());
        }
    }
}
