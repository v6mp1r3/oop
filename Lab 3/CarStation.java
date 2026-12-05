// A station only knows INTERFACES: Queue<Car>, Refuelable, Dineable.
// Everything is given through the constructor (dependency injection);
// it never creates or names a concrete queue, fuel service or restaurant.
public class CarStation {

    private final String name;
    private final Queue<Car> queue;
    private final Refuelable fuel;
    private final Dineable dining;
    private final Logger logger;

    public CarStation(String name, Queue<Car> queue, Refuelable fuel, Dineable dining, Logger logger) {
        if (name == null || queue == null || fuel == null || dining == null || logger == null) {
            throw new IllegalArgumentException("CarStation needs a name, a queue, a fuel service, a restaurant "
                    + "(use NoDining for none) and a logger");
        }
        this.name = name;
        this.queue = queue;
        this.fuel = fuel;
        this.dining = dining;
        this.logger = logger;
    }

    public String getName() {
        return name;
    }

    // Right fuel, and if the car wants dinner, a restaurant that accepts its passengers.
    // No null check on dining: a station without a restaurant has a NoDining, which accepts nobody.
    public boolean canServe(Car car) {
        return fuel.accepts(car.type()) && (!car.isDining() || dining.accepts(car.passengers()));
    }

    public boolean isFull() {
        return queue.isFull();
    }

    public int waiting() {
        return queue.size();
    }

    public void addCar(Car car) {
        if (!canServe(car)) {
            throw new IllegalArgumentException("station " + name + " cannot serve " + car);
        }
        queue.enqueue(car); // QueueFullException if the caller did not check isFull()
        logger.trace("Car " + car.id() + " added to the queue of " + name + " (" + queue.size() + " waiting)");
    }

    // Empties the queue: dinner first (if wanted), then fuel.
    public int serveCars() {
        int count = 0;
        while (!queue.isEmpty()) {
            Car car = queue.dequeue();
            if (car.isDining()) {
                dining.serveDinner(car);
            }
            fuel.refuel(car);
            count++;
        }
        if (count > 0) {
            logger.info("Station " + name + " served " + count + " car(s)");
        }
        return count;
    }
}
