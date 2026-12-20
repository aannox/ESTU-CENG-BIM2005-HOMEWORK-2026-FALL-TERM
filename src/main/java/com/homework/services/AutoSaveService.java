package com.homework.services;

import com.homework.repositories.Repository;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class AutoSaveService implements AutoCloseable {

    private final List<? extends Repository<?, ?>> repositories;
    private final ScheduledExecutorService scheduler =  Executors.newSingleThreadScheduledExecutor(
            r -> {
                var thread = new Thread(r, "auto-save");
                thread.setDaemon(true);
                return thread;
            });

    public AutoSaveService(List<? extends Repository<?, ?>> repositories, long period ) {
        this.repositories = repositories;
        scheduler.scheduleAtFixedRate(this::flushAll, period, period, TimeUnit.SECONDS);
    }

    private void flushAll() {
        for (var repository : repositories) {
            try {
                repository.flush();
            } catch (RuntimeException e) {
                System.err.println("Auto-save failed: " + e.getMessage());
            }
        }
    }

    @Override
    public void close() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        flushAll();
    }
}
