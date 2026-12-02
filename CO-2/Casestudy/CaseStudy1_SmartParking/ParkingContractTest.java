import java.util.*;

public class ParkingContractTest {
    static List<ParkingSpot> sampleSpots() {
        return List.of(
            new ParkingSpot("P1", SpotType.TWO_WHEELER),
            new ParkingSpot("P2", SpotType.COMPACT),
            new ParkingSpot("P3", SpotType.ELECTRIC),
            new ParkingSpot("P4", SpotType.LARGE));
    }

    static void runContract(String name, SpotAllocator allocator) {
        System.out.println("\nTesting " + name);
        Vehicle car = new Vehicle("TS09AB1234", VehicleType.CAR, false);
        int before = allocator.availableSpots();
        Optional<Allocation> result = allocator.allocate(car, 2);
        check(result.isPresent(), "valid request should allocate");
        Allocation a = result.orElseThrow();
        check(!a.id().isBlank(), "allocation ID must exist");
        check(allocator.availableSpots() == before - 1, "one spot must be occupied");
        check(allocator.release(a.id()), "release must succeed");
        check(allocator.availableSpots() == before, "released spot becomes available");

        boolean rejected = false;
        try { allocator.allocate(car, 0); }
        catch (IllegalArgumentException ex) { rejected = true; }
        check(rejected, "zero duration must be rejected");
    }

    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        runContract("FirstFit", new FirstFitAllocator(sampleSpots()));
        runContract("CompactFirst", new CompactFirstAllocator(sampleSpots()));
        runContract("AccessiblePriority", new AccessiblePriorityAllocator(sampleSpots()));

        try {
            runContract("Saboteur", new SaboteurAllocator(sampleSpots()));
            System.out.println("ERROR: saboteur unexpectedly passed");
        } catch (AssertionError ex) {
            System.out.println("Saboteur detected: " + ex.getMessage());
        }
    }
}
