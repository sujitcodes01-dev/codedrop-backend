package com.sujitCodes01.CodeDrop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CodeDropApplication {

    public static void main(String[] args) {
        SpringApplication.run(CodeDropApplication.class, args);
    }
}
