package com.jobagent.candidate.service;

import com.jobagent.candidate.dto.CandidateProfileRequest;
import com.jobagent.candidate.dto.CandidateProfileResponse;
import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.candidate.mapper.CandidateProfileMapper;
import com.jobagent.candidate.repository.CandidateProfileRepository;
import com.jobagent.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CandidateProfileServiceTest {

    @Mock
    private CandidateProfileRepository repository;

    @Mock
    private CandidateProfileMapper mapper;

    @InjectMocks
    private CandidateProfileService service;

    private CandidateProfileRequest request;

    @BeforeEach
    void setUp() {
        request = new CandidateProfileRequest(
            "Candidate", "Demo", "candidate@example.com",
            "+212600000000", "Casablanca",
            "https://portfolio.example.com", null
        );
    }

    @Test
    void shouldCreateCandidateSuccessfully() {
        CandidateProfile entity = CandidateProfile.builder()
            .id(1L).firstName("Candidate").lastName("Demo")
            .email("candidate@example.com").build();

        CandidateProfileResponse response = new CandidateProfileResponse(
            1L, "Candidate", "Demo", "candidate@example.com",
            "+212600000000", "Casablanca",
            "https://portfolio.example.com", null, null, null
        );

        when(repository.existsByEmailIgnoreCase(request.email())).thenReturn(false);
        when(mapper.toEntity(request)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response);

        CandidateProfileResponse result = service.create(request);

        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals("Casablanca", result.location());
        verify(repository).save(entity);
    }

    @Test
    void shouldRejectDuplicateEmail() {
        when(repository.existsByEmailIgnoreCase(request.email())).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> service.create(request));
        verify(repository, never()).save(any());
    }

    @Test
    void shouldReturnCandidateById() {
        CandidateProfile entity = CandidateProfile.builder().id(1L).build();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));

        service.getById(1L);

        verify(mapper).toResponse(entity);
    }

    @Test
    void shouldThrowWhenCandidateDoesNotExist() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getById(99L));
    }

    @Test
    void shouldDeleteCandidate() {
        CandidateProfile entity = CandidateProfile.builder().id(1L).build();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));

        service.delete(1L);

        verify(repository).delete(entity);
    }
}
