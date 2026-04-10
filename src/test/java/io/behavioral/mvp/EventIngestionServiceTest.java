package io.behavioral.mvp;

import io.behavioral.mvp.domain.*;
import io.behavioral.mvp.service.EventIngestionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class EventIngestionServiceTest {

    private final EventIngestionService service = new EventIngestionService();

    @BeforeEach
    void setup() {
        Baseline.MIN_SAMPLES_TO_CLASSIFY = 3;
        PersistenceWindow.OCCURRENCES_FOR_CONSIDERING_IT_DEGRADED = 5;
        PersistenceWindow.DURATION_FOR_CONSIDERING_IT_DEGRADED = 15;
    }

    @Test
    void shouldCreateBaselineOnFirstEvents() {
        BehavioralEvent event = new BehavioralEvent(
                "checkout",          // workflow
                "order",             // subject
                "latency",           // metric
                "v1",                // version
                120,                 // value
                Instant.now(),       // timestamp
                0.0                  // cost
        );

        service.ingest(event);
        service.ingest(event);
        service.ingest(event);

        Optional<MetaBaseline2> state =
                service.currentState("checkout", "latency", "v1");

        assertThat(state).isEmpty();
    }

    @Test
    void shouldAdaptToNewNormalWithoutCreatingMetaBaseline() {
        Instant dayStart = Instant.parse("2026-01-01T00:00:00Z");
        BehavioralEvent normal = event("checkout", 100, dayStart);
        Instant t = dayStart.plusSeconds(60 * 5);

        // baseline saudável
        repeat(10, () -> service.ingest(normal));

        service.ingest(event("checkout", 140, t));
        service.ingest(event("checkout", 145, t));
        service.ingest(event("checkout", 150, t));

        assertThat(service.currentStates).isEmpty();
    }

    @Test
    void shouldDetectPersistenceVariationWithinSameDay() {
        // given
        Instant dayStart = Instant.parse("2026-01-01T00:00:00Z");
        Instant t = dayStart.plusSeconds(60 * 5);

        BehavioralEvent normal =
                event("checkout", 100, dayStart);

        // baseline saudável
        repeat(10, () -> service.ingest(normal));

        // when — degradação no mesmo dia
        service.ingest(event("checkout", 120, t));
        service.ingest(event("checkout", 125, t));
        service.ingest(event("checkout", 150, t));
        service.ingest(event("checkout", 130, t));

        // then
        var key = "checkout:latency:v1";

        assertThat(service.persistence)
                .containsKey(key);

        assertThat(service.persistence.get(key).count())
                .isEqualTo(4);

        // estado global NÃO deve existir
        assertThat(service.currentState("checkout", "latency", "v1"))
                .isEmpty();
    }

    @Test
    void shouldCloseInstabilityWindowWhenBehaviorReturnsToBaseline() {
        // given
        Instant dayStart = Instant.parse("2026-01-02T00:00:00Z");

        BehavioralEvent normal =
                event("checkout", 100, dayStart);

        repeat(10, () -> service.ingest(normal));

        // janela de instabilidade
        service.ingest(event("checkout", 130, dayStart.plusSeconds(60)));
        service.ingest(event("checkout", 140, dayStart.plusSeconds(120)));
        service.ingest(event("checkout", 150, dayStart.plusSeconds(180)));

        // retorno ao comportamento normal
        service.ingest(event("checkout", 98, dayStart.plusSeconds(240)));

        // then
        var key = "checkout:latency:v1";

        // A instabilidade passou, o sistema está OK e somente uma outra instabilidade será contabilizada
        assertThat(service.persistence.get(key).count())
                .isEqualTo(0);
    }

    @Test
    void shouldDetectTwoDistinctInstabilityWindowsInSameDay() {
        // given
        Instant dayStart = Instant.parse("2026-01-04T00:00:00Z");

        BehavioralEvent normal =
                event("checkout", 100, dayStart);

        repeat(10, () -> service.ingest(normal));

        // primeira janela
        service.ingest(event("checkout", 130, dayStart.plusSeconds(60)));
        service.ingest(event("checkout", 135, dayStart.plusSeconds(120)));

        // recuperação
        repeat(5, () ->
                service.ingest(event("checkout", 100, dayStart.plusSeconds(180)))
        );

        // segunda janela
        service.ingest(event("checkout", 140, dayStart.plus(1, ChronoUnit.DAYS)));
        service.ingest(event("checkout", 150, dayStart.plusSeconds(60)));
        service.ingest(event("checkout", 160, dayStart.plusSeconds(60)));

        // then
        var key = "checkout:latency:v1";

        // Com um novo dia o normal passou a ser 140 e depois houve degradação nesse dia
        assertThat(service.persistence.get(key).count())
                .isEqualTo(2);

        // dois dias de observação
        assertThat(service.repository.store.get(key).size())
                .isEqualTo(2);

        // total de eventos
        assertThat(service.repository.store.get(key).get(LocalDate.parse("2026-01-05")).samples.size())
                .isEqualTo(1);

        assertThat(service.repository.store.get(key).get(LocalDate.parse("2026-01-04")).samples.size())
                .isEqualTo(19);

        assertThat(service.currentStates.containsKey(key)).isFalse();
    }

    @Test
    void shouldIgnoreIsolatedOutlier() {
        Instant t0 = Instant.parse("2026-01-06T00:00:00Z");

        repeat(10, () ->
                service.ingest(event("checkout", 100, t0))
        );

        // spike isolado
        service.ingest(event("checkout", 500, t0.plusSeconds(60)));

        var key = "checkout:latency:v1";

        assertFalse(service.persistence.get(key).isSustained());

        assertThat(service.currentState("checkout", "latency", "v1"))
                .isEmpty();
    }

    @Test
    void shouldNotOpenWindowForOscillatingBehavior() {
        Instant t0 = Instant.parse("2026-01-07T00:00:00Z");

        repeat(10, () ->
                service.ingest(event("checkout", 100, t0))
        );

        service.ingest(event("checkout", 130, t0.plusSeconds(60)));
        service.ingest(event("checkout", 95,  t0.plusSeconds(120)));
        service.ingest(event("checkout", 135, t0.plusSeconds(180)));
        service.ingest(event("checkout", 98,  t0.plusSeconds(240)));

        var key = "checkout:latency:v1";

        assertFalse(service.persistence.get(key).isSustained());
    }

    @Test
    void shouldResetInstabilityWindowAcrossDays() {
        Instant day1 = Instant.parse("2026-01-08T23:59:00Z");
        Instant day2 = day1.plus(2, ChronoUnit.MINUTES);

        repeat(10, () ->
                service.ingest(event("checkout", 100, day1))
        );

        service.ingest(event("checkout", 130, day1.plusSeconds(30)));
        service.ingest(event("checkout", 140, day1.plusSeconds(60)));

        // vira o dia
        service.ingest(event("checkout", 135, day2));

        var key = "checkout:latency:v1";

        assertThat(service.persistence.get(key).count())
                .isEqualTo(0);
    }

    private BehavioralEvent event(String workflow, double value, Instant time) {
        return new BehavioralEvent(
                workflow,
                "order",
                "latency",
                "v1",
                value,
                time,
                0.0
        );
    }

    private void repeat(int times, Runnable action) {
        for (int i = 0; i < times; i++) {
            action.run();
        }
    }


}
