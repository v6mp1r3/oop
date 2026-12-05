import java.util.ArrayList;
import java.util.List;

// Sends each car to the FIRST station (in config order) that can serve it and is not full.
// Every `serveEvery` cars, all stations serve the cars in their queues; finish() serves the rest.
public class Dispatcher {

    private final List<CarStation> stations;
    private final int serveEvery;
    private final Logger logger;
    private int sinceLastServe = 0;

    public Dispatcher(List<CarStation> stations, int serveEvery, Logger logger) {
        if (stations == null || stations.isEmpty()) {
            throw new IllegalArgumentException("Dispatcher needs at least one station");
        }
        if (serveEvery <= 0) {
            throw new IllegalArgumentException("serveEvery must be positive, got " + serveEvery);
        }
        this.stations = new ArrayList<>(stations);
        this.serveEvery = serveEvery;
        this.logger = logger;
    }

    public void dispatch(Car car) throws NoStationException {
        try {
            place(car);
        } finally {
            // the car counts towards serve.every even if no station took it
            sinceLastServe++;
            if (sinceLastServe >= serveEvery) {
                serveAll();
            }
        }
    }

    private void place(Car car) throws NoStationException {
        boolean sawFullStation = false;
        for (CarStation station : stations) {
            if (!station.canServe(car)) {
                continue;
            }
            if (station.isFull()) {
                logger.warn("Station " + station.getName() + " is full, trying the next one for car " + car.id());
                sawFullStation = true;
                continue;
            }
            station.addCar(car);
            logger.trace("Car " + car.id() + " sent to station " + station.getName());
            return;
        }
        throw new NoStationException(car, sawFullStation
                ? "every station that serves it is full"
                : "no station serves this kind of car");
    }

    public void finish() {
        serveAll();
    }

    private void serveAll() {
        for (CarStation station : stations) {
            station.serveCars();
        }
        sinceLastServe = 0;
    }
}
