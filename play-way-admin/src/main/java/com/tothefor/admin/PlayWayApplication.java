package com.tothefor.admin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Play-Way 主启动类 */
@SpringBootApplication(scanBasePackages = {"com.tothefor.admin", "com.tothefor.demo"})
public class PlayWayApplication {

    /**
     * 应用入口，启动 Spring Boot 容器。
     *
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        SpringApplication.run(PlayWayApplication.class, args);
    }
}
