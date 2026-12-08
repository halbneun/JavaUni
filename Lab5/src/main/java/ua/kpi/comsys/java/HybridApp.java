package ua.kpi.comsys.java;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import ua.kpi.comsys.polyglot.java.ConversionRequest;
import ua.kpi.comsys.polyglot.java.JavaRateRepository;
import ua.kpi.comsys.polyglot.kotlin.CurrencyRiskProcessor;
import ua.kpi.comsys.polyglot.kotlin.RepositoryExtensionsKt;

public class HybridApp {
    public static void main(String[] args) {
        var repository = new JavaRateRepository();
        System.out.println(RepositoryExtensionsKt.formattedHeader(repository));
        var service = new CurrencyRiskProcessor(repository);
        var requests = List.of(
                new ConversionRequest("USD", "UAH", new BigDecimal("10")),
                new ConversionRequest("GBP", "UAH", new BigDecimal("20")));
        CompletableFuture<List<BigDecimal>> future = service.convertBatchAsync(requests);
        var amounts = future.join();
        for (int i = 0; i < requests.size(); i++) {
            var request = requests.get(i);
            System.out.printf("%s %s -> %s %s%n", request.amount(), request.sourceCurrency(),
                    amounts.get(i).toPlainString(), request.targetCurrency());
        }
    }
}
