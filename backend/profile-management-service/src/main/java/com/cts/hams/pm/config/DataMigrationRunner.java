package com.cts.hams.pm.config;

import com.cts.hams.pm.patientprofile.repository.PatientProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * On startup, fixes any patient_profiles rows where is_active was set to 0
 * by Hibernate's ddl-auto=update when the column was first added (no DEFAULT).
 * Safe to run repeatedly — only touches rows that were never explicitly deactivated.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataMigrationRunner implements ApplicationRunner {

    private final PatientProfileRepository patientProfileRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int fixed = patientProfileRepository.resetIsActiveForAll();
        if (fixed > 0) {
            log.info("DataMigration: set is_active=true on {} patient profile(s) that had no value.", fixed);
        }
    }
}
