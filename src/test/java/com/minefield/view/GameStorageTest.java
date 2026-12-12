package com.minefield.view;

import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class GameStorageTest {
    @Test void failureOfFirstSaveReleasesTheLatestDeferredCapture() throws Exception {
        var storage = new GameStorage();
        var writer = new Object();
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var failed = new CompletableFuture<Exception>();
        var latest = new CompletableFuture<Integer>();
        var captures = new AtomicInteger();
        try {
            SwingUtilities.invokeAndWait(() -> storage.autosave(writer, () -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                captures.incrementAndGet();
                return () -> {
                    entered.countDown();
                    if (!release.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Storage latch timed out");
                    throw new IOException("Fixture write failure");
                };
            }, (value,error) -> failed.complete(error)));
            assertTrue(entered.await(5,TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> {
                for (int i=1;i<=200;i++) {
                    int revision=i;
                    storage.autosave(writer, () -> {
                        captures.incrementAndGet();
                        return () -> revision;
                    }, (value,error) -> {
                        if (error!=null) latest.completeExceptionally(error);
                        else latest.complete(value);
                    });
                }
                assertEquals(2,storage.automaticWork());
                assertEquals(1,captures.get());
            });
            release.countDown();
            assertInstanceOf(IOException.class,failed.get(5,TimeUnit.SECONDS));
            assertEquals(200,latest.get(5,TimeUnit.SECONDS));
            assertEquals(2,captures.get());
        } finally {
            release.countDown();
            SwingUtilities.invokeAndWait(() -> storage.close(() -> {}));
            assertTrue(storage.awaitClosed());
        }
    }
}
