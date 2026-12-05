public class GasStation implements Refuelable {

    private final Stats stats;
    private final Logger logger;

    public GasStation(Stats stats, Logger logger) {
        this.stats = stats;
        this.logger = logger;
    }

    @Override
    public boolean accepts(CarType type) {
        return type == CarType.GAS;
    }

    @Override
    public void refuel(Car car) {
        if (!accepts(car.type())) {
            throw new IllegalArgumentException("GasStation cannot refuel " + car);
        }
        logger.info("Refueling gas car " + car.id() + " (" + car.consumption() + " l)");
        stats.recordRefuel(car);
    }
}
