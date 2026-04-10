package io.behavioral.mvp;

import io.behavioral.mvp.domain.PersistenceWindow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

public class PersistenceWindowTest {

    @BeforeEach
    void setup() {
        PersistenceWindow.DURATION_FOR_CONSIDERING_IT_DEGRADED = 15;
        PersistenceWindow.OCCURRENCES_FOR_CONSIDERING_IT_DEGRADED = 5;
    }

    @Test
    void shouldStartEmpty() {
        PersistenceWindow window = new PersistenceWindow();

        assertThat(window.count()).isEqualTo(0);
        assertThat(window.durationMinutes()).isEqualTo(0);
        assertThat(window.isSustained()).isFalse();
    }

    @Test
    void shouldAccumulateOccurrencesAndDuration() {
        PersistenceWindow window = new PersistenceWindow();

        Instant t0 = Instant.parse("2026-01-01T10:00:00Z");
        Instant t1 = t0.plusSeconds(60 * 10); // +10 min
        Instant t2 = t0.plusSeconds(60 * 20); // +20 min

        window.record(t0);
        window.record(t1);
        window.record(t2);

        assertThat(window.count()).isEqualTo(3);
        assertThat(window.durationMinutes()).isEqualTo(20);
    }

    @Test
    void shouldNotBeSustainedIfCountIsInsufficient() {
        PersistenceWindow window = new PersistenceWindow();

        Instant start = Instant.parse("2026-01-01T10:00:00Z");

        for (int i = 0; i < 4; i++) {
            window.record(start.plusSeconds(i * 60 * 5)); // a cada 5 min
        }

        assertThat(window.count()).isEqualTo(4);
        assertThat(window.durationMinutes()).isGreaterThanOrEqualTo(15);
        assertThat(window.isSustained()).isFalse();
    }

    @Test
    void shouldNotBeSustainedIfDurationIsTooShort() {
        PersistenceWindow window = new PersistenceWindow();

        Instant start = Instant.parse("2026-01-01T10:00:00Z");

        for (int i = 0; i < 5; i++) {
            window.record(start.plusSeconds(i * 60 * 2)); // a cada 2 min
        }

        assertThat(window.count()).isEqualTo(5);
        assertThat(window.durationMinutes()).isLessThan(15);
        assertThat(window.isSustained()).isFalse();
    }

    @Test
    void shouldBeSustainedWhenCountAndDurationAreSatisfied() {
        PersistenceWindow window = new PersistenceWindow();

        Instant start = Instant.parse("2026-01-01T10:00:00Z");

        for (int i = 0; i < 5; i++) {
            window.record(start.plusSeconds(i * 60 * 4)); // 0, 4, 8, 12, 16 min
        }

        assertThat(window.count()).isEqualTo(5);
        assertThat(window.durationMinutes()).isGreaterThanOrEqualTo(15);
        assertThat(window.isSustained()).isTrue();
    }

    @Test
    void shouldResetWindow() {
        PersistenceWindow window = new PersistenceWindow();

        window.record(Instant.now());
        window.record(Instant.now().plusSeconds(60));

        window.reset();

        assertThat(window.count()).isEqualTo(0);
        assertThat(window.durationMinutes()).isEqualTo(0);
        assertThat(window.isSustained()).isFalse();
    }
}
