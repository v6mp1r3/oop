// Turns the 5 raw fields of a car into a Car, or throws InvalidCarException with a clear reason.
// Both readers use it, so a broken car gets the same message from cars.txt and cars.json.
// A null field means "the field is missing".
final class CarParser {

    private CarParser() {
    }

    static Car parse(String where, String id, String type, String passengers, String dining, String consumption)
            throws InvalidCarException {
        int carId = parseId(where, id);
        String who = "car " + carId;

        if (type == null || passengers == null || dining == null || consumption == null) {
            throw new InvalidCarException(who + ": missing field '" + firstMissing(type, passengers, dining) + "'");
        }

        CarType carType;
        try {
            carType = CarType.valueOf(type);
        } catch (IllegalArgumentException e) {
            throw new InvalidCarException(who + ": unknown type '" + type + "' (known: ELECTRIC, GAS)");
        }

        if (passengers.equals("null")) {
            throw new InvalidCarException(who + ": no passengers");
        }
        Passengers carPassengers;
        try {
            carPassengers = Passengers.valueOf(passengers);
        } catch (IllegalArgumentException e) {
            throw new InvalidCarException(who + ": unknown passengers '" + passengers + "' (known: PEOPLE, ROBOTS)");
        }

        // Boolean.parseBoolean("lots") would quietly return false, so we check ourselves.
        boolean isDining;
        if (dining.equalsIgnoreCase("true")) {
            isDining = true;
        } else if (dining.equalsIgnoreCase("false")) {
            isDining = false;
        } else {
            throw new InvalidCarException(who + ": isDining must be true or false, got '" + dining + "'");
        }

        int carConsumption;
        try {
            carConsumption = Integer.parseInt(consumption);
        } catch (NumberFormatException e) {
            throw new InvalidCarException(who + ": consumption is not a number: '" + consumption + "'");
        }
        if (carConsumption < 0) {
            throw new InvalidCarException(who + ": negative consumption " + carConsumption);
        }

        return new Car(carId, carType, carPassengers, isDining, carConsumption);
    }

    private static int parseId(String where, String id) throws InvalidCarException {
        if (id == null) {
            throw new InvalidCarException(where + ": missing field 'id'");
        }
        try {
            return Integer.parseInt(id);
        } catch (NumberFormatException e) {
            throw new InvalidCarException(where + ": id is not a number: '" + id + "'");
        }
    }

    private static String firstMissing(String type, String passengers, String dining) {
        if (type == null) return "type";
        if (passengers == null) return "passengers";
        if (dining == null) return "isDining";
        return "consumption";
    }
}
