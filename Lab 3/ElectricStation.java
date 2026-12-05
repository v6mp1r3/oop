public class ElectricStation implements Refuelable {

    private final Stats stats;
    private final Logger logger;

    public ElectricStation(Stats stats, Logger logger) {
        this.stats = stats;
        this.logger = logger;
    }

    @Override
    public boolean accepts(CarType type) {
        return type == CarType.ELECTRIC;
    }

    @Override
    public void refuel(Car car) {
        if (!accepts(car.type())) {
            throw new IllegalArgumentException("ElectricStation cannot refuel " + car);
        }
        logger.info("Charging electric car " + car.id() + " (" + car.consumption() + " kWh)");
        stats.recordRefuel(car);
    }
}
