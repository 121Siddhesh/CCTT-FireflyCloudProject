package com.firefly;

import java.util.*;

/**
 * Baseline Schedulers for Comparison with Firefly Algorithm
 * Implements Round Robin and Random scheduling to benchmark FA performance.
 */
public class BaselineSchedulers {

    static final int NUM_VMS       = 5;
    static final int NUM_CLOUDLETS = 20;

    static final int[][] VM_SPECS = {
        {1000, 2048, 100, 50},
        {2000, 4096, 200, 100},
        {500,  1024, 50,  25},
        {1500, 3072, 150, 75},
        {3000, 8192, 300, 200}
    };

    static final int[] CLOUDLET_MI = {
        500, 1200, 300, 800, 2000, 600, 1500, 400, 900, 1100,
        700, 250, 1800, 450, 950, 1300, 650, 2200, 350, 1050
    };

    public static void main(String[] args) {
        System.out.println("=== Baseline Scheduler Comparison ===\n");

        double rrMakespan  = roundRobin();
        double rndMakespan = randomSchedule();

        System.out.printf("Round Robin Makespan : %.4f s%n", rrMakespan);
        System.out.printf("Random    Makespan   : %.4f s%n", rndMakespan);
        System.out.println("\n[Run FireflyResourceOptimizer.java to see FA result & comparison]");
    }

    static double computeMakespan(int[] schedule) {
        double[] vmLoad = new double[NUM_VMS];
        for (int j = 0; j < NUM_CLOUDLETS; j++) {
            int vm = schedule[j];
            vmLoad[vm] += (double) CLOUDLET_MI[j] / VM_SPECS[vm][0];
        }
        double max = 0;
        for (double l : vmLoad) max = Math.max(max, l);
        return max;
    }

    static double roundRobin() {
        int[] schedule = new int[NUM_CLOUDLETS];
        for (int j = 0; j < NUM_CLOUDLETS; j++) schedule[j] = j % NUM_VMS;
        return computeMakespan(schedule);
    }

    static double randomSchedule() {
        Random r = new Random(99);
        int[] schedule = new int[NUM_CLOUDLETS];
        for (int j = 0; j < NUM_CLOUDLETS; j++) schedule[j] = r.nextInt(NUM_VMS);
        return computeMakespan(schedule);
    }
}
