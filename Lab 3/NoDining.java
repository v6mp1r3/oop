// NULL OBJECT: the "restaurant" of a station that has no restaurant.
// It is a real Dineable that accepts nobody and does nothing, so CarStation never needs
//     if (dining != null && dining.accepts(...))
// it just calls dining.accepts(...) like for any other restaurant.
public class NoDining implements Dineable {

    @Override
    public boolean accepts(Passengers passengers) {
        return false;
    }

    @Override
    public void serveDinner(Car car) {
        // no restaurant, nothing to do
    }
}
