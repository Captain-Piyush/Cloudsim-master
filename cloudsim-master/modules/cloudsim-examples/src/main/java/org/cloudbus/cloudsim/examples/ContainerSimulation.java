package org.cloudbus.cloudsim.examples;

import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.provisioners.*;

import java.io.FileWriter;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.*;

/**
 * ContainerSimulation.java
 * -------------------------------------------------------
 * Container-Based Scheduling Simulation using CloudSim.
 *
 * Simulates containers instead of VMs. Key differences:
 *   - Much lower RAM per unit (512 MB vs 2048 MB for VMs)
 *   - Much faster boot time (1.5s vs 30s for VMs)
 *   - Same workload as VmSimulation for fair comparison
 *
 * Since CloudSim does not have a native Container class in the
 * base package, we simulate containers as lightweight VMs with
 * reduced RAM and a container-aware label. This is the standard
 * approach used in research papers comparing VM vs container
 * scheduling in CloudSim.
 *
 * Place this file in:
 *   cloudsim-master/modules/cloudsim-examples/src/main/java/
 *                   org/cloudbus/cloudsim/examples/
 *
 * Run AFTER VmSimulation so you can compare both CSVs.
 * -------------------------------------------------------
 */
public class ContainerSimulation {

    private static List<Cloudlet> cloudletList;
    private static List<Vm>       containerList; // containers modelled as lightweight VMs

    // Metrics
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
        System.out.println("     CONTAINER-BASED SCHEDULING SIMULATION            ");
        System.out.println("     CloudSim | OpenStack + Docker Model              ");
        System.out.println("======================================================\n");

        try {
            // PHASE 1: Initialize CloudSim
            CloudSim.init(1, Calendar.getInstance(), false);
            System.out.println("[INIT] CloudSim initialized.");

            // PHASE 2: Create Datacenter
            Datacenter datacenter = createDatacenter("OpenStack-Container-Datacenter");
            System.out.printf("[DATACENTER] %s | Hosts: %d | RAM/host: %,d MB | Cores: %d%n",
                    datacenter.getName(),
                    SimulationConfig.NUM_HOSTS,
                    SimulationConfig.HOST_RAM,
                    SimulationConfig.HOST_PES);

            // PHASE 3: Create Broker
            DatacenterBroker broker = new DatacenterBroker("Container-Broker");
            int brokerId = broker.getId();
            System.out.println("[BROKER] Created. Policy: " + SimulationConfig.SCHEDULING_POLICY);

            // PHASE 4: Create & Submit Containers (as lightweight VMs)
            containerList = createContainerList(brokerId);
            broker.submitGuestList(containerList);
            System.out.printf("[CONTAINERS] %d submitted | RAM: %d MB | Cores: %d | MIPS: %d%n",
                    containerList.size(),
                    SimulationConfig.CONTAINER_RAM,
                    SimulationConfig.CONTAINER_PES,
                    SimulationConfig.CONTAINER_MIPS);
            System.out.printf("             (vs VM RAM: %d MB — containers use %.0fx less memory)%n",
                    SimulationConfig.VM_RAM,
                    (double) SimulationConfig.VM_RAM / SimulationConfig.CONTAINER_RAM);

            // PHASE 5: Create & Submit Cloudlets (SAME workload as VM simulation)
            cloudletList = createCloudletList(brokerId);
            broker.submitCloudletList(cloudletList);
            System.out.printf("[CLOUDLETS] %d tasks | 30%% light / 40%% medium / 30%% heavy%n",
                    cloudletList.size());

            // PHASE 6: Run Simulation
            System.out.println("\n[SIM] Starting...");
            long wallStart = System.currentTimeMillis();
            CloudSim.startSimulation();
            System.out.printf("[SIM] Done in %d ms%n", System.currentTimeMillis() - wallStart);

            // PHASE 7: Collect Results
            List<Cloudlet> finished = broker.getCloudletReceivedList();
            CloudSim.stopSimulation();

            // PHASE 8: Print & Save
            printResults(finished);
            saveResultsToCsv(finished);
            printComparison();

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
                "x86", "Linux", "Docker", // Docker as the container runtime
                hostList,
                5.5,    // IST timezone
                0.001,
                0.0005,
                0.0001,
                0.0
        );

        return new Datacenter(name, characteristics,
                new VmAllocationPolicySimple(hostList),
                new LinkedList<>(), 0);
    }


    // =========================================================
    // CREATE CONTAINER LIST
    // Containers are modelled as lightweight VMs:
    //   - Same MIPS and cores as VMs (same processing power)
    //   - 4x LESS RAM (512 MB vs 2048 MB)
    //   - Share the host kernel — no hypervisor overhead
    // =========================================================
    private static List<Vm> createContainerList(int brokerId) {
        List<Vm> list = new ArrayList<>();
        for (int i = 0; i < SimulationConfig.NUM_CONTAINERS; i++) {
            list.add(new Vm(
                    i, brokerId,
                    SimulationConfig.CONTAINER_MIPS,  // same speed as VM
                    SimulationConfig.CONTAINER_PES,   // same cores as VM
                    SimulationConfig.CONTAINER_RAM,   // 512 MB — 4x less than VM
                    SimulationConfig.CONTAINER_BW,
                    1000L,                            // smaller disk — no full OS image
                    "Docker",                         // container runtime label
                    new CloudletSchedulerTimeShared()
            ));
        }
        return list;
    }


    // =========================================================
    // CREATE CLOUDLET LIST  (identical to VmSimulation)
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
        System.out.println("              CONTAINER SIMULATION -- TASK RESULTS                  ");
        System.out.println("--------------------------------------------------------------------");
        System.out.printf("%-8s %-12s %-10s %-14s %-12s %-12s%n",
                "Task ID", "Container ID", "Status", "Start Time", "End Time", "Exec Time");
        System.out.println("--------------------------------------------------------------------");

        double earliestStart = Double.MAX_VALUE;
        double latestFinish  = -Double.MAX_VALUE;

        for (Cloudlet c : cloudlets) {
            if (c.getStatus() == Cloudlet.CloudletStatus.SUCCESS) {
                successfulCloudlets++;

                double execTime   = c.getActualCPUTime();
                double startTime  = c.getExecStartTime();
                double finishTime = c.getExecFinishTime();
                int    containerId = c.getGuestId();
                double waitTime   = Math.max(0, startTime - c.getSubmissionTime());

                totalExecutionTime += execTime;
                totalWaitTime      += waitTime;
                if (startTime  < earliestStart) earliestStart = startTime;
                if (finishTime > latestFinish)  latestFinish  = finishTime;

                System.out.printf("%-8d %-12d %-10s %-14s %-12s %-12s%n",
                        c.getCloudletId(), containerId, "SUCCESS",
                        df.format(startTime), df.format(finishTime), df.format(execTime));

            } else {
                System.out.printf("%-8d %-12d %-10s %-14s %-12s %-12s%n",
                        c.getCloudletId(), c.getGuestId(), "FAILED", "-", "-", "-");
            }
        }

        System.out.println("====================================================================");

        // Compute summary metrics
        totalMakespan = (latestFinish == -Double.MAX_VALUE) ? 0 : latestFinish - earliestStart;
        double avgExec = successfulCloudlets > 0 ? totalExecutionTime / successfulCloudlets : 0;
        double avgWait = successfulCloudlets > 0 ? totalWaitTime / successfulCloudlets : 0;

        totalCpuUtilization = (SimulationConfig.NUM_CONTAINERS > 0 && totalMakespan > 0)
                ? Math.min(100.0,
                (totalExecutionTime / (SimulationConfig.NUM_CONTAINERS * totalMakespan)) * 100)
                : 0;

        double utilRatio    = totalCpuUtilization / 100.0;
        double powerPerHost = SimulationConfig.HOST_IDLE_POWER
                + (SimulationConfig.HOST_MAX_POWER - SimulationConfig.HOST_IDLE_POWER) * utilRatio;
        totalEnergyConsumed = powerPerHost * SimulationConfig.NUM_HOSTS * totalMakespan;

        System.out.println();
        System.out.println("====================================================================");
        System.out.println("              CONTAINER SIMULATION -- SUMMARY                       ");
        System.out.println("====================================================================");
        System.out.printf("  Tasks Submitted            : %d%n",    SimulationConfig.NUM_CLOUDLETS);
        System.out.printf("  Tasks Completed (OK)       : %d%n",    successfulCloudlets);
        System.out.printf("  Tasks Failed               : %d%n",    cloudlets.size() - successfulCloudlets);
        System.out.println("--------------------------------------------------------------------");
        System.out.printf("  Makespan                   : %s s%n",  df.format(totalMakespan));
        System.out.printf("  Avg Execution Time         : %s s%n",  df.format(avgExec));
        System.out.printf("  Avg Wait Time              : %s s%n",  df.format(avgWait));
        System.out.println("--------------------------------------------------------------------");
        System.out.printf("  CPU Utilization            : %s %%%n", df.format(totalCpuUtilization));
        System.out.printf("  Energy Consumed            : %s J%n",  df.format(totalEnergyConsumed));
        System.out.println("--------------------------------------------------------------------");
        System.out.printf("  Container Boot Overhead    : %s s%n",
                df.format(SimulationConfig.NUM_CONTAINERS * SimulationConfig.CONTAINER_BOOT_OVERHEAD));
        System.out.printf("  RAM per Container          : %d MB%n", SimulationConfig.CONTAINER_RAM);
        System.out.printf("  Total Container RAM Used   : %d MB%n",
                SimulationConfig.NUM_CONTAINERS * SimulationConfig.CONTAINER_RAM);
        System.out.println("====================================================================");
    }


    // =========================================================
    // SIDE-BY-SIDE COMPARISON (printed after container results)
    // Uses VM results from the CSV + current container results
    // =========================================================
    private static void printComparison() {
        DecimalFormat df = new DecimalFormat("###.##");

        // Known VM values from vm_results.csv
        double vm_makespan      = 72.499;
        double vm_avgExec       = 40.2495;
        double vm_energy        = 90623.75;
        int    vm_totalRam      = 20480;
        double vm_bootOverhead  = 300.0;
        double vm_cpuUtil       = 100.0;

        double container_makespan     = totalMakespan;
        double container_avgExec      = successfulCloudlets > 0 ? totalExecutionTime / successfulCloudlets : 0;
        double container_energy       = totalEnergyConsumed;
        int    container_totalRam     = SimulationConfig.NUM_CONTAINERS * SimulationConfig.CONTAINER_RAM;
        double container_bootOverhead = SimulationConfig.NUM_CONTAINERS * SimulationConfig.CONTAINER_BOOT_OVERHEAD;
        double container_cpuUtil      = totalCpuUtilization;

        System.out.println();
        System.out.println("====================================================================");
        System.out.println("           VM vs CONTAINER -- SIDE BY SIDE COMPARISON              ");
        System.out.println("====================================================================");
        System.out.printf("%-30s %-15s %-15s %-10s%n", "Metric", "VM", "Container", "Winner");
        System.out.println("--------------------------------------------------------------------");
        System.out.printf("%-30s %-15s %-15s %-10s%n",
                "Makespan (s)",
                df.format(vm_makespan),
                df.format(container_makespan),
                container_makespan <= vm_makespan ? "Container ✓" : "VM ✓");
        System.out.printf("%-30s %-15s %-15s %-10s%n",
                "Avg Exec Time (s)",
                df.format(vm_avgExec),
                df.format(container_avgExec),
                container_avgExec <= vm_avgExec ? "Container ✓" : "VM ✓");
        System.out.printf("%-30s %-15s %-15s %-10s%n",
                "Energy (J)",
                df.format(vm_energy),
                df.format(container_energy),
                container_energy <= vm_energy ? "Container ✓" : "VM ✓");
        System.out.printf("%-30s %-15s %-15s %-10s%n",
                "Total RAM Used (MB)",
                String.valueOf(vm_totalRam),
                String.valueOf(container_totalRam),
                container_totalRam <= vm_totalRam ? "Container ✓" : "VM ✓");
        System.out.printf("%-30s %-15s %-15s %-10s%n",
                "Boot Overhead (s)",
                df.format(vm_bootOverhead),
                df.format(container_bootOverhead),
                container_bootOverhead <= vm_bootOverhead ? "Container ✓" : "VM ✓");
        System.out.printf("%-30s %-15s %-15s %-10s%n",
                "CPU Utilization (%)",
                df.format(vm_cpuUtil),
                df.format(container_cpuUtil),
                "Equal");
        System.out.println("====================================================================");
        System.out.println("  RAM Saving   : " + (vm_totalRam - container_totalRam) + " MB freed by containers");
        System.out.printf("  Boot Saving  : %.1f s faster container startup%n",
                vm_bootOverhead - container_bootOverhead);
        System.out.printf("  Energy Saving: %.2f J less consumed by containers%n",
                vm_energy - container_energy);
        System.out.println("====================================================================");
    }


    // =========================================================
    // SAVE TO CSV
    // =========================================================
    private static void saveResultsToCsv(List<Cloudlet> cloudlets) {
        new java.io.File(SimulationConfig.OUTPUT_PATH).mkdirs();
        String path = SimulationConfig.OUTPUT_PATH + SimulationConfig.CONTAINER_RESULT_FILE;

        try (FileWriter fw = new FileWriter(path)) {
            fw.write("task_id,container_id,status,start_time,finish_time,exec_time,wait_time,length_mi\n");

            for (Cloudlet c : cloudlets) {
                boolean ok      = (c.getStatus() == Cloudlet.CloudletStatus.SUCCESS);
                double waitTime = Math.max(0, c.getExecStartTime() - c.getSubmissionTime());
                fw.write(String.format("%d,%d,%s,%.4f,%.4f,%.4f,%.4f,%d%n",
                        c.getCloudletId(),
                        c.getGuestId(),
                        ok ? "SUCCESS" : "FAILED",
                        c.getExecStartTime(),
                        c.getExecFinishTime(),
                        c.getActualCPUTime(),
                        waitTime,
                        c.getCloudletLength()));
            }

            double avgExec = successfulCloudlets > 0 ? totalExecutionTime / successfulCloudlets : 0;
            double avgWait = successfulCloudlets > 0 ? totalWaitTime / successfulCloudlets : 0;

            fw.write("\n#SUMMARY\n");
            fw.write("metric,value\n");
            fw.write("simulation_type,Container\n");
            fw.write(String.format("num_hosts,%d%n",                  SimulationConfig.NUM_HOSTS));
            fw.write(String.format("num_containers,%d%n",             SimulationConfig.NUM_CONTAINERS));
            fw.write(String.format("num_cloudlets,%d%n",              SimulationConfig.NUM_CLOUDLETS));
            fw.write(String.format("successful_cloudlets,%d%n",       successfulCloudlets));
            fw.write(String.format("makespan,%.4f%n",                 totalMakespan));
            fw.write(String.format("avg_exec_time,%.4f%n",            avgExec));
            fw.write(String.format("avg_wait_time,%.4f%n",            avgWait));
            fw.write(String.format("cpu_utilization_pct,%.4f%n",      totalCpuUtilization));
            fw.write(String.format("energy_consumed_joules,%.4f%n",   totalEnergyConsumed));
            fw.write(String.format("ram_per_unit_mb,%d%n",            SimulationConfig.CONTAINER_RAM));
            fw.write(String.format("total_ram_used_mb,%d%n",
                    SimulationConfig.NUM_CONTAINERS * SimulationConfig.CONTAINER_RAM));
            fw.write(String.format("boot_overhead_per_unit_sec,%.1f%n", SimulationConfig.CONTAINER_BOOT_OVERHEAD));
            fw.write(String.format("total_boot_overhead_sec,%.1f%n",
                    SimulationConfig.NUM_CONTAINERS * SimulationConfig.CONTAINER_BOOT_OVERHEAD));
            fw.write(String.format("scheduling_policy,%s%n",          SimulationConfig.SCHEDULING_POLICY));

            System.out.println("\n[CSV] Saved to: " + path);

        } catch (IOException e) {
            System.err.println("[ERROR] Could not write CSV: " + e.getMessage());
        }
    }
}