package pt.henrique.bettermotds.ping;

import org.bukkit.Bukkit;

import java.util.concurrent.ThreadLocalRandom;

public final class CountRule {

    public enum Mode {
        REAL,
        STATIC,
        RANDOM,
        OFFSET
    }

    private final Mode mode;
    private final int value;
    private final int min;
    private final int max;

    public CountRule(Mode mode, int value, int min, int max) {
        this.mode = mode;
        this.value = value;
        this.min = min;
        this.max = max;
    }

    public int resolveOnline() {
        int real = Bukkit.getOnlinePlayers().size();
        return resolve(real);
    }

    public int resolveMax() {
        int real = Bukkit.getMaxPlayers();
        return resolve(real);
    }

    private int resolve(int real) {
        return switch (mode) {
            case REAL -> real;
            case STATIC -> value;
            case RANDOM -> {
                int a = Math.min(min, max);
                int b = Math.max(min, max);
                // Compute the (exclusive) bound as a long so b == Integer.MAX_VALUE doesn't
                // overflow to a negative int -> nextInt(origin, bound) would throw on the
                // unauthenticated ping thread. nextLong(a, b+1) keeps the range inclusive.
                yield (int) ThreadLocalRandom.current().nextLong(a, (long) b + 1L);
            }
            case OFFSET -> real + value;
        };
    }
}

