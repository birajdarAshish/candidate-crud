package com.candidate.command.CandidateCommand;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CandidateCommandApplication {

	public static void main(String[] args) {
		SpringApplication.run(CandidateCommandApplication.class, args);
	}

}
