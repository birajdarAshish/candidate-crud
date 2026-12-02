package com.candidate.command.CandidateCommand;

import org.springframework.boot.SpringApplication;

public class TestCandidateCommandApplication {

	public static void main(String[] args) {
		SpringApplication.from(CandidateCommandApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
