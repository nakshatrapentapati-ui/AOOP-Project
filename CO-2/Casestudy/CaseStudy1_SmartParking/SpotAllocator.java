import java.util.*;

/**
 * Contract:
 * Preconditions: vehicle is non-null; vehicle type is supported; requested duration > 0.
 * Postconditions: on success exactly one compatible available spot becomes occupied and
 *                 the returned allocation identifies that spot; on failure no spot changes.
 * Invariants: spot IDs are unique; a spot is either free or assigned to one vehicle;
 *             occupied spots are never returned as available.
 * Additional clauses: allocation is atomic; allocation IDs are unique; no double booking;
 *                     vehicle restrictions are respected; failed requests do not mutate state;
 *                     returned allocation data is immutable.
 */
public interface SpotAllocator {
    Optional<Allocation> allocate(Vehicle vehicle, int durationHours);
    boolean release(String allocationId);
    int availableSpots();

    record Vehicle(String registration, VehicleType type, boolean accessiblePermit) {
        public Vehicle {
            Objects.requireNonNull(registration, "registration");
            Objects.requireNonNull(type, "type");
            if (registration.isBlank()) throw new IllegalArgumentException("Registration is blank");
        }
    }
    enum VehicleType { MOTORCYCLE, CAR, ELECTRIC_CAR, TRUCK }
    enum SpotType { TWO_WHEELER, COMPACT, ELECTRIC, LARGE }

    record ParkingSpot(String id, SpotType type) {
        public ParkingSpot { Objects.requireNonNull(id); Objects.requireNonNull(type); }
    }
    record Allocation(String id, String spotId, String registration, int durationHours) {}
}
