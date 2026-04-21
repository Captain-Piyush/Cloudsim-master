package org.cloudbus.cloudsim.examples;

/**
 * SimulationConfig.java
 * Central configuration shared by org.cloudbus.cloudsim.examples.VmSimulation and ContainerSimulation.
 * Place in: cloudsim-master/modules/cloudsim-examples/src/main/java/org/cloudbus/cloudsim/examples/
 */
public class SimulationConfig {

    // =========================================================
    // HOST SETTINGS (physical machines)
    // =========================================================
    public static final int    NUM_HOSTS     = 5;
    public static final int    HOST_MIPS     = 10000;   // MIPS per core
    public static final int    HOST_PES      = 8;       // cores per host
    public static final int    HOST_RAM      = 16384;   // 16 GB in MB
    public static final long   HOST_STORAGE  = 1000000; // ~1 TB in MB
    public static final int    HOST_BW       = 10000;   // 10 Gbps

    // =========================================================
    // VM SETTINGS
    // =========================================================
    public static final int    NUM_VMS       = 10;
    public static final int    VM_MIPS       = 1000;
    public static final int    VM_PES        = 2;
    public static final int    VM_RAM        = 2048;    // 2 GB
    public static final long   VM_SIZE       = 20000;   // 20 GB disk
    public static final int    VM_BW         = 1000;
    public static final String VM_VMM        = "Xen";
    public static final double VM_BOOT_OVERHEAD = 30.0; // seconds

    // =========================================================
    // CONTAINER SETTINGS (for ContainerSimulation)
    // =========================================================
    public static final int    NUM_CONTAINERS      = 10;
    public static final int    CONTAINER_MIPS      = 1000;
    public static final int    CONTAINER_PES       = 2;
    public static final int    CONTAINER_RAM       = 512;  // 512 MB (4x less than VM)
    public static final int    CONTAINER_BW        = 1000;
    public static final double CONTAINER_BOOT_OVERHEAD = 1.5; // seconds

    // =========================================================
    // CLOUDLET / TASK SETTINGS
    // =========================================================
    public static final int  NUM_CLOUDLETS        = 50;
    public static final int  CLOUDLET_PES         = 1;
    public static final long CLOUDLET_FILE_SIZE   = 300;
    public static final long CLOUDLET_OUTPUT_SIZE = 300;

    // =========================================================
    // ENERGY MODEL
    // =========================================================
    public static final double HOST_MAX_POWER  = 250.0; // Watts at 100% load
    public static final double HOST_IDLE_POWER = 83.3;  // Watts at idle

    // =========================================================
    // OUTPUT
    // =========================================================
    public static final String SCHEDULING_POLICY    = "FIRSTFIT";
    public static final String OUTPUT_PATH          = "./results/";
    public static final String VM_RESULT_FILE       = "vm_results.csv";
    public static final String CONTAINER_RESULT_FILE = "container_results.csv";

    // =========================================================
    // WORKLOAD: 30% light | 40% medium | 30% heavy
    // =========================================================
    public static int[] getCloudletLengths() {
        int[] lengths = new int[NUM_CLOUDLETS];
        for (int i = 0; i < NUM_CLOUDLETS; i++) {
            if (i < NUM_CLOUDLETS * 0.3)       lengths[i] = 5000;   // light
            else if (i < NUM_CLOUDLETS * 0.7)  lengths[i] = 20000;  // medium
            else                               lengths[i] = 50000;  // heavy
        }
        return lengths;
    }

    private SimulationConfig() {}
}