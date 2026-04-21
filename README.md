# Cloudsim-master
Comparative Analysis of VM-Based and Container-Based Scheduling in OpenStack Using CloudSim
# Comparative Analysis of VM-Based and Container-Based Scheduling in OpenStack Using CloudSim

## Overview
This project presents a comparative study of Virtual Machine (VM)-based scheduling and Container-based scheduling in an OpenStack-like cloud environment using the CloudSim simulation toolkit.

The goal is to evaluate performance differences in terms of:
- Resource utilization
- Execution time
- Scalability
- Energy efficiency

---

## Objectives
- Simulate VM-based and container-based scheduling using CloudSim
- Compare performance under different workloads
- Evaluate metrics such as:
  - Makespan
  - Throughput
  - Resource utilization
  - Energy consumption
- Identify the more efficient approach for cloud environments

---

## Background

### VM-Based Scheduling
- Uses hypervisors to create virtual machines
- Each VM runs its own OS
- Provides strong isolation
- Higher resource overhead

### Container-Based Scheduling
- Uses lightweight containers
- Shares host OS kernel
- Faster startup time
- Better resource efficiency

---

## System Architecture
The simulation environment includes:
- Data Center
- Hosts (Physical Machines)
- Virtual Machines / Containers
- Cloudlets (Tasks)
- Scheduler

Two scheduling models are implemented:
1. VM-based scheduling
2. Container-based scheduling

---

## Tools and Technologies
- Java
- CloudSim Toolkit
- OpenStack (conceptual modeling)
- Container simulation extensions (if applicable)

---

## Performance Metrics

| Metric                | Description                          |
|----------------------|--------------------------------------|
| Makespan             | Total execution time                 |
| Throughput           | Tasks completed per unit time        |
| Resource Utilization | CPU and memory usage efficiency      |
| Energy Consumption   | Power usage of hosts                 |

---

## Methodology
1. Create a cloud simulation using CloudSim
2. Configure hosts and allocate resources
3. Implement VM and container scheduling policies
4. Run simulations with different workloads
5. Collect and compare results

---

## Project Structure

src/
├── vm_scheduling/
├── container_scheduling/
├── models/
└── utils/
results/
graphs/
README.md
report/


---

## How to Run

1. Clone the repository: git clone https://github.com/Captain-Piyush/Cloudsim-master.git
   
2. Open the project in an IDE (Eclipse or IntelliJ)

3. Add CloudSim libraries to the project

4. Run the main file: Main.java


---

## Expected Results
- Container-based scheduling:
  - Lower latency
  - Better resource utilization
  - Faster deployment

- VM-based scheduling:
  - Stronger isolation
  - Better for heavy workloads

---

## Limitations
- Simulation-based (not real deployment)
- Limited container orchestration features
- Simplified workload assumptions

---

## Future Work
- Integration with real OpenStack environment
- Kubernetes-based scheduling support
- AI-based scheduling optimization
- Hybrid VM + Container models

---

## Author
Piyush

---

## License
This project is intended for academic and research purposes.
