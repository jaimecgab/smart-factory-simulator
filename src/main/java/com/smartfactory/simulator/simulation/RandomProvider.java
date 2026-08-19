package com.smartfactory.simulator.simulation;

public interface RandomProvider {
    boolean chance(double probability);

    int nextInt(int bound);
}
