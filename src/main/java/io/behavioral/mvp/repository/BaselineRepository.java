package io.behavioral.mvp.repository;

import io.behavioral.mvp.domain.Baseline;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

public class BaselineRepository {

    public final Map<String, Map<LocalDate, Baseline>> store = new HashMap<>();

    public Baseline getOrCreate(String key, Instant timestamp) {
        LocalDate day = timestamp.atZone(ZoneOffset.UTC).toLocalDate();

        store.putIfAbsent(key, new HashMap<>());

        return store.get(key).computeIfAbsent(day, d -> {
            Baseline b = new Baseline();
            b.baselineKey = key;
            b.timestamp = timestamp;
            return b;
        });
    }

    public List<Baseline> lastDays(String key, int days) {
        Map<LocalDate, Baseline> baselines =
                store.getOrDefault(key, Map.of());

        return baselines.values()
                .stream()
                .sorted(Comparator.comparing(b -> b.timestamp))
                .skip(Math.max(0, baselines.size() - days))
                .toList();
    }

}

