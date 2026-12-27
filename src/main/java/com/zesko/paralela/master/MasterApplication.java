package com.zesko.paralela.master;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.zesko.paralela")
public class MasterApplication {

    public static void main(String[] args) {

        SpringApplication.run(
                MasterApplication.class,
                args
        );

    }
}
