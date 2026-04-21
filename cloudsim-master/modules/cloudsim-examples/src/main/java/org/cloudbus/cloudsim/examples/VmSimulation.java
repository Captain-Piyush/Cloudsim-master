package org.cloudbus.cloudsim.examples;

import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.provisioners.*;

import java.io.FileWriter;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.*;

/**
 * org.cloudbus.cloudsim.examples.VmSimulation.java
 * -------------------------------------------------------
 * VM-Based Scheduling Simulation using CloudSim (current master)
 *
 * API FIXES applied (all confirmed from official CloudSim examples):
 *   OLD                          NEW (correct)
 *   broker.submitVmList()     -> broker.submitGuestList()
 *   c.getCloudletStatus()     -> c.getStatus()
 *   Cloudlet.SUCCESS          -> Cloudlet.CloudletStatus.SUCCESS
 *   c.getVmId()               -> c.getGuestId()
 *   c.getFinishTime()         -> c.getExecFinishTime()
 *
 * Compile:
 *   javac -cp cloudsim-3.0.3.jar:. SimulationConfig.java org.cloudbus.cloudsim.examples.VmSimulation.java
 *
 * Run:
 *   java -cp cloudsim-3.0.3.jar:. org.cloudbus.cloudsim.examples.VmSimulation
 *
 * Windows (swap : for ;):
 *   javac -cp cloudsim-3.0.3.jar;. SimulationConfig.java org.cloudbus.cloudsim.examples.VmSimulation.java
 *   java  -cp cloudsim-3.0.3.jar;. org.cloudbus.cloudsim.examples.VmSimulation
 * -------------------------------------------------------
 */
public class VmSimulation {

    private static List<Cloudlet> cloudletList;
    private static List<Vm>       vmList;

    // Metrics collected after simulation
    private static double totalMakespan       = 0;
    private static double totalExecutionTime  = 0;
    private static double totalWaitTime       = 0;
    private static double totalCpuUtilization = 0;
    private static double totalEnergyConsumed = 0;
    private static int    successfulCloudlets = 0;

    // -------------------------------------------------------
    // MAIN
    // -------------------------------------------------------
    public static void main(String[] args) {

        System.out.println("======================================================");
        System.out.println("        VM-BASED SCHEDULING SIMULATION                ");
        System.out.println("        CloudSim | OpenStack Model                    ");
        System.out.println("======================================================\n");

        try {
            // PHASE 1: Initialize
            CloudSim.init(1, Calendar.getInstance(), false);
            System.out.println("[INIT] CloudSim initialized.");

            // PHASE 2: Datacenter
            Datacenter datacenter = createDatacenter("OpenStack-Datacenter");
            System.out.printf("[DATACENTER] %s | Hosts: %d | RAM/host: %,d MB | Cores: %d%n",
                    datacenter.getName(),
                    SimulationConfig.NUM_HOSTS,
                    SimulationConfig.HOST_RAM,
                    SimulationConfig.HOST_PES);

            // PHASE 3: Broker
            DatacenterBroker broker = new DatacenterBroker("VM-Broker");
            int brokerId = broker.getId();
            System.out.println("[BROKER] Created. Policy: " + SimulationConfig.SCHEDULING_POLICY);

            // PHASE 4: VMs — FIX: submitGuestList not submitVmList
            vmList = createVmList(brokerId);
            broker.submitGuestList(vmList);
            System.out.printf("[VMs] %d submitted | RAM: %d MB | Cores: %d | MIPS: %d%n",
                    vmList.size(), SimulationConfig.VM_RAM,
                    SimulationConfig.VM_PES, SimulationConfig.VM_MIPS);

            // PHASE 5: Cloudlets
            cloudletList = createCloudletList(brokerId);
            broker.submitCloudletList(cloudletList);
            System.out.printf("[CLOUDLETS] %d tasks | 30%% light / 40%% medium / 30%% heavy%n",
                    cloudletList.size());

            // PHASE 6: Run
            System.out.println("\n[SIM] Starting...");
            long wallStart = System.currentTimeMillis();
            CloudSim.startSimulation();
            System.out.printf("[SIM] Done in %d ms%n", System.currentTimeMillis() - wallStart);

            // PHASE 7: Collect
            List<Cloudlet> finished = broker.getCloudletReceivedList();
            CloudSim.stopSimulation();

            // PHASE 8: Output
            printResults(finished);
            saveResultsToCsv(finished);

        } catch (Exception e) {
            System.err.println("[ERROR] " + e.getMessage());
            e.printStackTrace();
        }
    }


    // =========================================================
    // CREATE DATACENTER
    // =========================================================
    private static Datacenter createDatacenter(String name) throws Exception {

        List<Host> hostList = new ArrayList<>();

        for (int i = 0; i < SimulationConfig.NUM_HOSTS; i++) {
            List<Pe> peList = new ArrayList<>();
            for (int j = 0; j < SimulationConfig.HOST_PES; j++) {
                peList.add(new Pe(j, new PeProvisionerSimple(SimulationConfig.HOST_MIPS)));
            }
            hostList.add(new Host(
                    i,
                    new RamProvisionerSimple(SimulationConfig.HOST_RAM),
                    new BwProvisionerSimple(SimulationConfig.HOST_BW),
                    SimulationConfig.HOST_STORAGE,
                    peList,
                    new VmSchedulerTimeShared(peList)
            ));
        }

        DatacenterCharacteristics characteristics = new DatacenterCharacteristics(
                "x86", "Linux", "KVM",
                hostList,
                5.5,    // IST timezone
                0.001,  // cost/CPU-sec
                0.0005, // cost/MB-RAM
                0.0001, // cost/MB-storage
                0.0     // cost/Mbps-BW
        );

        return new Datacenter(name, characteristics,
                new VmAllocationPolicySimple(hostList),
                new LinkedList<>(), 0);
    }


    // =========================================================
    // CREATE VM LIST
    // =========================================================
    private static List<Vm> createVmList(int brokerId) {
        List<Vm> list = new ArrayList<>();
        for (int i = 0; i < SimulationConfig.NUM_VMS; i++) {
            list.add(new Vm(
                    i, brokerId,
                    SimulationConfig.VM_MIPS,
                    SimulationConfig.VM_PES,
                    SimulationConfig.VM_RAM,
                    SimulationConfig.VM_BW,
                    SimulationConfig.VM_SIZE,
                    SimulationConfig.VM_VMM,
                    new CloudletSchedulerTimeShared()
            ));
        }
        return list;
    }


    // =========================================================
    // CREATE CLOUDLET LIST
    // =========================================================
    private static List<Cloudlet> createCloudletList(int brokerId) {
        List<Cloudlet> list = new ArrayList<>();
        int[] lengths = SimulationConfig.getCloudletLengths();
        UtilizationModel utilization = new UtilizationModelFull();

        for (int i = 0; i < SimulationConfig.NUM_CLOUDLETS; i++) {
            Cloudlet cl = new Cloudlet(
                    i, lengths[i],
                    SimulationConfig.CLOUDLET_PES,
                    SimulationConfig.CLOUDLET_FILE_SIZE,
                    SimulationConfig.CLOUDLET_OUTPUT_SIZE,
                    utilization, utilization, utilization
            );
            cl.setUserId(brokerId);
            list.add(cl);
        }
        return list;
    }


    // =========================================================
    // PRINT RESULTS
    // =========================================================
    private static void printResults(List<Cloudlet> cloudlets) {
        DecimalFormat df = new DecimalFormat("###.##");

        System.out.println();
        System.out.println("====================================================================");
        System.out.println("                 VM SIMULATION -- TASK RESULTS                     ");
        System.out.println("--------------------------------------------------------------------");
        System.out.printf("%-8s %-8s %-10s %-14s %-12s %-12s%n",
                "Task ID", "VM ID", "Status", "Start Time", "End Time", "Exec Time");
        System.out.println("--------------------------------------------------------------------");

        double earliestStart = Double.MAX_VALUE;
        double latestFinish  = -Double.MAX_VALUE;

        for (Cloudlet c : cloudlets) {

            // FIX 1: c.getStatus() instead of c.getCloudletStatus()
            // FIX 2: Cloudlet.CloudletStatus.SUCCESS instead of Cloudlet.SUCCESS
            if (c.getStatus() == Cloudlet.CloudletStatus.SUCCESS) {
                successfulCloudlets++;

                double execTime   = c.getActualCPUTime();
                double startTime  = c.getExecStartTime();

                // FIX 3: getExecFinishTime() instead of getFinishTime()
                double finishTime = c.getExecFinishTime();

                // FIX 4: getGuestId() instead of getVmId()
                int guestId = c.getGuestId();

                double waitTime = Math.max(0, startTime - c.getSubmissionTime());
                totalExecutionTime += execTime;
                totalWaitTime      += waitTime;

                if (startTime  < earliestStart) earliestStart = startTime;
                if (finishTime > latestFinish)  latestFinish  = finishTime;

                System.out.printf("%-8d %-8d %-10s %-14s %-12s %-12s%n",
                        c.getCloudletId(), guestId, "SUCCESS",
                        df.format(startTime), df.format(finishTime), df.format(execTime));

            } else {
                System.out.printf("%-8d %-8d %-10s %-14s %-12s %-12s%n",
                        c.getCloudletId(), c.getGuestId(), "FAILED", "-", "-", "-");
            }
        }

        System.out.println("====================================================================");

        // Derived metrics
        totalMakespan = (latestFinish == -Double.MAX_VALUE) ? 0 : latestFinish - earliestStart;
        double avgExec = successfulCloudlets > 0 ? totalExecutionTime / successfulCloudlets : 0;
        double avgWait = successfulCloudlets > 0 ? totalWaitTime / successfulCloudlets : 0;

        totalCpuUtilization = (SimulationConfig.NUM_VMS > 0 && totalMakespan > 0)
                ? Math.min(100.0, (totalExecutionTime / (SimulationConfig.NUM_VMS * totalMakespan)) * 100)
                : 0;

        double utilRatio    = totalCpuUtilization / 100.0;
        double powerPerHost = SimulationConfig.HOST_IDLE_POWER
                + (SimulationConfig.HOST_MAX_POWER - SimulationConfig.HOST_IDLE_POWER) * utilRatio;
        totalEnergyConsumed = powerPerHost * SimulationConfig.NUM_HOSTS * totalMakespan;

        System.out.println();
        System.out.println("====================================================================");
        System.out.println("                 VM SIMULATION -- SUMMARY                          ");
        System.out.println("====================================================================");
        System.out.printf("  Tasks Submitted         : %d%n",    SimulationConfig.NUM_CLOUDLETS);
        System.out.printf("  Tasks Completed (OK)    : %d%n",    successfulCloudlets);
        System.out.printf("  Tasks Failed            : %d%n",    cloudlets.size() - successfulCloudlets);
        System.out.println("--------------------------------------------------------------------");
        System.out.printf("  Makespan                : %s s%n",  df.format(totalMakespan));
        System.out.printf("  Avg Execution Time      : %s s%n",  df.format(avgExec));
        System.out.printf("  Avg Wait Time           : %s s%n",  df.format(avgWait));
        System.out.println("--------------------------------------------------------------------");
        System.out.printf("  CPU Utilization         : %s %%%n", df.format(totalCpuUtilization));
        System.out.printf("  Energy Consumed         : %s J%n",  df.format(totalEnergyConsumed));
        System.out.println("--------------------------------------------------------------------");
        System.out.printf("  VM Boot Overhead Total  : %s s%n",
                df.format(SimulationConfig.NUM_VMS * SimulationConfig.VM_BOOT_OVERHEAD));
        System.out.printf("  RAM per VM              : %d MB%n", SimulationConfig.VM_RAM);
        System.out.printf("  Total VM RAM Used       : %d MB%n",
                SimulationConfig.NUM_VMS * SimulationConfig.VM_RAM);
        System.out.println("====================================================================");
    }


    // =========================================================
    // SAVE TO CSV
    // =========================================================
    private static void saveResultsToCsv(List<Cloudlet> cloudlets) {
        new java.io.File(SimulationConfig.OUTPUT_PATH).mkdirs();
        String path = SimulationConfig.OUTPUT_PATH + SimulationConfig.VM_RESULT_FILE;

        try (FileWriter fw = new FileWriter(path)) {
            fw.write("task_id,vm_id,status,start_time,finish_time,exec_time,wait_time,length_mi\n");

            for (Cloudlet c : cloudlets) {
                boolean success = (c.getStatus() == Cloudlet.CloudletStatus.SUCCESS);
                double waitTime = Math.max(0, c.getExecStartTime() - c.getSubmissionTime());
                fw.write(String.format("%d,%d,%s,%.4f,%.4f,%.4f,%.4f,%d%n",
                        c.getCloudletId(),
                        c.getGuestId(),                         // FIX: getGuestId()
                        success ? "SUCCESS" : "FAILED",
                        c.getExecStartTime(),
                        c.getExecFinishTime(),                  // FIX: getExecFinishTime()
                        c.getActualCPUTime(),
                        waitTime,
                        c.getCloudletLength()));
            }

            double avgExec = successfulCloudlets > 0 ? totalExecutionTime / successfulCloudlets : 0;
            double avgWait = successfulCloudlets > 0 ? totalWaitTime / successfulCloudlets : 0;

            fw.write("\n#SUMMARY\n");
            fw.write("metric,value\n");
            fw.write("simulation_type,VM\n");
            fw.write(String.format("num_hosts,%d%n",                SimulationConfig.NUM_HOSTS));
            fw.write(String.format("num_vms,%d%n",                  SimulationConfig.NUM_VMS));
            fw.write(String.format("num_cloudlets,%d%n",            SimulationConfig.NUM_CLOUDLETS));
            fw.write(String.format("successful_cloudlets,%d%n",     successfulCloudlets));
            fw.write(String.format("makespan,%.4f%n",               totalMakespan));
            fw.write(String.format("avg_exec_time,%.4f%n",          avgExec));
            fw.write(String.format("avg_wait_time,%.4f%n",          avgWait));
            fw.write(String.format("cpu_utilization_pct,%.4f%n",    totalCpuUtilization));
            fw.write(String.format("energy_consumed_joules,%.4f%n", totalEnergyConsumed));
            fw.write(String.format("ram_per_unit_mb,%d%n",          SimulationConfig.VM_RAM));
            fw.write(String.format("total_ram_used_mb,%d%n",
                    SimulationConfig.NUM_VMS * SimulationConfig.VM_RAM));
            fw.write(String.format("boot_overhead_per_unit_sec,%.1f%n", SimulationConfig.VM_BOOT_OVERHEAD));
            fw.write(String.format("total_boot_overhead_sec,%.1f%n",
                    SimulationConfig.NUM_VMS * SimulationConfig.VM_BOOT_OVERHEAD));
            fw.write(String.format("scheduling_policy,%s%n",        SimulationConfig.SCHEDULING_POLICY));

            System.out.println("\n[CSV] Saved to: " + path);

        } catch (IOException e) {
            System.err.println("[ERROR] Could not write CSV: " + e.getMessage());
        }
    }
}