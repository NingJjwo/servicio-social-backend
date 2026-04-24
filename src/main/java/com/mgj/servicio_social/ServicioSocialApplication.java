package com.mgj.servicio_social;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
public class ServicioSocialApplication {

	public static void main(String[] args) {
		SpringApplication.run(ServicioSocialApplication.class, args);
	}

}
