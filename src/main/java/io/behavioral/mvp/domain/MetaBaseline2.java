package io.behavioral.mvp.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class MetaBaseline2 {

    public String baselineKey;

    // Métricas derivadas
    public double persistenceRatio;   // [0.0 – 1.0]
    public double drift;              // deslocamento estrutural
    public double volatility;         // variação natural do fluxo
    public double anomalyPressure;    // drift / volatility (ajustado por maturidade)

    public Classification classification;
    public Instant since;
    public long durationMinutes;

    public enum Classification {
        NORMAL,
        TRANSIENT_INSTABILITY,
        SILENT_DEGRADATION,
        PERSISTENT_DEGRADATION
    }

    // ---- parâmetros conceituais (não hardcoded por fluxo) ----
    private static final int MIN_REGIMES_TO_JUDGE = 5;
    private static final double EPSILON = 1e-6;

    public static MetaBaseline2 classify(String key, List<Baseline> history) {

        MetaBaseline2 state = new MetaBaseline2();
        state.baselineKey = key;

        // Proteção semântica: fluxo imaturo
        if (history.size() < MIN_REGIMES_TO_JUDGE) {
            state.classification = Classification.NORMAL;
            state.persistenceRatio = 0;
            state.anomalyPressure = 0;
            return state;
        }

        int instabilityCount = 0;
        int transitions = history.size() - 1;

        List<Double> p90Series = new ArrayList<>();

        for (Baseline baseline : history) {
            p90Series.add(baseline.p90);
        }

        // 1️⃣ Persistência relativa entre regimes
        for (int i = 1; i < history.size(); i++) {
            Baseline previous = history.get(i - 1);
            Baseline current = history.get(i);

            RarityZone projected =
                    previous.zoneModel.classify(current.mean);

            if (projected == RarityZone.UNCOMMON || projected == RarityZone.RARE) {
                instabilityCount++;
            }
        }

        state.persistenceRatio =
                instabilityCount / (double) transitions;

        // 2️⃣ Drift estrutural (primeiro → último regime)
        state.drift =
                p90Series.get(p90Series.size() - 1)
                        - p90Series.get(0);

        // 3️⃣ Volatilidade natural do fluxo
        state.volatility =
                standardDeviation(deltas(p90Series));

        // 4️⃣ Pressão anômala (com proteção numérica)
        state.anomalyPressure =
                state.drift / (state.volatility + EPSILON);

        // 5️⃣ Maturidade progressiva
        double maturity =
                Math.min(1.0, history.size() / (double) MIN_REGIMES_TO_JUDGE);

        state.anomalyPressure *= maturity;

        // 6️⃣ Classificação adaptativa
        if (state.anomalyPressure > 3.0 && state.persistenceRatio > 0.6) {
            state.classification = Classification.PERSISTENT_DEGRADATION;
        }
        else if (state.anomalyPressure > 2.0) {
            state.classification = Classification.SILENT_DEGRADATION;
        }
        else if (state.persistenceRatio > 0.2) {
            state.classification = Classification.TRANSIENT_INSTABILITY;
        }
        else {
            state.classification = Classification.NORMAL;
        }

        return state;
    }

    public boolean isDegraded() {
        return classification == Classification.SILENT_DEGRADATION
                || classification == Classification.PERSISTENT_DEGRADATION;
    }

    // ---------- helpers estatísticos ----------

    private static List<Double> deltas(List<Double> values) {
        List<Double> deltas = new ArrayList<>();
        for (int i = 1; i < values.size(); i++) {
            deltas.add(values.get(i) - values.get(i - 1));
        }
        return deltas;
    }

    private static double standardDeviation(List<Double> values) {
        if (values.isEmpty()) return 0;

        double mean =
                values.stream()
                        .mapToDouble(v -> v)
                        .average()
                        .orElse(0);

        double variance =
                values.stream()
                        .mapToDouble(v -> Math.pow(v - mean, 2))
                        .average()
                        .orElse(0);

        return Math.sqrt(variance);
    }
}
