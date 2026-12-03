package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.Executors;

public final class VirtualAggregator extends BlockingAggregator {
    public VirtualAggregator() { this(Provider.defaults()); }

    VirtualAggregator(List<Provider> providers) {
        super(providers, Executors.newVirtualThreadPerTaskExecutor());
    }
}
