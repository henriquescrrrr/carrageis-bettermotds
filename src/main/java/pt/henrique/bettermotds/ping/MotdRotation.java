package pt.henrique.bettermotds.ping;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

public final class MotdRotation {

    public enum Mode {
        RANDOM,
        SEQUENTIAL,
        PER_DAY
    }

    // pick() runs on the async server-list-ping thread and may be called from
    // several ping threads concurrently, so the sequential counter must be atomic.
    private final AtomicInteger index = new AtomicInteger();

    public MotdEntry pick(List<MotdEntry> motds, Mode mode) {
        if (motds == null || motds.isEmpty()) return new MotdEntry("", "");
        mode = Objects.requireNonNullElse(mode, Mode.RANDOM);

        return switch (mode) {
            case SEQUENTIAL -> motds.get(Math.floorMod(index.getAndIncrement(), motds.size()));
            case PER_DAY -> {
                long epochDay = LocalDate.now().toEpochDay();
                int idx = (int) Math.floorMod(epochDay, motds.size());
                yield motds.get(idx);
            }
            case RANDOM -> motds.get(ThreadLocalRandom.current().nextInt(motds.size()));
        };
    }
}

