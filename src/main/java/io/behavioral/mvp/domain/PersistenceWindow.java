package io.behavioral.mvp.domain;

import io.behavioral.mvp.config.Config;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

public class PersistenceWindow {

    private final Deque<Instant> occurrences = new ArrayDeque<>();

    public static int OCCURRENCES_FOR_CONSIDERING_IT_DEGRADED = new Config().getCountSamples();
    public static int DURATION_FOR_CONSIDERING_IT_DEGRADED = new Config().getDuration();

    public void record(Instant timestamp) {
        occurrences.addLast(timestamp);
    }

    public long durationMinutes() {
        if (occurrences.isEmpty()) return 0;
        return Duration.between(
                occurrences.getFirst(),
                occurrences.getLast()
        ).toMinutes();
    }

    public int count() {
        return occurrences.size();
    }

    public boolean isSustained() {
        return count() >= OCCURRENCES_FOR_CONSIDERING_IT_DEGRADED &&
                durationMinutes() >= DURATION_FOR_CONSIDERING_IT_DEGRADED;
    }

    public void reset() {
        occurrences.clear();
    }
}

