package it.jpokebattle.testutil;

import java.util.random.RandomGenerator;

/**
 * Predictable "random" generator for tests: {@code nextDouble()} always returns the same value and the
 * integer methods always return the minimum. With the default value 0.5, moves with accuracy 100 always
 * hit, there are no critical hits and IVs are 0.
 */
public class FixedRandom implements RandomGenerator {

    private final double value;

    public FixedRandom() {
        this(0.5);
    }

    public FixedRandom(double value) {
        this.value = value;
    }

    @Override
    public long nextLong() {
        return 0;
    }

    @Override
    public double nextDouble() {
        return value;
    }

    @Override
    public boolean nextBoolean() {
        return true;
    }

    @Override
    public int nextInt(int bound) {
        return 0;
    }

    @Override
    public int nextInt(int origin, int bound) {
        return origin;
    }
}
