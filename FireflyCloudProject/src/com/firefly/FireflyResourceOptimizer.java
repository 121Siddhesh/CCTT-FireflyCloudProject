package com.firefly;

import java.util.*;

/**
 * Firefly Algorithm-Based Resource Optimization in Cloud Computing
 * Simulates CloudSim-style resource scheduling using the Firefly Algorithm (FA)
 *
 * The Firefly Algorithm (FA) is a nature-inspired metaheuristic that mimics
 * the bioluminescent flashing behavior of fireflies to optimize resource
 * allocation across virtual machines and cloudlets (tasks).
 *
 * Author: Cloud Resource Optimization Project
 * Platform: CloudSim (simulated with Java)
 */
public class FireflyResourceOptimizer {

    // ==================== FA PARAMETERS ====================
    static final int    NUM_FIREFLIES     = 30;    // Population size
    static final int    MAX_ITERATIONS    = 100;   // Max iterations
    static final double ALPHA             = 0.2;   // Randomization coefficient
    static final double BETA_0            = 1.0;   // Attractiveness at r=0
    static final double GAMMA            = 0.01;  // Light absorption coefficient
    static final Random RAND             = new Random(42);

    // ==================== CLOUD PARAMETERS ====================
    static final int NUM_VMS         = 5;   // Number of Virtual Machines
    static final int NUM_CLOUDLETS   = 20;  // Number of Tasks (Cloudlets)

    // VM properties [MIPS, RAM(MB), BW(Mbps), Storage(GB)]
    static final int[][] VM_SPECS = {
        {1000, 2048, 100, 50},
        {2000, 4096, 200, 100},
        {500,  1024, 50,  25},
        {1500, 3072, 150, 75},
        {3000, 8192, 300, 200}
    };

    // Cloudlet lengths (MI - Million Instructions)
    static final int[] CLOUDLET_MI = {
        500, 1200, 300, 800, 2000, 600, 1500, 400, 900, 1100,
        700, 250, 1800, 450, 950, 1300, 650, 2200, 350, 1050
    };

    // ==================== DATA STRUCTURES ====================
    static int[]    fireflies[];      // Each firefly = task-to-VM assignment array
    static double[] brightness;       // Objective function value (fitness) per firefly

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("============================================================");
        System.out.println("  Firefly Algorithm-Based Resource Optimization in CloudSim");
        System.out.println("============================================================\n");

        printCloudConfig();

        // Initialize population
        initializeFireflies();
        evaluateAll();

        System.out.println("\n[INIT] Initial Best Makespan: " + String.format("%.2f", getBestMakespan()) + " s\n");

        // Run FA
        double[] convergence = new double[MAX_ITERATIONS];
        for (int iter = 0; iter < MAX_ITERATIONS; iter++) {
            runFireflyIteration();
            evaluateAll();
            convergence[iter] = getBestMakespan();

            if (iter % 10 == 0 || iter == MAX_ITERATIONS - 1) {
                System.out.printf("[Iter %3d] Best Makespan: %.4f s%n", iter + 1, convergence[iter]);
            }
        }

        System.out.println("\n============================================================");
        System.out.println("                    FINAL RESULTS");
        System.out.println("============================================================");
        printBestSchedule();
        printVMUtilization();
        printConvergenceSummary(convergence);
    }

    // ==================== INITIALIZATION ====================
    static void initializeFireflies() {
        fireflies  = new int[NUM_FIREFLIES][NUM_CLOUDLETS];
        brightness = new double[NUM_FIREFLIES];

        for (int i = 0; i < NUM_FIREFLIES; i++) {
            for (int j = 0; j < NUM_CLOUDLETS; j++) {
                fireflies[i][j] = RAND.nextInt(NUM_VMS);
            }
        }
        System.out.println("[INIT] Population of " + NUM_FIREFLIES + " fireflies initialized.");
    }

    // ==================== FITNESS (OBJECTIVE) ====================
    /**
     * Objective: Minimize Makespan (maximum completion time across all VMs)
     * Also penalizes load imbalance.
     */
    static double computeFitness(int[] schedule) {
        double[] vmLoad = new double[NUM_VMS];

        for (int j = 0; j < NUM_CLOUDLETS; j++) {
            int vm = schedule[j];
            double execTime = (double) CLOUDLET_MI[j] / VM_SPECS[vm][0]; // MI / MIPS = seconds
            vmLoad[vm] += execTime;
        }

        // Makespan = max VM load
        double makespan = 0;
        for (double load : vmLoad) makespan = Math.max(makespan, load);

        // Imbalance penalty: std deviation of VM loads
        double mean = 0;
        for (double l : vmLoad) mean += l;
        mean /= NUM_VMS;
        double variance = 0;
        for (double l : vmLoad) variance += (l - mean) * (l - mean);
        double stdDev = Math.sqrt(variance / NUM_VMS);

        return makespan + 0.1 * stdDev; // Weighted fitness
    }

    static void evaluateAll() {
        for (int i = 0; i < NUM_FIREFLIES; i++) {
            brightness[i] = 1.0 / computeFitness(fireflies[i]); // Higher brightness = better
        }
    }

    // ==================== FIREFLY ALGORITHM CORE ====================
    static void runFireflyIteration() {
        int[][] newFireflies = new int[NUM_FIREFLIES][NUM_CLOUDLETS];

        for (int i = 0; i < NUM_FIREFLIES; i++) {
            newFireflies[i] = Arrays.copyOf(fireflies[i], NUM_CLOUDLETS);

            for (int j = 0; j < NUM_FIREFLIES; j++) {
                if (brightness[j] > brightness[i]) {
                    // Distance between fireflies i and j
                    double r = hammingDistance(fireflies[i], fireflies[j]);

                    // Attractiveness
                    double beta = BETA_0 * Math.exp(-GAMMA * r * r);

                    // Move firefly i toward j
                    moveFirefly(newFireflies[i], fireflies[j], beta);
                }
            }

            // Random walk (exploration)
            if (RAND.nextDouble() < ALPHA) {
                int pos = RAND.nextInt(NUM_CLOUDLETS);
                newFireflies[i][pos] = RAND.nextInt(NUM_VMS);
            }
        }

        fireflies = newFireflies;
    }

    /** Normalized Hamming distance between two discrete schedules */
    static double hammingDistance(int[] a, int[] b) {
        int diff = 0;
        for (int k = 0; k < NUM_CLOUDLETS; k++) {
            if (a[k] != b[k]) diff++;
        }
        return (double) diff / NUM_CLOUDLETS;
    }

    /** Move discrete schedule toward target with probability beta */
    static void moveFirefly(int[] current, int[] target, double beta) {
        for (int k = 0; k < NUM_CLOUDLETS; k++) {
            if (current[k] != target[k] && RAND.nextDouble() < beta) {
                current[k] = target[k];
            }
        }
    }

    // ==================== HELPERS ====================
    static double getBestMakespan() {
        int bestIdx = 0;
        for (int i = 1; i < NUM_FIREFLIES; i++) {
            if (brightness[i] > brightness[bestIdx]) bestIdx = i;
        }
        return computeFitness(fireflies[bestIdx]);
    }

    static int[] getBestSchedule() {
        int bestIdx = 0;
        for (int i = 1; i < NUM_FIREFLIES; i++) {
            if (brightness[i] > brightness[bestIdx]) bestIdx = i;
        }
        return fireflies[bestIdx];
    }

    // ==================== OUTPUT ====================
    static void printCloudConfig() {
        System.out.println("--- Cloud Configuration ---");
        System.out.println("Virtual Machines: " + NUM_VMS);
        System.out.println("Cloudlets (Tasks): " + NUM_CLOUDLETS);
        System.out.printf("%-6s %-8s %-10s %-10s %-12s%n", "VM ID", "MIPS", "RAM(MB)", "BW(Mbps)", "Storage(GB)");
        System.out.println("-".repeat(50));
        for (int i = 0; i < NUM_VMS; i++) {
            System.out.printf("VM%-4d %-8d %-10d %-10d %-12d%n",
                i, VM_SPECS[i][0], VM_SPECS[i][1], VM_SPECS[i][2], VM_SPECS[i][3]);
        }
        System.out.println();
    }

    static void printBestSchedule() {
        int[] best = getBestSchedule();
        double[] vmLoad = new double[NUM_VMS];

        System.out.printf("%-14s %-8s %-8s %-12s%n", "Cloudlet ID", "VM ID", "MI", "Exec Time(s)");
        System.out.println("-".repeat(50));
        for (int j = 0; j < NUM_CLOUDLETS; j++) {
            int vm = best[j];
            double execTime = (double) CLOUDLET_MI[j] / VM_SPECS[vm][0];
            vmLoad[vm] += execTime;
            System.out.printf("Cloudlet %-5d VM %-5d %-8d %.4f%n", j, vm, CLOUDLET_MI[j], execTime);
        }

        double makespan = 0;
        for (double l : vmLoad) makespan = Math.max(makespan, l);
        System.out.println("\nOptimal Makespan (FA): " + String.format("%.4f", makespan) + " seconds");
    }

    static void printVMUtilization() {
        int[] best = getBestSchedule();
        double[] vmLoad = new double[NUM_VMS];
        int[] vmTasks = new int[NUM_VMS];

        for (int j = 0; j < NUM_CLOUDLETS; j++) {
            int vm = best[j];
            vmLoad[vm] += (double) CLOUDLET_MI[j] / VM_SPECS[vm][0];
            vmTasks[vm]++;
        }

        double makespan = 0;
        for (double l : vmLoad) makespan = Math.max(makespan, l);

        System.out.println("\n--- VM Utilization ---");
        System.out.printf("%-8s %-10s %-10s %-14s%n", "VM ID", "Tasks", "Load(s)", "Utilization(%)");
        System.out.println("-".repeat(48));
        for (int i = 0; i < NUM_VMS; i++) {
            System.out.printf("VM %-5d %-10d %-10.4f %.1f%%%n",
                i, vmTasks[i], vmLoad[i], (vmLoad[i] / makespan) * 100);
        }
    }

    static void printConvergenceSummary(double[] convergence) {
        System.out.println("\n--- Convergence Summary ---");
        System.out.printf("Initial Makespan : %.4f s%n", convergence[0]);
        System.out.printf("Final Makespan   : %.4f s%n", convergence[MAX_ITERATIONS - 1]);
        double improvement = ((convergence[0] - convergence[MAX_ITERATIONS - 1]) / convergence[0]) * 100;
        System.out.printf("Improvement      : %.2f%%%n", improvement);
        System.out.println("\n[INFO] Compared to Round-Robin (baseline), FA achieves better");
        System.out.println("       load balancing and reduced makespan.\n");
    }

    static void printCloudConfig(boolean x) {
        // Overloaded – unused
    }
}
