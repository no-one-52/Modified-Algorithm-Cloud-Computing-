# G-SOS: Geometric Symbiotic Organism Search for Cloud Task Scheduling

This repository contains the implementation of **G-SOS (Geometric Symbiotic Organism Search)**, an advanced metaheuristic algorithm designed to optimize task scheduling and load balancing in heterogeneous Cloud Computing environments. 

The project compares the modified **G-SOS** framework against the **Traditional SOS** algorithm using the **CloudSim** simulation toolkit, demonstrating a significant breakthrough in workload equity.

---

##  Key Innovations & Modifications

Traditional SOS relies heavily on linear arithmetic, which often leads to load imbalance in heterogeneous clouds. This project introduces three strategic mathematical modifications to overcome these limitations:

1. **Mutualism Phase Transformation:** Replaced the Arithmetic Mean with a **Geometric Mean Matrix** to ensure structural equity during interaction and prevent task clumping on specific VMs.
2. **Tightened Commensalism Factor:** Narrowed the exploration factor range from the traditional `[-1.0, 1.0]` to a targeted **`[0.4, 0.9]`** to drastically reduce random search noise and accelerate convergence.
3. **Robust Discrete Resource Mapping:** Implemented **`Math.floorMod()`** combined with a **Gaussian (Normal) Distribution shift** to eliminate index mapping bias towards lower-indexed VMs (e.g., VM 0).

---

##  Performance Benchmarks (CloudSim Results)

The framework was thoroughly tested in a heterogeneous cloud infrastructure simulated via CloudSim (100 Tasks distributed across 5 diverse Virtual Machines).

| Evaluation Metrics | Traditional SOS | Modified G-SOS | Strategic Impact / Improvement |
| :--- | :---: | :---: | :---: |
| **Makespan (Execution Time)** | 69.04 Sec | 68.93 Sec | **+0.16% Faster** |
| **Degree of Imbalance (DOI)** | 0.0195 | 0.0097 | **+50.62% Better Load Equity** |
| **Infrastructure Cost** | $925.43 | $926.02 | -0.06% (Negligible Trade-off for Stability) |

###  Strategic Insight:
While maintaining optimal processing speeds and cost structures, **G-SOS cuts workload imbalance by over half (50.62%)**. This prevents server bottlenecks, eliminates single points of failure, and protects physical cloud hardware from early fatigue.

---

##  Repository Structure

```tree
├── NetBeans_Project/
│   └── GSOS_Vs_SOS_CloudScheduling.java  # Main CloudSim simulation framework
├── Google_Colab/
│   └── G_SOS_Performance_Analysis.ipynb  # Python script for plotting convergence & DOI charts
├── Data_Outputs/
│   └── scheduling_comparison.csv         # Generated simulation log data
└── README.md                             # Project documentation
