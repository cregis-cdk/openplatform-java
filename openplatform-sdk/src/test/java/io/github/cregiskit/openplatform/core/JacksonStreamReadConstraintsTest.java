package io.github.cregiskit.openplatform.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Guards the Jackson floor this SDK ships against.
 *
 * The SDK parses untrusted JSON (HTTP responses, callbacks) with a plain
 * {@link ObjectMapper}. The default {@link StreamReadConstraints} cap number
 * length so a hostile payload cannot make the parser allocate unbounded
 * memory (CVE-2026-18401, jackson-core &lt; 2.21.1). Upgrading the version is
 * pointless if someone later loosens the constraints or swaps in a factory
 * without them, so pin the behaviour here.
 */
class JacksonStreamReadConstraintsTest {

    private static final int DEFAULT_MAX_NUMBER_LENGTH = 1000;

    @Test
    @DisplayName("default ObjectMapper caps the number length (CVE-2026-18401)")
    void defaultMapperRejectsOverlongNumber() {
        StreamReadConstraints constraints = new ObjectMapper().getFactory()
                .streamReadConstraints();
        assertEquals(DEFAULT_MAX_NUMBER_LENGTH, constraints.getMaxNumberLength());

        String overlongNumber = "1".repeat(DEFAULT_MAX_NUMBER_LENGTH + 1);
        ObjectMapper mapper = new ObjectMapper();
        assertThrows(JsonProcessingException.class, () -> mapper.readTree(overlongNumber));
    }

    @Test
    @DisplayName("numbers within the cap still parse")
    void numberWithinCapParses() throws Exception {
        String number = "1".repeat(DEFAULT_MAX_NUMBER_LENGTH);
        assertEquals(number, new ObjectMapper().readTree(number).asText());
    }
}
