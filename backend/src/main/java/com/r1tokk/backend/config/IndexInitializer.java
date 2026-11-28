package com.r1tokk.backend.config;

import com.r1tokk.backend.services.IndexManagementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class IndexInitializer implements ApplicationRunner {

    private final IndexManagementService indexManagementService;

    @Value("${benchmark.indexes.init-on-startup:true}")
    private boolean initOnStartup;

    @Override
    public void run(ApplicationArguments args) {
        if (!initOnStartup) {
            log.info("Startup index initialization is disabled.");
            return;
        }
        log.info("Verifying default database indexes...");
        indexManagementService.ensureAllIndexesExist();
        log.info("Default database indexes are ready.");
    }
}