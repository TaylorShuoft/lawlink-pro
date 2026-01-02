package com.lawlink.pro;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.lawlink.pro.mapper")  // 强制扫描
public class LawlinkProApplication {
    public static void main(String[] args) {
        SpringApplication.run(LawlinkProApplication.class, args);
    }
}