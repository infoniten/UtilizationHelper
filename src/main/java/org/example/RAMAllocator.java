package org.example;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class RAMAllocator {
    private final int targetUsageMB;
    private final List<byte[]> memoryChunks = new ArrayList<>();
    private static final int CHUNK_SIZE_MB = 10;
    private static final int BYTES_PER_MB = 1024 * 1024;

    public RAMAllocator(int targetUsageMB) {
        this.targetUsageMB = targetUsageMB;
    }

    public void allocate() {
        if (!memoryChunks.isEmpty()) {
            System.out.println("Memory already allocated");
            return;
        }

        int chunksNeeded = targetUsageMB / CHUNK_SIZE_MB;
        int remainingMB = targetUsageMB % CHUNK_SIZE_MB;

        Random random = new Random();

        try {
            for (int i = 0; i < chunksNeeded; i++) {
                byte[] chunk = new byte[CHUNK_SIZE_MB * BYTES_PER_MB];
                for (int j = 0; j < chunk.length; j += 1024) {
                    chunk[j] = (byte) random.nextInt(256);
                }
                memoryChunks.add(chunk);
            }

            if (remainingMB > 0) {
                byte[] chunk = new byte[remainingMB * BYTES_PER_MB];
                for (int j = 0; j < chunk.length; j += 1024) {
                    chunk[j] = (byte) random.nextInt(256);
                }
                memoryChunks.add(chunk);
            }

            System.out.println("Allocated " + targetUsageMB + " MB of RAM in " + memoryChunks.size() + " chunks");

            Thread keepAliveThread = new Thread(() -> {
                Random rand = new Random();
                while (!memoryChunks.isEmpty()) {
                    try {
                        for (byte[] chunk : memoryChunks) {
                            if (chunk != null && chunk.length > 0) {
                                int index = rand.nextInt(chunk.length);
                                chunk[index] = (byte) rand.nextInt(256);
                            }
                        }
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            });
            keepAliveThread.setDaemon(true);
            keepAliveThread.setName("RAM-KeepAlive-Thread");
            keepAliveThread.start();

        } catch (OutOfMemoryError e) {
            System.err.println("Unable to allocate " + targetUsageMB + " MB. Out of memory!");
            release();
        }
    }

    public void release() {
        memoryChunks.clear();
        System.gc();
        System.out.println("Released allocated memory");
    }

    public int getAllocatedMB() {
        long totalBytes = memoryChunks.stream()
                .mapToLong(chunk -> chunk.length)
                .sum();
        return (int) (totalBytes / BYTES_PER_MB);
    }
}