package com.example.digisales;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling; // 👈 මේක Import වෙන්න ඕන

@SpringBootApplication
@EnableScheduling // 👈 මේක අනිවාර්යයෙන්ම දාන්න!
public class DigisalesApplication {
	public static void main(String[] args) {
		SpringApplication.run(DigisalesApplication.class, args);
	}
}
