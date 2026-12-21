package com.lcsk42.frameworks.starter.test;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OmegaTestStarterTest {

    interface Collaborator {
        String value();
    }

    @Test
    void providesJunitAssertJAndMockitoForConsumers() {
        Collaborator collaborator = mock(Collaborator.class);
        when(collaborator.value()).thenReturn("omega");
        assertThat(collaborator.value()).isEqualTo("omega");
    }
}
