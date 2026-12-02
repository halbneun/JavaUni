package ua.kpi.comsys.vthreads;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

interface Provider {
    int delayMillis();
    List<TravelOffer> respond(SearchQuery query);

    static List<Provider> defaults() {
        return List.of(new Simulated("SkyScanner"), new Simulated("Booking"), new Simulated("Expedia"));
    }

    final class Timeout extends RuntimeException {
        Timeout() { super("Provider timeout"); }
    }

    record Simulated(String name) implements Provider {
        public int delayMillis() {
            return ThreadLocalRandom.current().nextInt(200, 801);
        }

        public List<TravelOffer> respond(SearchQuery query) {
            var random = ThreadLocalRandom.current();
            if (random.nextDouble() < 0.15) throw new Timeout();
            var price = BigDecimal.valueOf(random.nextInt(5000, 250001), 2);
            double rating = random.nextInt(10, 51) / 10.0;
            String details = query.origin() + " → " + query.destination() + ", " + query.date();
            return List.of(new TravelOffer(name, price, rating, details));
        }
    }
}
