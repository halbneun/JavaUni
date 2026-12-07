package ua.kpi.comsys.polyglot.kotlin

import java.math.BigDecimal
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.future
import kotlinx.coroutines.runInterruptible
import ua.kpi.comsys.polyglot.java.ConversionRequest
import ua.kpi.comsys.polyglot.java.JavaRateRepository

class CurrencyRiskProcessor(private val repository: JavaRateRepository) {
    suspend fun processBatchConversions(
        requests: List<ConversionRequest>,
        fallbackRate: BigDecimal,
        clientTier: String = "STANDARD"
    ): List<BigDecimal> {
        require(fallbackRate.signum() > 0) { "Fallback rate must be positive" }
        val multiplier = BigDecimal.ONE + repository.getFeePolicy(clientTier).feePercent()
        return Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher().use { dispatcher ->
            coroutineScope {
                requests.map { request ->
                    async(dispatcher) {
                        val rate = runInterruptible {
                            repository.findExchangeRate(request.sourceCurrency(), request.targetCurrency())
                        } ?: fallbackRate
                        request.amount() * rate * multiplier
                    }
                }.awaitAll()
            }
        }
    }

    @JvmOverloads
    @Throws(IllegalArgumentException::class)
    fun convertBatchAsync(
        requests: List<ConversionRequest>,
        fallbackRate: BigDecimal = BigDecimal.ONE,
        clientTier: String = "STANDARD"
    ): CompletableFuture<List<BigDecimal>> {
        require(fallbackRate.signum() > 0) { "Fallback rate must be positive" }
        val batch = requests.toList()
        return CoroutineScope(Dispatchers.Default).future {
            processBatchConversions(batch, fallbackRate, clientTier)
        }
    }

    companion object {
        @JvmStatic
        @JvmOverloads
        @Throws(IllegalArgumentException::class)
        fun convertBatchAsync(
            repository: JavaRateRepository,
            requests: List<ConversionRequest>,
            fallbackRate: BigDecimal = BigDecimal.ONE,
            clientTier: String = "STANDARD"
        ): CompletableFuture<List<BigDecimal>> =
            CurrencyRiskProcessor(repository).convertBatchAsync(requests, fallbackRate, clientTier)
    }
}
