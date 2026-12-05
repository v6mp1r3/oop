// One car. A record: immutable, with id(), type(), passengers(), isDining(), consumption().
// A Car object is always valid: broken input never becomes a Car, it becomes an InvalidCarException.
public record Car(int id, CarType type, Passengers passengers, boolean isDining, int consumption) {

    public Car {
        if (type == null || passengers == null) {
            throw new IllegalArgumentException("car " + id + ": type and passengers cannot be null");
        }
        if (consumption < 0) {
            throw new IllegalArgumentException("car " + id + ": consumption cannot be negative");
        }
    }

    @Override
    public String toString() {
        return "car " + id + " (" + type + ", " + passengers + ", " + (isDining ? "dining" : "not dining")
                + ", consumption " + consumption + ")";
    }
}
