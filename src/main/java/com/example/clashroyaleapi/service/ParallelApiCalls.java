package com.example.clashroyaleapi.service;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * 1つの画面のために公式APIを何本も呼ぶ処理(お気に入り・名前検索の候補・プロのデッキ・クラン対戦トロフィー)を、
 * 仮想スレッドで並行に呼ぶ共通の部品。1回の取得では{@value #PER_CALL}本、サイト全体でも{@value #SITE_WIDE}本までにする。
 * サイト全体の上限は、この部品の1つの枠で数える(呼ぶたびに枠を作ると、同時に10リクエスト来れば40本になる)。
 * ボットが一斉に来た時間帯に、公式APIの呼び出しが too many concurrent streams で失敗している(TODO.md)ので、
 * 1回で何本も呼ぶ処理がそれを膨らませないようにする。画面ごとの1〜2本の呼び出しはこの部品を通らない。
 */
@Component
public class ParallelApiCalls {

    /** 1回の取得の上限。公式APIのレート制限の値が未確認なので、以前の各クラスと同じ4本。 */
    static final int PER_CALL = 4;
    /**
     * サイト全体の上限。1回の取得が4本ずつで4つ同時に動ける数にした。人が開いたお気に入り・名前検索と、
     * プロのデッキの裏の取り直しが重なっても待たず、ボットがクランランキングの国を次々に開いたときだけ順番を待つ。
     */
    static final int SITE_WIDE = 16;

    private final Semaphore siteWide;

    public ParallelApiCalls() {
        this(SITE_WIDE);
    }

    ParallelApiCalls(int siteWide) {
        this.siteWide = new Semaphore(siteWide, true);
    }

    /**
     * items のそれぞれで call を並行に呼び、items と同じ順で結果を返す。call の例外はそのまま投げるので、
     * 1件の失敗で全体を止めたくなければ call の中で受け止めて結果に変える。
     */
    public <T, R> List<R> map(List<T> items, Function<? super T, ? extends R> call) {
        if (items.isEmpty()) {
            return List.of();
        }
        Semaphore perCall = new Semaphore(PER_CALL);
        List<Future<R>> futures;
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            futures = items.stream()
                    .map(item -> executor.submit(() -> this.<R>limited(perCall, () -> call.apply(item))))
                    .toList();
        }
        return futures.stream().map(ParallelApiCalls::join).toList();
    }

    // 1回の取得の枠を先に取る。サイト全体の枠を持ったまま1回の取得の枠を待つと、その間ほかの取得が使えないため。
    private <R> R limited(Semaphore perCall, Supplier<R> call)
            throws InterruptedException {
        perCall.acquire();
        try {
            siteWide.acquire();
            try {
                return call.get();
            } finally {
                siteWide.release();
            }
        } finally {
            perCall.release();
        }
    }

    private static <R> R join(Future<R> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException(e.getCause());
        }
    }
}
