public class RobotDinner implements Dineable {

    private final Stats stats;
    private final Logger logger;

    public RobotDinner(Stats stats, Logger logger) {
        this.stats = stats;
        this.logger = logger;
    }

    @Override
    public boolean accepts(Passengers passengers) {
        return passengers == Passengers.ROBOTS;
    }

    @Override
    public void serveDinner(Car car) {
        logger.info("Serving dinner (oil and electricity) to robots in car " + car.id());
        stats.recordDinner(car);
    }
}
