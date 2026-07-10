package com.interviewcoach.seed;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeedTextTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void passesThroughPlainStrings() throws Exception {
        assertThat(SeedText.joined(mapper.readTree("\"hello\""))).isEqualTo("hello");
    }

    @Test
    void joinsArraysWithNewlines() throws Exception {
        assertThat(SeedText.joined(mapper.readTree("[\"line one\", \"\", \"line three\"]")))
                .isEqualTo("line one\n\nline three");
    }

    @Test
    void returnsNullForNullNode() throws Exception {
        assertThat(SeedText.joined(null)).isNull();
        assertThat(SeedText.joined(mapper.readTree("null"))).isNull();
    }

    @Test
    void rejectsUnexpectedTypes() throws Exception {
        assertThatThrownBy(() -> SeedText.joined(mapper.readTree("42")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
