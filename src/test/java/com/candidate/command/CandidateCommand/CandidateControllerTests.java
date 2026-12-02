package com.candidate.command.CandidateCommand;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.candidate.command.CandidateCommand.controller.CandidateController;
import com.candidate.command.CandidateCommand.dto.CandidateRequest;
import com.candidate.command.CandidateCommand.dto.CandidateResponse;
import com.candidate.command.CandidateCommand.exception.DuplicateResourceException;
import com.candidate.command.CandidateCommand.exception.GlobalExceptionHandler;
import com.candidate.command.CandidateCommand.exception.ResourceNotFoundException;
import com.candidate.command.CandidateCommand.service.CandidateService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CandidateController.class)
@Import(GlobalExceptionHandler.class)
class CandidateControllerTests {

    private static final UUID CANDIDATE_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final String VALID_REQUEST = """
        {
          "fullName": "Taylor Candidate",
          "email": "taylor@example.com",
          "phone": "+1 555 123 4567",
          "location": "Seattle",
          "currentTitle": "Engineer",
          "currentCompany": "Example Corp",
          "yearsOfExperience": 5.0,
          "noticePeriodDays": 30,
          "expectedSalary": 125000.00,
          "currency": "USD",
          "summary": "Backend engineer",
          "skills": ["Java", "Spring"]
        }
        """;
    private static final CandidateResponse CANDIDATE = new CandidateResponse(
        CANDIDATE_ID,
        "Taylor Candidate",
        "taylor@example.com",
        "+1 555 123 4567",
        "Seattle",
        "Engineer",
        "Example Corp",
        new BigDecimal("5.0"),
        30,
        new BigDecimal("125000.00"),
        "USD",
        "Backend engineer",
        List.of("Java", "Spring"),
        Instant.parse("2026-01-01T10:00:00Z"),
        Instant.parse("2026-01-01T10:00:00Z")
    );

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CandidateService candidateService;

    @Test
    void createReturnsCreatedCandidateAndLocation() throws Exception {
        when(candidateService.create(any(CandidateRequest.class))).thenReturn(CANDIDATE);

        mockMvc.perform(post("/api/candidates")
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_REQUEST))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", containsString("/api/candidates/" + CANDIDATE_ID)))
            .andExpect(jsonPath("$.id").value(CANDIDATE_ID.toString()))
            .andExpect(jsonPath("$.skills[0]").value("Java"));

        verify(candidateService).create(any(CandidateRequest.class));
    }

    @Test
    void getByIdReturnsCandidate() throws Exception {
        when(candidateService.getById(CANDIDATE_ID)).thenReturn(CANDIDATE);

        mockMvc.perform(get("/api/candidates/{id}", CANDIDATE_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(CANDIDATE_ID.toString()))
            .andExpect(jsonPath("$.email").value("taylor@example.com"));

        verify(candidateService).getById(CANDIDATE_ID);
    }

    @Test
    void getAllReturnsCandidateList() throws Exception {
        when(candidateService.getAll()).thenReturn(List.of(CANDIDATE));

        mockMvc.perform(get("/api/candidates"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(CANDIDATE_ID.toString()));

        verify(candidateService).getAll();
    }

    @Test
    void updateReturnsUpdatedCandidate() throws Exception {
        when(candidateService.update(eq(CANDIDATE_ID), any(CandidateRequest.class))).thenReturn(CANDIDATE);

        mockMvc.perform(put("/api/candidates/{id}", CANDIDATE_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_REQUEST))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(CANDIDATE_ID.toString()))
            .andExpect(jsonPath("$.skills[1]").value("Spring"));

        verify(candidateService).update(eq(CANDIDATE_ID), any(CandidateRequest.class));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/candidates/{id}", CANDIDATE_ID))
            .andExpect(status().isNoContent());

        verify(candidateService).delete(CANDIDATE_ID);
    }

    @Test
    void createRejectsInvalidRequestBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/candidates")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"fullName":" ","email":"not-an-email"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value(containsString("fullName")));

        verify(candidateService, never()).create(any(CandidateRequest.class));
    }

    @Test
    void updateRejectsInvalidRequestBeforeCallingService() throws Exception {
        mockMvc.perform(put("/api/candidates/{id}", CANDIDATE_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"fullName":"Taylor Candidate","email":"not-an-email"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value(containsString("email")));

        verify(candidateService, never()).update(eq(CANDIDATE_ID), any(CandidateRequest.class));
    }

    @Test
    void missingCandidateReturnsNotFound() throws Exception {
        when(candidateService.getById(CANDIDATE_ID))
            .thenThrow(new ResourceNotFoundException("Candidate not found: " + CANDIDATE_ID));

        mockMvc.perform(get("/api/candidates/{id}", CANDIDATE_ID))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value(containsString("Candidate not found")));
    }

    @Test
    void duplicateCandidateReturnsConflict() throws Exception {
        when(candidateService.create(any(CandidateRequest.class)))
            .thenThrow(new DuplicateResourceException("Candidate already exists"));

        mockMvc.perform(post("/api/candidates")
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_REQUEST))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Candidate already exists"));
    }
}
