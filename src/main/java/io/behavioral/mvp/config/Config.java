package io.behavioral.mvp.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Config {

    @Value("${baseline.min-samples-to-classify:30}")
    private int minSamples;

    @Value("${baseline.degradation.count-samples:5")
    private int countSamples;

    @Value("${baseline.degradation.duration:15")
    private int duration;

    public int getMinSamplesForClassification() {
        return minSamples;
    }

    public int getCountSamples() {
        return countSamples;
    }

    public int getDuration() {
        return duration;
    }
}
