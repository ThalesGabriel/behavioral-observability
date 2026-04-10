package io.behavioral.mvp.domain;

import java.time.Instant;

public record BehavioralEvent(
        String workflow,
        String subject,
        String metric,
        String version,
        double value,
        Instant timestamp,
        double cost
) {

    public String baselineKey() {
        return workflow + ":" + metric + ":" + version;
    }

}


