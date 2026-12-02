package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.*;

public final class PlatformAggregator extends BlockingAggregator {
    public PlatformAggregator() { this(Provider.defaults()); }

    PlatformAggregator(List<Provider> providers) {
        super(providers, new ThreadPoolExecutor(256, 256, 0L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(), Thread.ofPlatform().name("provider-", 0).factory()));
    }
}
