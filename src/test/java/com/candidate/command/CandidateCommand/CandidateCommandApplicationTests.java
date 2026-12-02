package com.candidate.command.CandidateCommand;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class CandidateCommandApplicationTests {

	@Test
	void contextLoads() {
	}

}
