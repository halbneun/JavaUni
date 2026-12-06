package ua.kpi.comsys.polyglot.java;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ThreadLocalRandom;
import org.jspecify.annotations.Nullable;

public class JavaRateRepository {
    public static final String MODULE_CODE = "FX-RISK-25";

    private record Pair(String from, String to) {}

    private final Map<Pair, BigDecimal> rates = Map.of(
            new Pair("USD", "UAH"), new BigDecimal("40.00"),
            new Pair("EUR", "UAH"), new BigDecimal("45.00"),
            new Pair("EUR", "USD"), new BigDecimal("1.10"));

    public @Nullable BigDecimal findExchangeRate(String from, String to) {
        Objects.requireNonNull(from);
        Objects.requireNonNull(to);
        try {
            Thread.sleep(ThreadLocalRandom.current().nextInt(150, 251));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CancellationException("Rate lookup interrupted");
        }
        return rates.get(new Pair(from, to));
    }

    public RateFeePolicy getFeePolicy(String clientTier) {
        Objects.requireNonNull(clientTier);
        return new RateFeePolicy(new BigDecimal("0.01"), "VIP".equalsIgnoreCase(clientTier));
    }
}
