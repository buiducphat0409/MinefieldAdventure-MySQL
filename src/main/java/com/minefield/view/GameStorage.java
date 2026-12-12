package com.minefield.view;

import javax.swing.SwingUtilities;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** Hàng lưu nối tiếp. EDT chỉ chụp journal khi worker có thể nhận ảnh tiếp theo. */
final class GameStorage {
    private record Pending(Object writer, Runnable submit) {}

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Pending pending;
    private boolean automaticInFlight;
    private boolean stopped;

    <T> void submit(Callable<T> operation, BiConsumer<T, Exception> complete) {
        if (stopped) return;
        worker.execute(() -> {
            T value;
            try {
                value = operation.call();
            } catch (Exception failure) {
                SwingUtilities.invokeLater(() -> complete.accept(null, failure));
                return;
            }
            SwingUtilities.invokeLater(() -> complete.accept(value, null));
        });
    }

    /** Chỉ giữ dấu chờ mới nhất của writer. Lời gọi và capture đều thuộc EDT. */
    <T> void autosave(Object writer, Supplier<Callable<T>> capture, BiConsumer<T, Exception> complete) {
        if (stopped) return;
        if (pending != null && pending.writer() != writer)
            throw new IllegalStateException("Flush the outgoing writer before opening another game");
        pending = new Pending(writer, () -> submit(capture.get(), (result, failure) -> {
            try {
                complete.accept(result, failure);
            } finally {
                automaticInFlight = false;
                pump();
            }
        }));
        pump();
    }

    /** Rào lưu dùng ảnh hiện tại của cùng writer thay cho lần autosave chưa lấy ảnh. */
    boolean supersede(Object writer) {
        if (pending == null || pending.writer() != writer) return false;
        pending = null;
        return true;
    }

    private void pump() {
        if (automaticInFlight || pending == null || stopped) return;
        submitPending();
    }

    private void submitPending() {
        var next = pending;
        pending = null;
        automaticInFlight = true;
        next.submit().run();
    }

    int automaticWork() {
        return (automaticInFlight ? 1 : 0) + (pending == null ? 0 : 1);
    }

    void close(Runnable after) {
        if (stopped) return;
        if (pending != null) submitPending();
        stopped = true;
        worker.execute(after);
        worker.shutdown();
    }

    boolean awaitClosed() throws InterruptedException {
        return worker.awaitTermination(10, TimeUnit.SECONDS);
    }
}
