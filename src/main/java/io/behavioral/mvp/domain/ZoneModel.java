package io.behavioral.mvp.domain;

public class ZoneModel {
    public double normalUpperBound;
    public double uncommonUpperBound;

    public RarityZone classify(double value) {
        if (value <= normalUpperBound) return RarityZone.NORMAL;
        if (value <= uncommonUpperBound) return RarityZone.UNCOMMON;
        return RarityZone.RARE;
    }
}

