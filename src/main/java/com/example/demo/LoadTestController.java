package com.example.demo;


import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.concurrent.*;

@RestController
@RequestMapping("/load")
public class LoadTestController {

    // Store allocated memory to avoid GC clearing it
    private final List<byte[]> memoryHolder = new ArrayList<>();

    // CPU Executor
    private final ExecutorService cpuExecutor = Executors.newFixedThreadPool(4);

    /**
     * Generate CPU Stress
     * Example: /load/cpu?duration=10
     */
    @GetMapping("/cpu")
    public String cpuStress(@RequestParam(defaultValue = "5") int duration) {
        long endTime = System.currentTimeMillis() + (duration * 1000);

        for (int i = 0; i < 4; i++) {
            cpuExecutor.submit(() -> {
                while (System.currentTimeMillis() < endTime) {
                    Math.sqrt(Math.random() * 10000); // Busy loop
                }
            });
        }

        return "CPU stress started for " + duration + " seconds";
    }

    /**
     * Allocate memory
     * Example: /load/memory?mb=100
     */
    @GetMapping("/memory")
    public String memoryStress(@RequestParam(defaultValue = "50") int mb) {
        int size = mb * 1024 * 1024; // MB → bytes
        byte[] block = new byte[size];
        memoryHolder.add(block);

        return "Allocated " + mb + "MB RAM. Total blocks: " + memoryHolder.size();
    }

    /**
     * Clear allocated memory
     */
    @GetMapping("/memory/clear")
    public String clearMemory() {
        memoryHolder.clear();
        System.gc();
        return "Memory cleared!";
    }
}