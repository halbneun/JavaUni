package ua.kpi.comsys.polyglot;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import ua.kpi.comsys.polyglot.java.*;
import ua.kpi.comsys.polyglot.kotlin.CurrencyRiskProcessor;
import ua.kpi.comsys.polyglot.kotlin.RepositoryExtensionsKt;

import static org.junit.jupiter.api.Assertions.*;

class CurrencyRiskProcessorTest {
    private final JavaRateRepository repository = new JavaRateRepository();
    private final CurrencyRiskProcessor processor = new CurrencyRiskProcessor(repository);

    private static ConversionRequest request(String from) {
        return new ConversionRequest(from, "UAH", BigDecimal.TEN);
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    @Test
    void staticFacadeUsesDefaultRateAndPreservesOrder() throws Exception {
        var result = CurrencyRiskProcessor.convertBatchAsync(repository,
                List.of(request("GBP"), request("USD"))).get(10, TimeUnit.SECONDS);
        assertAmount("10.10", result.get(0));
        assertAmount("404", result.get(1));
    }

    @Test
    void explicitFallbackAndVipPolicy() {
        assertTrue(repository.getFeePolicy("vip").isVip());
        assertFalse(repository.getFeePolicy("STANDARD").isVip());
        assertAmount("20.20", processor.convertBatchAsync(List.of(request("GBP")),
                new BigDecimal("2"), "VIP").join().getFirst());
    }

    @Test
    void concurrentLookupsUseVirtualThreads() throws Exception {
        var started = new CountDownLatch(3);
        var instrumented = new JavaRateRepository() {
            @Override public BigDecimal findExchangeRate(String from, String to) {
                assertTrue(Thread.currentThread().isVirtual());
                started.countDown();
                try {
                    assertTrue(started.await(5, TimeUnit.SECONDS), "All lookups should overlap");
                } catch (InterruptedException e) {
                    throw new AssertionError(e);
                }
                return BigDecimal.ONE;
            }
        };
        var items = List.of(request("EUR"), request("USD"), request("GBP"));
        assertEquals(3, CurrencyRiskProcessor.convertBatchAsync(instrumented, items)
                .get(10, TimeUnit.SECONDS).size());
    }

    @Test
    void rejectsInvalidAmountsAndRates() {
        assertThrows(IllegalArgumentException.class, () -> new ConversionRequest("USD", "UAH", BigDecimal.ZERO));
        assertThrows(NullPointerException.class, () -> new ConversionRequest(null, "UAH", BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> new RateFeePolicy(new BigDecimal("-0.1"), false));
        assertThrows(IllegalArgumentException.class, () -> processor.convertBatchAsync(List.of(), BigDecimal.ZERO));
    }

    @Test
    void emptyBatchAndJavaExtensionCall() {
        assertTrue(processor.convertBatchAsync(List.of()).join().isEmpty());
        assertEquals("[PROVIDER: FX-RISK-25]", RepositoryExtensionsKt.formattedHeader(repository));
    }
}
