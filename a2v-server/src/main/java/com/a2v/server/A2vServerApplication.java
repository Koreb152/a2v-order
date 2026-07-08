package com.a2v.server;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.a2v")
@MapperScan("com.a2v.server.mapper")
public class A2vServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(A2vServerApplication.class, args);
    }
}
