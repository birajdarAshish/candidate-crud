package com.candidate.command.CandidateCommand.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record CandidateRequest(
    @NotBlank @Size(max = 150) String fullName,
    @NotBlank @Email @Size(max = 150) String email,
    @Size(max = 30) String phone,
    @Size(max = 120) String location,
    @Size(max = 120) String currentTitle,
    @Size(max = 120) String currentCompany,
    @DecimalMin("0.0") @Digits(integer = 3, fraction = 1) BigDecimal yearsOfExperience,
    @Min(0) Integer noticePeriodDays,
    @DecimalMin("0.0") @Digits(integer = 12, fraction = 2) BigDecimal expectedSalary,
    @Size(max = 10) String currency,
    @Size(max = 5000) String summary,
    @Size(max = 50) List<@NotBlank @Size(max = 100) String> skills
) {
}
