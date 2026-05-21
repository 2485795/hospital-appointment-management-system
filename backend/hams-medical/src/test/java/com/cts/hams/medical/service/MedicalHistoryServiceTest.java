package com.cts.hams.medical.service;

import com.cts.hams.medical.dto.MedicalHistoryRequest;
import com.cts.hams.medical.dto.MedicalHistoryResponse;
import com.cts.hams.medical.exception.ResourceNotFoundException;
import com.cts.hams.medical.model.MedicalHistory;
import com.cts.hams.medical.repository.MedicalHistoryRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedicalHistoryServiceTest {

    @Mock private MedicalHistoryRepository historyRepository;
    @InjectMocks private MedicalHistoryService historyService;

    private MedicalHistory existing;
    private MedicalHistoryRequest request;

    @BeforeEach
    void setUp() {
        // Authenticate as doctor userId=20 (matches doctorId on the record)
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "20", null, List.of(new SimpleGrantedAuthority("ROLE_DOCTOR"))));

        existing = MedicalHistory.builder()
                .historyId(1).patientId(10).doctorId(20).appointmentId(100)
                .symptoms("Fever").diagnosis("Flu").notes("Rest")
                .dateOfVisit(LocalDate.now()).build();

        request = MedicalHistoryRequest.builder()
                .patientId(10).doctorId(20).appointmentId(100)
                .symptoms("Fever").diagnosis("Flu").notes("Rest")
                .dateOfVisit(LocalDate.now()).build();
    }

    @AfterEach
    void clear() { SecurityContextHolder.clearContext(); }

    @Test
    void createHistory_persists() {
        when(historyRepository.save(any(MedicalHistory.class))).thenReturn(existing);
        MedicalHistoryResponse resp = historyService.createHistory(request);
        assertThat(resp.getHistoryId()).isEqualTo(1);
    }

    @Test
    void getHistoryById_returnsResponse() {
        when(historyRepository.findById(1)).thenReturn(Optional.of(existing));
        MedicalHistoryResponse resp = historyService.getHistoryById(1);
        assertThat(resp.getSymptoms()).isEqualTo("Fever");
    }

    @Test
    void getHistoryById_throwsWhenMissing() {
        when(historyRepository.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> historyService.getHistoryById(99))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateHistory_updatesFields() {
        when(historyRepository.findById(1)).thenReturn(Optional.of(existing));
        when(historyRepository.save(any(MedicalHistory.class))).thenReturn(existing);

        request.setDiagnosis("Updated");
        historyService.updateHistory(1, request);

        verify(historyRepository, times(1)).save(any(MedicalHistory.class));
    }
}
