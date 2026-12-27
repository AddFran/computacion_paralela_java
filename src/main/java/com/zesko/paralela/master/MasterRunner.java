package com.zesko.paralela.master;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("master")
public class MasterRunner implements CommandLineRunner {

    private final MasterService masterService;

    public MasterRunner(MasterService masterService) {
        this.masterService = masterService;
    }

    @Override
    public void run(String... args) throws Exception {

        masterService.iniciarProcesamiento();

    }
}