package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.client.exception.ApiUnavailableException;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParallelApiCallsTest {

    private static final List<Integer> TWENTY = IntStream.range(0, 20).boxed().toList();

    @Test
    void 結果は渡した順で返す() {
        assertEquals(List.of("0", "1", "2"), new ParallelApiCalls().map(List.of(0, 1, 2), String::valueOf));
        assertEquals(List.of(), new ParallelApiCalls().map(List.<Integer>of(), String::valueOf));
    }

    @Test
    void 一回の取得で同時に呼ぶのは4本まで() {
        Concurrency concurrency = new Concurrency();

        new ParallelApiCalls().map(TWENTY, concurrency::call);

        assertEquals(ParallelApiCalls.PER_CALL, concurrency.max.get());
    }

    @Test
    void 同時に来た取得どうしでもサイト全体の上限を超えない() throws Exception {
        ParallelApiCalls calls = new ParallelApiCalls(6);
        Concurrency concurrency = new Concurrency();

        // 共通のスレッドプールはCPUが少ないと4つ同時に動かないので、リクエストごとにスレッドを分ける。
        try (ExecutorService requests = Executors.newFixedThreadPool(4)) {
            List<Future<List<Integer>>> results = IntStream.range(0, 4)
                    .mapToObj(i -> requests.submit(() -> calls.map(TWENTY, concurrency::call)))
                    .toList();
            for (Future<List<Integer>> result : results) {
                assertEquals(TWENTY, result.get());
            }
        }

        assertTrue(concurrency.max.get() <= 6, "max=" + concurrency.max.get());
        assertTrue(concurrency.max.get() > ParallelApiCalls.PER_CALL, "max=" + concurrency.max.get());
    }

    @Test
    void 呼び出しの例外はそのまま投げる() {
        ApiUnavailableException failure = new ApiUnavailableException("down", null);
        Function<Integer, Integer> failing = i -> {
            throw failure;
        };

        assertSame(failure, assertThrows(ApiUnavailableException.class,
                () -> new ParallelApiCalls().map(List.of(1), failing)));
    }

    private static final class Concurrency {
        private final AtomicInteger running = new AtomicInteger();
        private final AtomicInteger max = new AtomicInteger();

        Integer call(Integer value) {
            max.accumulateAndGet(running.incrementAndGet(), Math::max);
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                running.decrementAndGet();
            }
            return value;
        }
    }
}
