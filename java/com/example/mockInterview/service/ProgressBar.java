package com.example.mockInterview.service;

public class ProgressBar {

    private final int barWidth;
    private volatile long total; // Make total volatile to see updates across threads

    public ProgressBar(int barWidth) {
        this.barWidth = barWidth;
        this.total = -1; // Initial state: total is unknown
        System.out.println();
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public synchronized void update(long current) {
        if (total <= 0) {
            return; // Cannot display progress yet
        }

        // Calculate update interval based on total
        long updateInterval = total / barWidth;
        if (updateInterval <= 0) { // Avoid division by zero for very large barWidth or small total
            updateInterval = 1;
        }

        if (current % updateInterval == 0 || current >= total) {
            double progress = (double) current / total;
            int progressWidth = (int) (barWidth * progress);
            System.out.print("\r[");
            for (int i = 0; i < barWidth; i++) {
                if (i < progressWidth) {
                    System.out.print("=");
                } else if (i == progressWidth) {
                    System.out.print(">");
                } else {
                    System.out.print(" ");
                }
            }
            System.out.printf("] %.2f%% (%d/%d)", progress * 100, current, total);
            if (current >= total) {
                System.out.println("\n");
            }
        }
    }
}