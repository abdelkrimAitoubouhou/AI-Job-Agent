package com.jobagent.jobcollection.config;

import com.jobagent.jobcollection.repository.JobSourceRepository;
import com.jobagent.jobcollection.service.JobCollectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class JobCollectionSchedulingConfig {
    private final JobSourceRepository sourceRepository;
    private final JobCollectionService collectionService;

    // Collecte toutes les 6 heures. La propriété peut être surchargée dans application.yml.
    @Scheduled(fixedDelayString = "${app.job-collection.fixed-delay-ms:21600000}",
               initialDelayString = "${app.job-collection.initial-delay-ms:60000}")
    public void collectActiveSources() {
        sourceRepository.findAllByActiveTrue().forEach(source -> {
            try { collectionService.fetchSource(source.getId()); }
            catch (Exception ignored) { /* chaque exécution est isolée */ }
        });
    }
}
