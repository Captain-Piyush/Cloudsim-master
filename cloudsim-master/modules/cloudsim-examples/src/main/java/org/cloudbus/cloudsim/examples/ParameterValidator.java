package org.cloudbus.cloudsim.examples;

/**
 * org.cloudbus.cloudsim.examples.ParameterValidator.java
 * -------------------------------------------------------
 * Run this BEFORE starting either simulation to verify
 * your parameters make sense (no host overload, etc.)
 *
 * Usage:  javac org.cloudbus.cloudsim.examples.ParameterValidator.java SimulationConfig.java
 *         java org.cloudbus.cloudsim.examples.ParameterValidator
 * -------------------------------------------------------
 */
public class ParameterValidator {

    public static void main(String[] args) {
        System.out.println("==============================================");
        System.out.println("   SIMULATION PARAMETER VALIDATION REPORT    ");
        System.out.println("==============================================\n");

        boolean allPassed = true;

        // ---- 1. Check VM capacity vs Host capacity ----
        int totalVmRam   = SimulationConfig.NUM_VMS * SimulationConfig.VM_RAM;
        int totalHostRam = SimulationConfig.NUM_HOSTS * SimulationConfig.HOST_RAM;

        System.out.println("[ HOST vs VM CAPACITY ]");
        System.out.printf("  Total VM RAM needed   : %,d MB%n", totalVmRam);
        System.out.printf("  Total Host RAM avail  : %,d MB%n", totalHostRam);

        if (totalVmRam > totalHostRam) {
            System.out.println("  [FAIL] VMs exceed total host RAM! Reduce NUM_VMS or VM_RAM.");
            allPassed = false;
        } else {
            System.out.printf("  [PASS] RAM headroom    : %,d MB remaining%n", totalHostRam - totalVmRam);
        }

        // ---- 2. Check Container capacity vs Host capacity ----
        int totalContainerRam = SimulationConfig.NUM_CONTAINERS * SimulationConfig.CONTAINER_RAM;

        System.out.println("\n[ HOST vs CONTAINER CAPACITY ]");
        System.out.printf("  Total Container RAM   : %,d MB%n", totalContainerRam);
        System.out.printf("  Total Host RAM avail  : %,d MB%n", totalHostRam);

        if (totalContainerRam > totalHostRam) {
            System.out.println("  [FAIL] Containers exceed total host RAM!");
            allPassed = false;
        } else {
            System.out.printf("  [PASS] RAM headroom    : %,d MB remaining%n", totalHostRam - totalContainerRam);
        }

        // ---- 3. Check MIPS capacity ----
        int totalVmMips   = SimulationConfig.NUM_VMS * SimulationConfig.VM_MIPS;
        int totalHostMips = SimulationConfig.NUM_HOSTS * SimulationConfig.HOST_MIPS * SimulationConfig.HOST_PES;

        System.out.println("\n[ MIPS (CPU POWER) CHECK ]");
        System.out.printf("  Total VM MIPS needed  : %,d%n", totalVmMips);
        System.out.printf("  Total Host MIPS avail : %,d%n", totalHostMips);

        if (totalVmMips > totalHostMips) {
            System.out.println("  [FAIL] Not enough MIPS to run all VMs simultaneously!");
            allPassed = false;
        } else {
            System.out.printf("  [PASS] MIPS headroom   : %,d remaining%n", totalHostMips - totalVmMips);
        }

        // ---- 4. Workload summary ----
        int[] lengths = SimulationConfig.getCloudletLengths();
        int light = 0, medium = 0, heavy = 0;
        long totalMI = 0;
        for (int l : lengths) {
            totalMI += l;
            if (l <= 5000) light++;
            else if (l <= 20000) medium++;
            else heavy++;
        }

        System.out.println("\n[ WORKLOAD DISTRIBUTION ]");
        System.out.printf("  Total cloudlets       : %d%n", SimulationConfig.NUM_CLOUDLETS);
        System.out.printf("  Light tasks  (5K MI)  : %d (%.0f%%)%n", light,  (light  * 100.0 / SimulationConfig.NUM_CLOUDLETS));
        System.out.printf("  Medium tasks (20K MI) : %d (%.0f%%)%n", medium, (medium * 100.0 / SimulationConfig.NUM_CLOUDLETS));
        System.out.printf("  Heavy tasks  (50K MI) : %d (%.0f%%)%n", heavy,  (heavy  * 100.0 / SimulationConfig.NUM_CLOUDLETS));
        System.out.printf("  Total work             : %,d MI%n", totalMI);

        // ---- 5. Overhead comparison ----
        System.out.println("\n[ BOOT OVERHEAD COMPARISON ]");
        System.out.printf("  VM boot time          : %.1f seconds%n", SimulationConfig.VM_BOOT_OVERHEAD);
        System.out.printf("  Container boot time   : %.1f seconds%n", SimulationConfig.CONTAINER_BOOT_OVERHEAD);
        System.out.printf("  Container advantage   : %.1fx faster to start%n",
                SimulationConfig.VM_BOOT_OVERHEAD / SimulationConfig.CONTAINER_BOOT_OVERHEAD);

        // ---- 6. Energy model ----
        System.out.println("\n[ ENERGY MODEL ]");
        System.out.printf("  Max power per host    : %.1f W%n", SimulationConfig.HOST_MAX_POWER);
        System.out.printf("  Idle power per host   : %.1f W%n", SimulationConfig.HOST_IDLE_POWER);
        System.out.printf("  Max total datacenter  : %.1f W (all hosts at 100%%)%n",
                SimulationConfig.HOST_MAX_POWER * SimulationConfig.NUM_HOSTS);

        // ---- 7. Scheduling policy ----
        System.out.println("\n[ SCHEDULING POLICY ]");
        System.out.printf("  Active policy         : %s%n", SimulationConfig.SCHEDULING_POLICY);

        // ---- Final result ----
        System.out.println("\n==============================================");
        if (allPassed) {
            System.out.println("  ALL CHECKS PASSED. Safe to run simulations.");
        } else {
            System.out.println("  SOME CHECKS FAILED. Fix parameters before running.");
        }
        System.out.println("==============================================");
    }
}
