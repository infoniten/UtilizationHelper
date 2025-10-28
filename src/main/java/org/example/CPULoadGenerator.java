package org.example;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class CPULoadGenerator {
    private final int cores;
    private final int targetUsagePercent;
    private final List<Thread> threads = new ArrayList<>();
    private final AtomicBoolean running = new AtomicBoolean(false);

    public CPULoadGenerator(int cores, int targetUsagePercent) {
        this.cores = cores;
        this.targetUsagePercent = Math.min(100, Math.max(0, targetUsagePercent));
    }

    public void start() {
        if (running.get()) {
            return;
        }

        running.set(true);

        for (int i = 0; i < cores; i++) {
            Thread thread = new Thread(() -> {
                while (running.get()) {
                    long workTime = targetUsagePercent;
                    long sleepTime = 100 - targetUsagePercent;

                    long startTime = System.nanoTime();
                    while ((System.nanoTime() - startTime) < workTime * 1_000_000) {
                        Math.sqrt(Math.random() * 1000000);
                    }

                    if (sleepTime > 0) {
                        try {
                            Thread.sleep(sleepTime);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                }
            });
            thread.setName("CPU-Load-Thread-" + i);
            thread.start();
            threads.add(thread);
        }

        System.out.println("CPU load generator started with " + cores + " threads at " + targetUsagePercent + "% target usage");
    }

    public void stop() {
        running.set(false);
        for (Thread thread : threads) {
            try {
                thread.join(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        threads.clear();
        System.out.println("CPU load generator stopped");
    }
}