package com.cts.hams.dss.config;

import com.cts.hams.dss.model.Slot;
import com.cts.hams.dss.model.SlotStatus;
import com.cts.hams.dss.repository.SlotRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

/**
 * On every startup, ensures that every distinct doctor_id already present
 * in the slots table has at least a handful of bookable AVAILABLE slots
 * spread across the next 7 days. Solves the "I just restarted and there
 * are no future slots to book" problem during demos / testing.
 *
 * Disable with: bootstrap.slots.enabled=false
 */
@Slf4j
@Configuration
public class DemoSlotBootstrap {

    @Value("${bootstrap.slots.enabled:true}")
    private boolean enabled;

    /** Times added per day for each doctor that needs replenishment. */
    private static final List<LocalTime> TIMES = List.of(
            LocalTime.of(10, 0),
            LocalTime.of(10, 30),
            LocalTime.of(11, 0),
            LocalTime.of(15, 0),
            LocalTime.of(15, 30)
    );

    @Bean
    public CommandLineRunner seedSlots(SlotRepository repo) {
        return args -> {
            if (!enabled) { log.info("Slot bootstrap disabled."); return; }

            List<Slot> all = repo.findAll();
            // Distinct doctor_ids that have ever had a slot
            Set<Long> doctorIds = new TreeSet<>();
            for (Slot s : all) if (s.getDoctorId() != null) doctorIds.add(s.getDoctorId());

            // If nobody has ever created slots, seed for a default doctor_id=1
            if (doctorIds.isEmpty()) doctorIds.add(1L);

            int created = 0;
            LocalDate today = LocalDate.now();

            for (Long docId : doctorIds) {
                // Count how many AVAILABLE future-dated slots this doctor already has
                long futureAvailable = all.stream()
                        .filter(s -> docId.equals(s.getDoctorId()))
                        .filter(s -> s.getStatus() == SlotStatus.AVAILABLE)
                        .filter(s -> s.getSlotDate() != null
                                  && !s.getSlotDate().isBefore(today))
                        .count();
                if (futureAvailable >= TIMES.size()) {
                    log.info("Doctor {} already has {} future slots, skipping bootstrap.",
                            docId, futureAvailable);
                    continue;
                }

                // Top up: tomorrow + next 6 days, the canonical times
                for (int day = 1; day <= 7; day++) {
                    LocalDate date = today.plusDays(day);
                    for (LocalTime t : TIMES) {
                        boolean exists = repo
                                .existsByDoctorIdAndSlotDateAndStartTime(docId, date, t);
                        if (exists) continue;
                        Slot s = Slot.builder()
                                .doctorId(docId)
                                .slotDate(date)
                                .startTime(t)
                                .status(SlotStatus.AVAILABLE)
                                .build();
                        repo.save(s);
                        created++;
                    }
                }
            }
            if (created > 0) {
                log.warn("=========================================================");
                log.warn(" Demo slots seeded: {} new bookable slot(s) across {} doctor(s)",
                        created, doctorIds.size());
                log.warn(" Patients can now book without waiting for a doctor to schedule.");
                log.warn(" Disable with: bootstrap.slots.enabled=false");
                log.warn("=========================================================");
            } else {
                log.info("Slot bootstrap: every doctor already has enough future slots.");
            }
        };
    }
}
