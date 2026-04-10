package io.behavioral.mvp.service;

import io.behavioral.mvp.domain.*;
import io.behavioral.mvp.repository.BaselineRepository;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EventIngestionService {

    public BaselineRepository repository = new BaselineRepository();

    public final Map<String, PersistenceWindow> persistence = new ConcurrentHashMap<>();
    public final Map<String, MetaBaseline2> currentStates = new ConcurrentHashMap<>();

    public void ingest(BehavioralEvent event) {
        String key = event.baselineKey();

        var baselines = repository.lastDays(key, 7);
        Baseline baseline = repository.getOrCreate(event.baselineKey(), event.timestamp());
        PersistenceWindow window = persistence.computeIfAbsent(key, k -> new PersistenceWindow());

        RarityZone zone = baseline.classify(event.value());

        if (zone == RarityZone.RARE || zone == RarityZone.UNCOMMON) {
            window.record(event.timestamp());

            if (window.isSustained()) {
                baseline.suspendLearning();

                currentStates.put(key, MetaBaseline2.classify(key, baselines));
            }

        } else {
            window.reset();
        }

        baseline.addSample(event.value());
    }

    public Optional<MetaBaseline2> currentState(String workflow, String metric, String version) {
        return Optional.ofNullable(currentStates.get(workflow + ":" + metric + ":" + version));
    }
}

