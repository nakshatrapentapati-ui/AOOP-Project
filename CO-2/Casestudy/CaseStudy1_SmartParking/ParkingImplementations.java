import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

abstract class BaseSpotAllocator implements SpotAllocator {
    protected final List<ParkingSpot> spots;
    protected final Map<String, Allocation> occupied = new LinkedHashMap<>();
    protected final AtomicInteger sequence = new AtomicInteger(1);

    BaseSpotAllocator(List<ParkingSpot> spots) {
        this.spots = List.copyOf(spots);
        Set<String> ids = new HashSet<>();
        for (ParkingSpot s : spots)
            if (!ids.add(s.id())) throw new IllegalArgumentException("Duplicate spot ID: " + s.id());
    }

    protected boolean compatible(Vehicle v, ParkingSpot s) {
        return switch (v.type()) {
            case MOTORCYCLE -> s.type() == SpotType.TWO_WHEELER;
            case CAR -> s.type() == SpotType.COMPACT || s.type() == SpotType.LARGE;
            case ELECTRIC_CAR -> s.type() == SpotType.ELECTRIC || s.type() == SpotType.LARGE;
            case TRUCK -> s.type() == SpotType.LARGE;
        };
    }

    @Override public synchronized boolean release(String allocationId) {
        return occupied.remove(allocationId) != null;
    }

    @Override public synchronized int availableSpots() {
        return spots.size() - occupied.size();
    }

    protected synchronized Optional<Allocation> create(Vehicle v, int hours, ParkingSpot spot) {
        if (spot == null) return Optional.empty();
        String id = "A" + sequence.getAndIncrement();
        Allocation a = new Allocation(id, spot.id(), v.registration(), hours);
        occupied.put(id, a);
        return Optional.of(a);
    }
}

/** Implementation 1: first compatible free spot. */
class FirstFitAllocator extends BaseSpotAllocator {
    FirstFitAllocator(List<ParkingSpot> spots) { super(spots); }

    @Override public synchronized Optional<Allocation> allocate(Vehicle v, int hours) {
        validate(v, hours);
        Set<String> used = new HashSet<>();
        occupied.values().forEach(a -> used.add(a.spotId()));
        return create(v, hours, spots.stream()
                .filter(s -> !used.contains(s.id()))
                .filter(s -> compatible(v, s)).findFirst().orElse(null));
    }

    private void validate(Vehicle v, int hours) {
        Objects.requireNonNull(v, "vehicle");
        if (hours <= 0) throw new IllegalArgumentException("Duration must be positive");
    }
}

/** Implementation 2: prefer the smallest suitable spot type, then spot ID. */
class CompactFirstAllocator extends BaseSpotAllocator {
    CompactFirstAllocator(List<ParkingSpot> spots) { super(spots); }

    @Override public synchronized Optional<Allocation> allocate(Vehicle v, int hours) {
        Objects.requireNonNull(v, "vehicle");
        if (hours <= 0) throw new IllegalArgumentException("Duration must be positive");
        Set<String> used = new HashSet<>();
        occupied.values().forEach(a -> used.add(a.spotId()));
        Comparator<ParkingSpot> order = Comparator.comparing(ParkingSpot::id);
        return create(v, hours, spots.stream()
                .filter(s -> !used.contains(s.id()) && compatible(v, s))
                .sorted(order).findFirst().orElse(null));
    }
}

/** Implementation 3: prioritize accessible permit holders at accessible bays (large bays here). */
class AccessiblePriorityAllocator extends BaseSpotAllocator {
    AccessiblePriorityAllocator(List<ParkingSpot> spots) { super(spots); }

    @Override public synchronized Optional<Allocation> allocate(Vehicle v, int hours) {
        Objects.requireNonNull(v, "vehicle");
        if (hours <= 0) throw new IllegalArgumentException("Duration must be positive");
        Set<String> used = new HashSet<>();
        occupied.values().forEach(a -> used.add(a.spotId()));
        List<ParkingSpot> free = spots.stream()
                .filter(s -> !used.contains(s.id()) && compatible(v, s)).toList();
        ParkingSpot chosen = free.stream()
                .filter(s -> v.accessiblePermit() && s.type() == SpotType.LARGE)
                .findFirst().orElse(free.stream().findFirst().orElse(null));
        return create(v, hours, chosen);
    }
}

/** Deliberately broken: accepts invalid duration and reports a fake allocation. */
class SaboteurAllocator extends BaseSpotAllocator {
    SaboteurAllocator(List<ParkingSpot> spots) { super(spots); }

    @Override public synchronized Optional<Allocation> allocate(Vehicle v, int hours) {
        return Optional.of(new Allocation("FAKE", "NOT-A-SPOT", v.registration(), hours));
    }
}
