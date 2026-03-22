package com.nova.authorized;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@MapperScan("com.nova.authorized.dao")
@EnableFeignClients
public class AuthorizedApplication {

	public static void main(String[] args) {
		SpringApplication.run(AuthorizedApplication.class, args);
	}

}
