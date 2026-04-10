package io.behavioral.mvp.domain;

import io.behavioral.mvp.config.Config;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class Baseline {

    public String baselineKey;
    public double mean;
    public double p75;
    public double p90;

    public Instant timestamp = Instant.now();
    public List<Double> samples;
    private boolean learningSuspended = false;
    public ZoneModel zoneModel;
    private String calibrationVersion;

    public static int MIN_SAMPLES_TO_CLASSIFY = new Config().getMinSamplesForClassification();

    public RarityZone classify(double value) {
        if (samples == null) {
            samples = new ArrayList<>();
        }

        if (samples.size() < MIN_SAMPLES_TO_CLASSIFY) {
            return RarityZone.UNKNOWN;
        }

        if (zoneModel == null) {
            zoneModel = deriveZones(samples.stream().sorted().toList());
        }

        RarityZone zone = zoneModel.classify(value);

        if (zone == RarityZone.NORMAL) {
            learningSuspended = false;
        }

        return zone;
    }

    /**
     * Derives behavioral rarity zones from observed historical samples.
     *
     * This method does NOT use fixed thresholds.
     * Instead, it infers natural regime boundaries from the shape of the distribution.
     *
     * The goal is to identify:
     * - a stable region (NORMAL behavior)
     * - a transition region (UNCOMMON / tension)
     * - a tail region (RARE / potential rupture)
     *
     * Zones are derived once during calibration and then frozen.
     */
    public ZoneModel deriveZones(List<Double> sortedSamples) {

        // --- Step 1: Compute key distribution landmarks ---
        // These percentiles are NOT thresholds.
        // They are reference points to understand distribution shape.
        double p50 = percentile(sortedSamples, 50); // median → center of stability
        double p75 = percentile(sortedSamples, 75); // upper body boundary
        double p90 = percentile(sortedSamples, 90); // tail entrance

        // --- Step 2: Measure distribution geometry ---
        // Interquartile range: measures dispersion of the stable body
        double iqr = p75 - p50;

        // Tail spread: measures how fast values escalate in the tail
        double tail = p90 - p75;

        // --- Step 3: Infer regime boundaries ---
        // Normal zone ends slightly beyond the stable body.
        // The multiplier absorbs natural variance without overreacting.
        double normalUpper = p50 + (iqr * 1.5);

        // Uncommon zone extends into the tail,
        // but stops before extreme values dominate.
        double uncommonUpper = p75 + (tail * 1.2);

        ZoneModel model = new ZoneModel();
        model.normalUpperBound = normalUpper;
        model.uncommonUpperBound = uncommonUpper;

        return model;
    }


    public void addSample(double value) {
        if (samples == null) samples = new ArrayList<>();
        if (!learningSuspended) {
            samples.add(value);
        }
    }

    public void suspendLearning() {
        this.learningSuspended = true;
    }

    private double percentile(List<Double> data, int p) {
        if(data.isEmpty()) return 0;
        int index = (int) Math.ceil(p / 100.0 * data.size()) - 1;
        return data.get(Math.max(index, 0));
    }
}

