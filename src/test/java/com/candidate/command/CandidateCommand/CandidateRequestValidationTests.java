package com.candidate.command.CandidateCommand;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.candidate.command.CandidateCommand.dto.CandidateRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CandidateRequestValidationTests {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsValuesThatExceedRequestLimits() {
        CandidateRequest request = new CandidateRequest(
            "Candidate",
            "candidate@example.com",
            null,
            null,
            null,
            null,
            new BigDecimal("1000.0"),
            0,
            new BigDecimal("1000000000000.00"),
            null,
            "x".repeat(5001),
            java.util.Collections.nCopies(51, "Java")
        );

        Set<String> invalidFields = validator.validate(request).stream()
            .map(violation -> violation.getPropertyPath().toString())
            .collect(Collectors.toSet());

        assertTrue(invalidFields.containsAll(Set.of(
            "yearsOfExperience",
            "expectedSalary",
            "summary",
            "skills"
        )));
    }

    @Test
    void rejectsBlankOrOversizedSkills() {
        CandidateRequest request = new CandidateRequest(
            "Candidate",
            "candidate@example.com",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            List.of(" ", "x".repeat(101))
        );

        long invalidSkillValues = validator.validate(request).stream()
            .filter(violation -> violation.getPropertyPath().toString().startsWith("skills["))
            .count();

        assertTrue(invalidSkillValues >= 2);
    }
}
