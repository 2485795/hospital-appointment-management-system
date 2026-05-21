package com.cts.hams.dss.service;

import com.cts.hams.dss.exception.SlotAlreadyExistsException;
import com.cts.hams.dss.exception.SlotNotFoundException;
import com.cts.hams.dss.model.Slot;
import com.cts.hams.dss.model.SlotStatus;
import com.cts.hams.dss.repository.SlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SlotServiceImplTest {

    @Mock private SlotRepository slotRepository;
    @InjectMocks private SlotServiceImpl slotService;

    private Slot availableSlot;
    private Slot bookedSlot;

    @BeforeEach
    void setUp() {
        availableSlot = Slot.builder()
                .slotId(1L).doctorId(10L)
                .slotDate(LocalDate.now().plusDays(1))
                .startTime(LocalTime.of(10, 0))
                .status(SlotStatus.AVAILABLE).build();

        bookedSlot = Slot.builder()
                .slotId(2L).doctorId(10L)
                .slotDate(LocalDate.now().plusDays(1))
                .startTime(LocalTime.of(11, 0))
                .status(SlotStatus.BOOKED).build();
    }

    @Test
    void createSlot_persistsNewSlot() {
        when(slotRepository.existsByDoctorIdAndSlotDateAndStartTime(any(), any(), any()))
                .thenReturn(false);
        when(slotRepository.save(any(Slot.class))).thenReturn(availableSlot);

        Slot result = slotService.createSlot(10L, availableSlot.getSlotDate(), availableSlot.getStartTime());

        assertThat(result.getSlotId()).isEqualTo(1L);
        verify(slotRepository).save(any(Slot.class));
    }

    @Test
    void createSlot_duplicateThrows() {
        when(slotRepository.existsByDoctorIdAndSlotDateAndStartTime(any(), any(), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> slotService.createSlot(10L, availableSlot.getSlotDate(), availableSlot.getStartTime()))
                .isInstanceOf(SlotAlreadyExistsException.class);
        verify(slotRepository, never()).save(any(Slot.class));
    }

    @Test
    void isSlotAvailable_trueForFutureAvailable() {
        when(slotRepository.findById(1L)).thenReturn(Optional.of(availableSlot));
        assertThat(slotService.isSlotAvailable(1L)).isTrue();
    }

    @Test
    void isSlotAvailable_falseForBooked() {
        when(slotRepository.findById(2L)).thenReturn(Optional.of(bookedSlot));
        assertThat(slotService.isSlotAvailable(2L)).isFalse();
    }

    @Test
    void isSlotAvailable_throwsWhenMissing() {
        when(slotRepository.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> slotService.isSlotAvailable(999L))
                .isInstanceOf(SlotNotFoundException.class);
    }
}
