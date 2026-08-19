package com.smartfactory.simulator.simulation;

import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

@Component
public class ThreadLocalRandomProvider implements RandomProvider {

    @Override
    public boolean chance(double probability) {
        return ThreadLocalRandom.current().nextDouble() < probability;
    }

    @Override
    public int nextInt(int bound) {
        return ThreadLocalRandom.current().nextInt(bound);
    }
}
