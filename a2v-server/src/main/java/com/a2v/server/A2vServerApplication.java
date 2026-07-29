package com.a2v.server;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication(scanBasePackages = "com.a2v")
@MapperScan("com.a2v.server.mapper")
@EnableCaching
public class A2vServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(A2vServerApplication.class, args);
    }
}
