package ua.kpi.comsys.vthreads;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.*;

class AggregatorTest {
    static Stream<Function<List<Provider>, OfferAggregator>> models() {
        return Stream.of(PlatformAggregator::new, AsyncAggregator::new, VirtualAggregator::new);
    }

    private static final TravelOffer OFFER = new TravelOffer("Booking", new BigDecimal("80.00"), 4.2, "Hotel");

    private static Provider provider(boolean timeout) {
        return new Provider() {
            public int delayMillis() { return 0; }

            public List<TravelOffer> respond(SearchQuery query) {
                if (timeout) throw new Timeout();
                return List.of(OFFER);
            }
        };
    }

    @ParameterizedTest @MethodSource("models")
    void partialSuccessAndDateBounds(Function<List<Provider>, OfferAggregator> factory) {
        try (var service = factory.apply(List.of(provider(false), provider(true), provider(false)))) {
            for (var date : List.of(LocalDate.now(), LocalDate.now().plusYears(1))) {
                var query = new SearchQuery("KBP", "LHR", date);
                var result = service.aggregateOffers(query);
                assertEquals(query, result.query());
                assertEquals(List.of(OFFER, OFFER), result.offers());
                assertTrue(result.traceId().startsWith("TRACE-FLIGHT-"));
                UUID.fromString(result.traceId().substring("TRACE-FLIGHT-".length()));
                assertTrue(result.executionTimeMs() >= 0);
            }
        }
    }

    @ParameterizedTest @MethodSource("models")
    void allProvidersTimeOut(Function<List<Provider>, OfferAggregator> factory) {
        try (var service = factory.apply(List.of(provider(true), provider(true), provider(true)))) {
            assertTrue(service.aggregateOffers(new SearchQuery("KBP", "LHR", LocalDate.now())).offers().isEmpty());
        }
    }

    @ParameterizedTest @MethodSource("models")
    void rejectsInvalidQueries(Function<List<Provider>, OfferAggregator> factory) {
        var today = LocalDate.now();
        try (var service = factory.apply(List.of())) {
            for (var query : Arrays.asList(null, new SearchQuery(null, "LHR", today),
                    new SearchQuery("KB", "LHR", today), new SearchQuery("KBP", "lhr", today),
                    new SearchQuery("KBP", "KBP", today), new SearchQuery("KBP", null, today),
                    new SearchQuery("KBP", "LHR", null), new SearchQuery("KBP", "LHR", today.minusDays(1)),
                    new SearchQuery("KBP", "LHR", today.plusYears(1).plusDays(1)))) {
                assertThrows(IllegalArgumentException.class, () -> service.aggregateOffers(query));
            }
        }
    }
}
