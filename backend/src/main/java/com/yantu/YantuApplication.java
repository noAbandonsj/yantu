package com.yantu;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.yantu.**.mapper")
public class YantuApplication {
    public static void main(String[] args) {
        SpringApplication.run(YantuApplication.class, args);
    }
}
