package com.hydrokarbs.artifact;

import lombok.val;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedList;
import java.util.Objects;
import java.util.Queue;
import java.util.function.Consumer;

/**
 * Consumer 执行队列。包装一个先进先出的 {@link Queue}，consumer 按入队顺序执行，执行完即出队。
 * <p>执行期间（consumer 回调内）允许 add：新加入的 consumer 不算进本次执行，留在队列里等下次；
 * 重入的 executeHead / executeAll 抛 {@link IllegalStateException}。
 */
public final class ConsumerQueue<T> {

    // 底层队列，顺序即入队顺序
    private final Queue<Consumer<T>> queue = new LinkedList<>();
    private boolean busy;

    /**
     * 返回当前队列的快照，修改快照不影响本队列
     */
    public Queue<Consumer<T>> getQueue() {
        return new LinkedList<>(queue);
    }

    /**
     * 加入 consumer，排在队尾
     */
    public void add(@NotNull Consumer<T> consumer) {
        queue.add(Objects.requireNonNull(consumer, "consumer"));
    }

    /**
     * 执行队列第一个 consumer。出队后执行，队列空时为空操作。
     * <p>执行抛出的异常原样外抛，该 consumer 不回队
     */
    public void consumeHead(T arg) {
        if (busy) throw new IllegalStateException("reentrant executeHead");

        busy = true;
        try {
            val consumer = queue.poll();
            if (consumer != null) consumer.accept(arg);
        } finally {
            busy = false;
        }
    }

    /**
     * 执行队列里全部 consumer。按顺序逐个出队执行，队列空时为空操作。
     * <p>只执行调用时已在队列里的 consumer，执行期间新 add 的留到下次。
     * 一个 consumer 抛异常不影响其余的执行，最后统一外抛首个异常，其余 suppressed。
     */
    public void consumeAll(T arg) {
        if (busy) throw new IllegalStateException("reentrant executeAll");

        // 固定本次执行的数量：执行期间新add的不算进来
        val count = queue.size();
        if (count == 0) return;

        busy = true;
        RuntimeException failure = null;
        try {
            for (int i = 0; i < count; i++) {
                val consumer = queue.poll();
                try {
                    consumer.accept(arg);
                } catch (RuntimeException e) {
                    if (failure == null) failure = e;
                    else failure.addSuppressed(e);
                }
            }
        } finally {
            busy = false;
        }
        if (failure != null) throw failure;
    }

    /**
     * 清空队列，未执行的 consumer 全部丢弃
     */
    public void clear() {
        queue.clear();
    }
}
