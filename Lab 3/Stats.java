import java.util.EnumMap;
import java.util.Map;

// ONE Stats object is created in main and shared (injected) by every reader, service and the
// dispatcher. So two electric stations do not count separately: they add to the same numbers.
//
// A car is counted in ELECTRIC/GAS, PEOPLE/ROBOTS, DINING/NOT_DINING and CONSUMPTION when it
// is actually REFUELED, and in DINING_BY when it actually had dinner. So the numbers only
// match stats.json if every valid car really got served.
public class Stats {

    private int total;
    private int rejected;
    private int served;
    private int unserved;
    private int dining;
    private int notDining;
    private final Map<CarType, Integer> byType = new EnumMap<>(CarType.class);
    private final Map<CarType, Integer> consumption = new EnumMap<>(CarType.class);
    private final Map<Passengers, Integer> byPassengers = new EnumMap<>(Passengers.class);
    private final Map<Passengers, Integer> diningBy = new EnumMap<>(Passengers.class);

    public Stats() {
        for (CarType t : CarType.values()) { byType.put(t, 0); consumption.put(t, 0); }
        for (Passengers p : Passengers.values()) { byPassengers.put(p, 0); diningBy.put(p, 0); }
    }

    public void recordRead()     { total++; }
    public void recordRejected() { rejected++; }
    public void recordUnserved() { unserved++; }

    public void recordRefuel(Car car) {
        served++;
        byType.merge(car.type(), 1, Integer::sum);
        consumption.merge(car.type(), car.consumption(), Integer::sum);
        byPassengers.merge(car.passengers(), 1, Integer::sum);
        if (car.isDining()) dining++; else notDining++;
    }

    public void recordDinner(Car car) {
        diningBy.merge(car.passengers(), 1, Integer::sum);
    }

    public int getTotal()    { return total; }
    public int getRejected() { return rejected; }
    public int getServed()   { return served; }
    public int getUnserved() { return unserved; }

    // Flat view, used to compare with stats.json: "DINING_BY.PEOPLE" -> 8 ...
    public Map<String, Integer> asFlatMap() {
        Map<String, Integer> map = new java.util.LinkedHashMap<>();
        map.put("TOTAL", total);
        map.put("REJECTED", rejected);
        map.put("ELECTRIC", byType.get(CarType.ELECTRIC));
        map.put("GAS", byType.get(CarType.GAS));
        map.put("PEOPLE", byPassengers.get(Passengers.PEOPLE));
        map.put("ROBOTS", byPassengers.get(Passengers.ROBOTS));
        map.put("DINING", dining);
        map.put("NOT_DINING", notDining);
        map.put("DINING_BY.PEOPLE", diningBy.get(Passengers.PEOPLE));
        map.put("DINING_BY.ROBOTS", diningBy.get(Passengers.ROBOTS));
        map.put("CONSUMPTION.ELECTRIC", consumption.get(CarType.ELECTRIC));
        map.put("CONSUMPTION.GAS", consumption.get(CarType.GAS));
        return map;
    }

    // Same shape as the generator's stats.json, plus SERVED / UNSERVED.
    public String toJson() {
        return "{\n"
                + "    \"TOTAL\": " + total + ", \"REJECTED\": " + rejected + ",\n"
                + "    \"ELECTRIC\": " + byType.get(CarType.ELECTRIC) + ", \"GAS\": " + byType.get(CarType.GAS)
                + ", \"PEOPLE\": " + byPassengers.get(Passengers.PEOPLE)
                + ", \"ROBOTS\": " + byPassengers.get(Passengers.ROBOTS) + ",\n"
                + "    \"DINING\": " + dining + ", \"NOT_DINING\": " + notDining + ",\n"
                + "    \"DINING_BY\": {\"PEOPLE\": " + diningBy.get(Passengers.PEOPLE)
                + ", \"ROBOTS\": " + diningBy.get(Passengers.ROBOTS) + "},\n"
                + "    \"CONSUMPTION\": {\"ELECTRIC\": " + consumption.get(CarType.ELECTRIC)
                + ", \"GAS\": " + consumption.get(CarType.GAS) + "},\n"
                + "    \"SERVED\": " + served + ", \"UNSERVED\": " + unserved + "\n"
                + "}";
    }
}
