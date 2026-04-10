package io.behavioral.mvp.domain;

import java.time.Instant;
import java.util.List;

public class MetaBaseline {

    public String baselineKey;
    public int persistence;
    public double drift;
    public Classification classification;
    public Instant since;
    public long durationMinutes;

    public enum Classification {
        NORMAL,
        TRANSIENT_INSTABILITY,
        SILENT_DEGRADATION,
        PERSISTENT_DEGRADATION
    }

    public MetaBaseline(String baselineKey, int persistence, double drift, Classification classification, Instant since, long durationMinutes) {
        this.baselineKey = baselineKey;
        this.persistence = persistence;
        this.drift = drift;
        this.classification = classification;
        this.since = since;
        this.durationMinutes = durationMinutes;
    }

    public MetaBaseline() {
    }

    public static MetaBaseline classify(String key, List<Baseline> history) {

        MetaBaseline state = new MetaBaseline();
        state.baselineKey = key;

        if (history.size() < 2) {
            state.classification = Classification.NORMAL;
            return state;
        }

        int instabilityCount = 0;

        for (int i = 1; i < history.size(); i++) {
            Baseline previous = history.get(i - 1);
            Baseline current = history.get(i);

            // projeta o comportamento atual no regime anterior
            RarityZone projected =
                    previous.zoneModel.classify(current.mean);

            if (projected == RarityZone.UNCOMMON || projected == RarityZone.RARE) {
                instabilityCount++;
            }
        }

        state.persistence = instabilityCount;

        if (instabilityCount >= 5) {
            state.classification = Classification.PERSISTENT_DEGRADATION;
        } else if (instabilityCount >= 3) {
            state.classification = Classification.SILENT_DEGRADATION;
        } else if (instabilityCount > 0) {
            state.classification = Classification.TRANSIENT_INSTABILITY;
        } else {
            state.classification = Classification.NORMAL;
        }

        return state;
    }

    public boolean isDegraded() {
        return !List.of(Classification.NORMAL, Classification.TRANSIENT_INSTABILITY).contains(this.classification);
    }
}

