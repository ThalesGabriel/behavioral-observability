package io.behavioral.mvp;

import io.behavioral.mvp.domain.Baseline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class  BaselineTest {

    @BeforeEach
    void setup() {
        Baseline.MIN_SAMPLES_TO_CLASSIFY = 3;
    }

    @Test
    void shouldUpdateMeanAndPercentilesWhenAddingSamples() {
        Baseline baseline = new Baseline();
        baseline.baselineKey = "workflow:metric:v1";

        baseline.addSample(10);
        baseline.addSample(20);
        baseline.addSample(30);
        baseline.addSample(30);
        baseline.addSample(25);
        baseline.addSample(40);
        baseline.addSample(50);

        baseline.classify(40);

        assertThat(baseline.mean).isEqualTo(29.285714285714285);
        assertThat(baseline.p75).isEqualTo(40.0);
        assertThat(baseline.p90).isEqualTo(50.0);
    }

    @Test
    void shouldNotLearnWhenLearningIsSuspended() {
        Baseline baseline = new Baseline();
        baseline.addSample(10);
        baseline.addSample(20);
        baseline.addSample(30);

        baseline.classify(10);

        baseline.suspendLearning();
        baseline.classify(1000);

        assertThat(baseline.mean).isEqualTo(17.5);
    }
}

