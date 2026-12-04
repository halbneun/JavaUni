package ua.kpi.comsys.vthreads;

import java.time.LocalDate;

public final class PerformanceBenchmarkMain {
    public static void main(String[] args) throws Exception {
        var query = new SearchQuery("KBP", "LHR", LocalDate.now().plusDays(7));
        try (var service = new PlatformAggregator()) {
            Benchmark.run("ThreadPool", () -> service.aggregateOffers(query));
        }
        try (var service = new AsyncAggregator()) {
            Benchmark.run("CompletableFuture", () -> service.aggregateOffers(query));
        }
        try (var service = new VirtualAggregator()) {
            Benchmark.run("Virtual Threads", () -> service.aggregateOffers(query));
        }
    }
}
