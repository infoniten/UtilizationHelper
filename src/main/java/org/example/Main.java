package org.example;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Main {
    private static CPULoadGenerator cpuLoadGenerator;
    private static RAMAllocator ramAllocator;
    private static ScheduledExecutorService monitoringService;

    public static void main(String[] args) {
        Properties config = loadConfiguration();

        int cpuCores = Integer.parseInt(config.getProperty("cpu.cores", "2"));
        int cpuUsagePercent = Integer.parseInt(config.getProperty("cpu.usage.percent", "50"));
        int ramUsageMB = Integer.parseInt(config.getProperty("ram.usage.mb", "512"));
        int durationMinutes = Integer.parseInt(config.getProperty("duration.minutes", "5"));
        int monitoringIntervalSeconds = Integer.parseInt(config.getProperty("monitoring.interval.seconds", "5"));

        System.out.println("=== Utilization Helper Started ===");
        System.out.println("Configuration:");
        System.out.println("  CPU Cores: " + cpuCores);
        System.out.println("  CPU Usage Target: " + cpuUsagePercent + "%");
        System.out.println("  RAM Usage Target: " + ramUsageMB + " MB");
        System.out.println("  Duration: " + durationMinutes + " minutes");
        System.out.println("  Monitoring Interval: " + monitoringIntervalSeconds + " seconds");
        System.out.println("=====================================\n");

        ramAllocator = new RAMAllocator(ramUsageMB);
        ramAllocator.allocate();

        cpuLoadGenerator = new CPULoadGenerator(cpuCores, cpuUsagePercent);
        cpuLoadGenerator.start();

        startMonitoring(monitoringIntervalSeconds);

        Runtime.getRuntime().addShutdownHook(new Thread(Main::cleanup));

        if (durationMinutes > 0) {
            try {
                System.out.println("\nRunning for " + durationMinutes + " minutes...");
                Thread.sleep(durationMinutes * 60 * 1000L);
            } catch (InterruptedException e) {
                System.out.println("Interrupted!");
            }
            cleanup();
            System.exit(0);
        } else {
            System.out.println("\nRunning indefinitely. Press Ctrl+C to stop...");
            while (true) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    break;
                }
            }
        }
    }

    private static Properties loadConfiguration() {
        Properties props = new Properties();

        // First, try to load from external file next to JAR
        java.io.File externalConfig = new java.io.File("application.properties");
        if (externalConfig.exists()) {
            try (java.io.FileInputStream fis = new java.io.FileInputStream(externalConfig)) {
                props.load(fis);
                System.out.println("Configuration loaded from external application.properties");
                return props;
            } catch (IOException e) {
                System.err.println("Error loading external configuration: " + e.getMessage());
            }
        }

        // If external file not found, load from resources inside JAR
        try (InputStream input = Main.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (input != null) {
                props.load(input);
                System.out.println("Configuration loaded from internal application.properties");
            } else {
                System.out.println("application.properties not found, using defaults");
                setDefaults(props);
            }
        } catch (IOException e) {
            System.err.println("Error loading configuration: " + e.getMessage());
            setDefaults(props);
        }
        return props;
    }

    private static void setDefaults(Properties props) {
        props.setProperty("cpu.cores", "2");
        props.setProperty("cpu.usage.percent", "50");
        props.setProperty("ram.usage.mb", "512");
        props.setProperty("duration.minutes", "5");
        props.setProperty("monitoring.interval.seconds", "5");
    }

    private static void startMonitoring(int intervalSeconds) {
        monitoringService = Executors.newScheduledThreadPool(1);

        monitoringService.scheduleAtFixedRate(() -> {
            Runtime runtime = Runtime.getRuntime();
            long totalMemory = runtime.totalMemory();
            long freeMemory = runtime.freeMemory();
            long usedMemory = (totalMemory - freeMemory) / (1024 * 1024);

            System.out.printf("[Monitor] Memory Used: %d MB, Allocated RAM: %d MB%n",
                    usedMemory,
                    ramAllocator != null ? ramAllocator.getAllocatedMB() : 0);
        }, 0, intervalSeconds, TimeUnit.SECONDS);
    }

    private static void cleanup() {
        System.out.println("\n=== Cleaning up resources ===");

        if (monitoringService != null) {
            monitoringService.shutdownNow();
        }

        if (cpuLoadGenerator != null) {
            cpuLoadGenerator.stop();
        }

        if (ramAllocator != null) {
            ramAllocator.release();
        }

        System.out.println("=== Utilization Helper Stopped ===");
    }
}