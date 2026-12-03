package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.*;

public final class AsyncAggregator extends OfferAggregator {
    private final ScheduledExecutorService timer = Executors.newScheduledThreadPool(4);

    public AsyncAggregator() { this(Provider.defaults()); }

    AsyncAggregator(List<Provider> providers) { super(providers); }

    public CompletableFuture<List<TravelOffer>> collectAsync(SearchQuery query) {
        var calls = providers.stream().map(provider -> {
            var call = new CompletableFuture<List<TravelOffer>>();
            timer.schedule(() -> {
                try {
                    call.complete(response(provider, query));
                } catch (Throwable error) {
                    call.completeExceptionally(error);
                }
            }, provider.delayMillis(), TimeUnit.MILLISECONDS);
            return call;
        }).toList();
        return CompletableFuture.allOf(calls.toArray(CompletableFuture[]::new))
                .thenApply(done -> calls.stream().flatMap(call -> call.join().stream()).toList());
    }

    List<TravelOffer> collect(SearchQuery query) { return collectAsync(query).join(); }

    public void close() { timer.close(); }
}
