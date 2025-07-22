package cellframe.performance;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.RepeatedTest;
import cellframe.BaseTest;
import cellframe.crypto.EncKey.EncKeyType;
import cellframe.wallet.Wallet.WalletType;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;

/**
 * Performance tests for cryptographic operations.
 * Tests ensure that crypto operations complete within acceptable time limits.
 */
@DisplayName("Cryptographic Performance Tests")
@Tag("performance")
class CryptographicPerformanceTest extends BaseTest {

    private static final int PERFORMANCE_ITERATIONS = 100;
    private static final long MAX_OPERATION_TIME_MS = 1000; // 1 second max per operation

    @Test
    @DisplayName("Should perform EncKeyType enum operations efficiently")
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void shouldPerformEncKeyTypeOperationsEfficiently() {
        long startTime = System.currentTimeMillis();
        
        // Perform multiple enum operations
        for (int i = 0; i < PERFORMANCE_ITERATIONS; i++) {
            EncKeyType[] values = EncKeyType.values();
            assertThat(values).isNotEmpty();
            
            // Test string parsing performance
            EncKeyType dilithium = EncKeyType.fromString("sig_dilithium");
            assertThat(dilithium).isEqualTo(EncKeyType.SIG_DILITHIUM);
            
            EncKeyType falcon = EncKeyType.fromString("sig_falcon");
            assertThat(falcon).isEqualTo(EncKeyType.SIG_FALCON);
        }
        
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;
        
        logger.info("EncKeyType operations took " + duration + "ms for " + PERFORMANCE_ITERATIONS + " iterations");
        assertThat(duration).isLessThan(MAX_OPERATION_TIME_MS);
    }

    @Test
    @DisplayName("Should perform WalletType enum operations efficiently")
    @Timeout(value = 5, unit = TimeUnit.SECONDS) 
    void shouldPerformWalletTypeOperationsEfficiently() {
        long startTime = System.currentTimeMillis();
        
        for (int i = 0; i < PERFORMANCE_ITERATIONS; i++) {
            WalletType[] values = WalletType.values();
            assertThat(values).hasSize(2);
            
            WalletType dil = WalletType.fromString("sig_dil");
            assertThat(dil).isEqualTo(WalletType.SIG_DIL);
            
            WalletType falcon = WalletType.fromString("sig_falcon");
            assertThat(falcon).isEqualTo(WalletType.SIG_FALCON);
        }
        
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;
        
        logger.info("WalletType operations took " + duration + "ms for " + PERFORMANCE_ITERATIONS + " iterations");
        assertThat(duration).isLessThan(MAX_OPERATION_TIME_MS);
    }

    @RepeatedTest(10)
    @DisplayName("Should maintain consistent performance across multiple runs")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    void shouldMaintainConsistentPerformanceAcrossMultipleRuns() {
        long startTime = System.nanoTime();
        
        // Perform a set of operations that should be consistently fast
        for (int i = 0; i < 50; i++) {
            EncKeyType.SIG_DILITHIUM.getValue();
            EncKeyType.SIG_FALCON.getCode();
            WalletType.SIG_DIL.getValue();
            WalletType.SIG_FALCON.getValue();
        }
        
        long endTime = System.nanoTime();
        long durationNs = endTime - startTime;
        long durationMs = durationNs / 1_000_000;
        
        // Should complete very quickly (under 10ms)
        assertThat(durationMs).isLessThan(10L);
    }

    @Test
    @DisplayName("Should handle enum string parsing performance under load")
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void shouldHandleEnumStringParsingPerformanceUnderLoad() {
        String[] testValues = {
            "sig_dilithium", "sig_falcon", "sig_ecdsa", 
            "SIG_DILITHIUM", "Sig_Falcon", "sig_ECDSA"
        };
        
        long startTime = System.currentTimeMillis();
        
        for (int i = 0; i < PERFORMANCE_ITERATIONS * 2; i++) {
            for (String value : testValues) {
                try {
                    EncKeyType parsed = EncKeyType.fromString(value);
                    assertThat(parsed).isNotNull();
                } catch (IllegalArgumentException e) {
                    // Some values might be invalid, that's okay for performance testing
                }
            }
        }
        
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;
        
        logger.info("String parsing performance test took " + duration + "ms");
        assertThat(duration).isLessThan(MAX_OPERATION_TIME_MS * 2); // Allow more time for parsing
    }

    @Test
    @DisplayName("Should measure memory efficiency of enum operations")
    void shouldMeasureMemoryEfficiencyOfEnumOperations() {
        // Get initial memory usage
        Runtime runtime = Runtime.getRuntime();
        runtime.gc(); // Suggest garbage collection
        long initialMemory = runtime.totalMemory() - runtime.freeMemory();
        
        // Perform operations
        for (int i = 0; i < PERFORMANCE_ITERATIONS * 10; i++) {
            EncKeyType.values();
            WalletType.values();
            EncKeyType.fromString("sig_dilithium");
            WalletType.fromString("sig_dil");
        }
        
        runtime.gc(); // Suggest garbage collection again
        long finalMemory = runtime.totalMemory() - runtime.freeMemory();
        long memoryUsed = finalMemory - initialMemory;
        
        logger.info("Memory used: " + memoryUsed + " bytes");
        
        // Memory usage should be reasonable (less than 1MB for these operations)
        assertThat(memoryUsed).isLessThan(1024 * 1024); // 1MB
    }

    @Test
    @DisplayName("Should benchmark concurrent enum access")
    @Timeout(value = 15, unit = TimeUnit.SECONDS)
    void shouldBenchmarkConcurrentEnumAccess() throws InterruptedException {
        final int threadCount = 10;
        final int operationsPerThread = PERFORMANCE_ITERATIONS;
        Thread[] threads = new Thread[threadCount];
        final long[] durations = new long[threadCount];
        
        for (int i = 0; i < threadCount; i++) {
            final int threadIndex = i;
            threads[i] = new Thread(() -> {
                long startTime = System.currentTimeMillis();
                
                for (int j = 0; j < operationsPerThread; j++) {
                    EncKeyType.SIG_DILITHIUM.getValue();
                    EncKeyType.fromString("sig_falcon");
                    WalletType.SIG_DIL.getValue();
                    WalletType.fromString("sig_falcon");
                }
                
                long endTime = System.currentTimeMillis();
                durations[threadIndex] = endTime - startTime;
            });
        }
        
        long overallStart = System.currentTimeMillis();
        
        // Start all threads
        for (Thread thread : threads) {
            thread.start();
        }
        
        // Wait for completion
        for (Thread thread : threads) {
            thread.join();
        }
        
        long overallEnd = System.currentTimeMillis();
        long totalDuration = overallEnd - overallStart;
        
        logger.info("Concurrent access test completed in " + totalDuration + "ms");
        
        // All individual threads should complete reasonably quickly
        for (int i = 0; i < threadCount; i++) {
            assertThat(durations[i]).isLessThan(MAX_OPERATION_TIME_MS);
        }
        
        // Overall time should be efficient due to concurrent execution
        assertThat(totalDuration).isLessThan(MAX_OPERATION_TIME_MS * 2);
    }
}
