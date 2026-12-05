// No station can take this car: none serves its kind, or all the ones that do are full.
// Checked: the caller of dispatch() must decide (we log ERROR and count the car as unserved).
public class NoStationException extends Exception {

    private static final long serialVersionUID = 1L;

    public NoStationException(Car car, String reason) {
        super("No station for car " + car.id() + " (" + car.type() + ", " + car.passengers()
                + (car.isDining() ? ", dining" : ", not dining") + "): " + reason);
    }
}
