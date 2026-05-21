package com.cts.hams.pm.config;

import com.cts.hams.pm.doctorprofile.model.Specialisation;
import com.cts.hams.pm.doctorprofile.repository.SpecialisationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Seeds a sensible default set of specialisations on first boot, so the
 * doctor-create form on the admin page is usable out-of-the-box.
 *
 * Disable with seed.specialisations.enabled=false in application.properties.
 */
@Slf4j
@Configuration
public class SpecialisationBootstrap {

    private static final List<String> DEFAULTS = List.of(
            "General Medicine",
            "Cardiology",
            "Neurology",
            "Orthopedics",
            "Pediatrics",
            "Dermatology",
            "Gynecology",
            "Ophthalmology",
            "ENT",
            "Psychiatry"
    );

    @Bean
    public CommandLineRunner seedSpecialisations(SpecialisationRepository repo) {
        return args -> {
            if (repo.count() > 0) {
                log.info("Specialisations already seeded ({}), skipping bootstrap.", repo.count());
                return;
            }
            for (String name : DEFAULTS) {
                Specialisation s = new Specialisation();
                s.setName(name);
                s.setDescription(name + " department");
                repo.save(s);
            }
            log.warn("Seeded {} default specialisations.", DEFAULTS.size());
        };
    }
}
