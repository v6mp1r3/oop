public interface Refuelable {

    boolean accepts(CarType type);

    void refuel(Car car);
}
