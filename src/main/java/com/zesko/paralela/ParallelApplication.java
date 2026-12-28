package com.zesko.paralela;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ParallelApplication{
    public static void main(String[] args){
        SpringApplication.run(ParallelApplication.class,args);
    }
}
