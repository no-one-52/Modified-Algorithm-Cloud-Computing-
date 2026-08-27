# G-SOS Cloud Task Scheduling Simulation

This repository contains the simulation setup and empirical analysis of **Geometric-Symbiotic Organisms Search (G-SOS)** compared against standard **Symbiotic Organisms Search (SOS)** for multi-objective cloud task scheduling using **CloudSim**.

---

##  Key Highlights

* **Geometric Mean Integration**: Dampens outliers in the Mutualism Phase for smooth convergence.
* **Tuned Commensalism Phase**: Uses a restricted scaling range $[0.4, 0.9]$ to enforce target-oriented positive exploration.
* **Multi-Objective Fitness Function**: Jointly optimizes **Makespan (40%)**, **Cost (30%)**, **Degree of Imbalance (DOI - 20%)**, and **Response Time (10%)**.
* **Load Balance Optimization**: Reduces Degree of Imbalance (DOI) by **~50.6%** with negligible trade-offs in execution cost.

---

##  Repository Structure

* **`GSOS_TaskScheduling.java`**: Standalone implementation of the G-SOS multi-objective task scheduling algorithm in CloudSim.
* **`GSOS_Vs_SOS_CloudScheduling.java`**: Head-to-head performance comparison between traditional SOS and modified G-SOS under fixed seeds.
* **`cloud.ipynb`**: Jupyter Notebook containing data visualization, graph plotting, and analytical breakdowns of the simulation logs.
* **`simulation_results.csv`**: Detailed task-to-VM assignment logs, execution times, and costs for G-SOS runs.
* **`scheduling_comparison.csv`**: Comparative metrics between standard SOS and G-SOS across 50 and 100 task workloads.

---

##  Experimental Parameters

| Parameter | Value |
| :--- | :--- |
| **Simulated Environment** | CloudSim Framework |
| **Number of Tasks** | 50 / 100 Cloudlets |
| **Number of Virtual Machines** | 5 VMs (Heterogeneous MIPS & Costs) |
| **Ecosystem Size** | 30 |
| **Max Iterations** | 100 |
| **Seed Configuration** | Fixed Seed (`Random(42)`) for Fair Evaluation |

---

##  Performance Trade-off Summary

| Metric | Outcome (G-SOS vs SOS) |
| :--- | :--- |
| **Degree of Imbalance (DOI)** | **↓ 50.6%** (Significant Fairness Gain) |
| **Makespan** | **↓ 0.16%** (Slight Efficiency Improvement) |
| **Cost** | **+ 0.06%** (Negligible Cost Increase) |

---
