package com.webapplication.ss_app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SsAppApplication {

	public static void main(String[] args) {
		SpringApplication.run(SsAppApplication.class, args);
	}

}
