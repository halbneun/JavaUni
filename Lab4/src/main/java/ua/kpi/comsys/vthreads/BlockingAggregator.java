package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

abstract class BlockingAggregator extends OfferAggregator {
    private final ExecutorService executor;

    BlockingAggregator(List<Provider> providers, ExecutorService executor) {
        super(providers);
        this.executor = executor;
    }

    List<TravelOffer> collect(SearchQuery query) {
        var calls = new ArrayList<Future<List<TravelOffer>>>();
        try {
            for (var provider : providers) {
                calls.add(executor.submit(() -> {
                    Thread.sleep(provider.delayMillis());
                    return response(provider, query);
                }));
            }
            var offers = new ArrayList<TravelOffer>();
            for (var call : calls) offers.addAll(call.get());
            return offers;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for offers", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Provider failed", e.getCause());
        } finally {
            for (var call : calls) if (!call.isDone()) call.cancel(true);
        }
    }

    public void close() { executor.close(); }
}
