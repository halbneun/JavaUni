package ua.kpi.comsys.vthreads;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

abstract class OfferAggregator implements FlightHotelAggregator, AutoCloseable {
    private static final Pattern IATA = Pattern.compile("[A-Z]{3}");
    final List<Provider> providers;

    OfferAggregator(List<Provider> providers) {
        this.providers = List.copyOf(providers);
    }

    public final AggregatedResult aggregateOffers(SearchQuery query) {
        long start = System.nanoTime();
        var today = LocalDate.now();
        if (query == null || !validCode(query.origin()) || !validCode(query.destination())
                || query.origin().equals(query.destination()) || query.date() == null
                || query.date().isBefore(today) || query.date().isAfter(today.plusYears(1))) {
            throw new IllegalArgumentException("Invalid route or travel date");
        }
        var offers = collect(query);
        return new AggregatedResult("TRACE-FLIGHT-" + UUID.randomUUID(), query, List.copyOf(offers),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
    }

    private static boolean validCode(String code) {
        return code != null && IATA.matcher(code).matches();
    }

    static List<TravelOffer> response(Provider provider, SearchQuery query) {
        try {
            return provider.respond(query);
        } catch (Provider.Timeout timeout) {
            return List.of();
        }
    }

    abstract List<TravelOffer> collect(SearchQuery query);
    public abstract void close();
}
