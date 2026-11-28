package com.r1tokk.backend.config;

import com.r1tokk.backend.services.IndexManagementService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IndexInitializerTest {

    @Mock
    private IndexManagementService indexManagementService;

    @Test
    void runEnsuresIndexesWhenEnabled() {
        IndexInitializer initializer = new IndexInitializer(indexManagementService);
        ReflectionTestUtils.setField(initializer, "initOnStartup", true);

        initializer.run(new DefaultApplicationArguments());

        verify(indexManagementService).ensureAllIndexesExist();
    }

    @Test
    void runSkipsEnsureWhenDisabled() {
        IndexInitializer initializer = new IndexInitializer(indexManagementService);
        ReflectionTestUtils.setField(initializer, "initOnStartup", false);

        initializer.run(new DefaultApplicationArguments());

        verifyNoInteractions(indexManagementService);
    }
}
