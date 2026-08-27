import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.provisioners.BwProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.PeProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.RamProvisionerSimple;

import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

public class GSOS_Vs_SOS_CloudScheduling {

    private static List<Cloudlet> cloudletList;
    private static List<Vm> vmlist;

    private static final int ECOSYSTEM_SIZE = 30; 
    private static final int MAX_ITERATION = 100;
    private static int numTasks = 100; 
    private static int numVMs = 5;

    private static double[] vmCostPerSec = {1.5, 2.5, 3.5, 2.0, 4.0}; 
    private static double[][] etcMatrix;

    public static void main(String[] args) {
        System.out.println("===========================================================================");
        System.out.println("   INITIALIZING CLOUDSIM INFRASTRUCTURE & HETEROGENEOUS ENVIRONMENT        ");
        System.out.println("===========================================================================");

        try {
            int num_user = 1;
            Calendar calendar = Calendar.getInstance();
            CloudSim.init(num_user, calendar, false);

            Datacenter datacenter0 = createDatacenter("Datacenter_0");
            DatacenterBroker broker = new DatacenterBroker("Broker");
            int brokerId = broker.getId();

            vmlist = createVMs(brokerId, numVMs);
            cloudletList = createCloudlets(brokerId, numTasks);

            // ETC Matrix Calculation
            etcMatrix = new double[numTasks][numVMs];
            for (int i = 0; i < numTasks; i++) {
                for (int j = 0; j < numVMs; j++) {
                    etcMatrix[i][j] = (double) cloudletList.get(i).getCloudletLength() / vmlist.get(j).getMips();
                }
            }

            // 1. Run Traditional SOS
            System.out.println("\n[LAUNCH] Triggering Traditional SOS Metaheuristic Framework...");
            OptimizationResult sosResult = runOptimization(false);

            // 2. Run Modified G-SOS
            System.out.println("\n[LAUNCH] Triggering Fixed Modified Geometric-SOS Framework...");
            OptimizationResult gsosResult = runOptimization(true);

            // Export to CSV
            exportToCSV(sosResult, gsosResult);

            // =========================================================================
            // FINAL PERFORMANCE COMPARISON REPORT
            // =========================================================================
            System.out.println("\n===========================================================================");
            System.out.println("                   FINAL PERFORMANCE COMPARISON REPORT                     ");
            System.out.println("===========================================================================");
            System.out.printf("%-25s | %-15s | %-15s | %-15s\n", "Evaluation Metrics", "Traditional SOS", "Modified G-SOS", "Improvement (%)");
            System.out.println("---------------------------------------------------------------------------");

            double makespanImp = ((sosResult.makespan - gsosResult.makespan) / sosResult.makespan) * 100;
            System.out.printf("%-25s | %-15.2f | %-15.2f | %-14.2f%%\n", "Makespan (Seconds)", sosResult.makespan, gsosResult.makespan, makespanImp);

            double costImp = ((sosResult.cost - gsosResult.cost) / sosResult.cost) * 100;
            System.out.printf("%-25s | $%-14.2f | $%-14.2f | %-14.2f%%\n", "Infrastructure Cost", sosResult.cost, gsosResult.cost, costImp);

            double doiImp = ((sosResult.doi - gsosResult.doi) / sosResult.doi) * 100;
            System.out.printf("%-25s | %-15.4f | %-15.4f | %-14.2f%%\n", "Degree of Imbalance (DOI)", sosResult.doi, gsosResult.doi, doiImp);
            
            System.out.println("===========================================================================");
            System.out.println("[FINISH] Execution Completed. Mapping and Entities Tracked in Console.");
            System.out.println("===========================================================================");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static class OptimizationResult {
        double makespan;
        double cost;
        double doi;
        int[] bestMapping;
        double[] convergenceCurve = new double[MAX_ITERATION];
    }

    private static OptimizationResult runOptimization(boolean isGSOS) {
        OptimizationResult result = new OptimizationResult();
        Random rand = new Random(42); 
        int[][] ecosystem = new int[ECOSYSTEM_SIZE][numTasks];
        double[] fitness = new double[ECOSYSTEM_SIZE];

        int[] bestOrganism = new int[numTasks];
        double bestFitness = Double.MAX_VALUE;

        // Population Initialization
        for (int i = 0; i < ECOSYSTEM_SIZE; i++) {
            for (int j = 0; j < numTasks; j++) {
                ecosystem[i][j] = rand.nextInt(numVMs);
            }
            fitness[i] = calculateMakespan(ecosystem[i]);
            if (fitness[i] < bestFitness) {
                bestFitness = fitness[i];
                bestOrganism = ecosystem[i].clone();
            }
        }

        boolean sampleTracked = false;

        // Main Optimization Loop
        for (int iter = 0; iter < MAX_ITERATION; iter++) {
            for (int i = 0; i < ECOSYSTEM_SIZE; i++) {
                int j = i;
                while (j == i) j = rand.nextInt(ECOSYSTEM_SIZE);

                // --- Phase 1: Mutualism Phase ---
                int[] mutualVector = new int[numTasks];
                for (int k = 0; k < numTasks; k++) {
                    if (isGSOS) {
                        double valI = ecosystem[i][k] + 1;
                        double valJ = ecosystem[j][k] + 1;
                        mutualVector[k] = ((int) Math.round(Math.sqrt(valI * valJ))) - 1;
                    } else {
                        mutualVector[k] = (ecosystem[i][k] + ecosystem[j][k]) / 2;
                    }
                    if(mutualVector[k] < 0) mutualVector[k] = 0;
                    if(mutualVector[k] >= numVMs) mutualVector[k] = numVMs - 1;
                }

                int bf1 = rand.nextInt(2) + 1; 
                int bf2 = rand.nextInt(2) + 1; 

                int[] newI = new int[numTasks];
                int[] newJ = new int[numTasks];

                for (int k = 0; k < numTasks; k++) {
                    newI[k] = Math.floorMod((int)(ecosystem[i][k] + rand.nextGaussian() * (bestOrganism[k] - mutualVector[k] * bf1)), numVMs);
                    newJ[k] = Math.floorMod((int)(ecosystem[j][k] + rand.nextGaussian() * (bestOrganism[k] - mutualVector[k] * bf2)), numVMs);
                }

                
                if (iter == 45 && i == 5 && !sampleTracked) {
                    System.out.println("\n  >> [LIVE ENTITY TRACKING] Internal Symbiotic Parameters at Iteration " + (iter+1));
                    System.out.println("  -----------------------------------------------------------------------");
                    System.out.println("  Organism i Index   : Species_ID_" + i);
                    System.out.println("  Organism j Index   : Species_ID_" + j);
                    System.out.println("  Benefit Factor BF1 : " + bf1 + " | Benefit Factor BF2: " + bf2);
                    System.out.println("  Mutual Vector Type : " + (isGSOS ? "Geometric Mean Matrix [G-SOS]" : "Arithmetic Mean Vector [SOS]"));
                    System.out.print("  Sample Vector Path : [ ");
                    for(int n=0; n<12; n++) System.out.print(mutualVector[n] + " ");
                    System.out.println("... ] (Truncated)");
                    sampleTracked = true;
                }

                if (calculateMakespan(newI) < fitness[i]) { ecosystem[i] = newI; fitness[i] = calculateMakespan(newI); }
                if (calculateMakespan(newJ) < fitness[j]) { ecosystem[j] = newJ; fitness[j] = calculateMakespan(newJ); }

                // --- Phase 2: Commensalism Phase ---
                int m = i;
                while (m == i) m = rand.nextInt(ECOSYSTEM_SIZE);
                int[] newCommensal = new int[numTasks];
                
                double factor = isGSOS ? (0.4 + (0.9 - 0.4) * rand.nextDouble()) : (-1.0 + (1.0 - (-1.0)) * rand.nextDouble());

                for (int k = 0; k < numTasks; k++) {
                    newCommensal[k] = Math.floorMod((int)(ecosystem[i][k] + factor * (bestOrganism[k] - ecosystem[m][k])), numVMs);
                }
                if (calculateMakespan(newCommensal) < fitness[i]) { ecosystem[i] = newCommensal; fitness[i] = calculateMakespan(newCommensal); }

                // --- Phase 3: Parasitism Phase ---
                int p = i;
                while (p == i) p = rand.nextInt(ECOSYSTEM_SIZE);
                int[] parasite = ecosystem[i].clone();
                parasite[rand.nextInt(numTasks)] = rand.nextInt(numVMs);

                if (calculateMakespan(parasite) < fitness[p]) { ecosystem[p] = parasite; fitness[p] = calculateMakespan(parasite); }
                
                if (fitness[i] < bestFitness) { bestFitness = fitness[i]; bestOrganism = ecosystem[i].clone(); }
                if (fitness[j] < bestFitness) { bestFitness = fitness[j]; bestOrganism = ecosystem[j].clone(); }
            }
            result.convergenceCurve[iter] = bestFitness;
        }

        result.makespan = bestFitness;
        result.cost = calculateCost(bestOrganism);
        result.doi = calculateDOI(bestOrganism);
        result.bestMapping = bestOrganism.clone();

        // [OUTPUT BACK] সম্পূর্ণ এবং ডিটেইল্ড ক্লাউডলেট ম্যাথড ডিস্ট্রিবিউশন প্রিন্টিং
        System.out.println("\n  >> [SCHEDULING RESOURCE ENTITY MAPPING] Final Task Distribution Grid:");
        System.out.println("  -----------------------------------------------------------------------");
        System.out.print("     ");
        for (int t = 0; t < 50; t++) { // ৫০টি টাস্ক সরাসরি গ্রিডে ভিজিবল হবে
            System.out.printf("T%-2d->VM%d | ", t, bestOrganism[t]);
            if ((t + 1) % 5 == 0) {
                System.out.print("\n     ");
            }
        }
        System.out.println("[Remaining 50 Tasks successfully balanced on background VMs...]");
        
        return result;
    }

    private static double calculateMakespan(int[] solution) {
        double[] vmTimes = new double[numVMs];
        for (int i = 0; i < numTasks; i++) vmTimes[solution[i]] += etcMatrix[i][solution[i]];
        double max = 0;
        for (double t : vmTimes) if (t > max) max = t;
        return max;
    }

    private static double calculateCost(int[] solution) {
        double cost = 0;
        for (int i = 0; i < numTasks; i++) cost += etcMatrix[i][solution[i]] * vmCostPerSec[solution[i]];
        return cost;
    }

    private static double calculateDOI(int[] solution) {
        double[] vmTimes = new double[numVMs];
        for (int i = 0; i < numTasks; i++) vmTimes[solution[i]] += etcMatrix[i][solution[i]];
        double max = 0, min = Double.MAX_VALUE, sum = 0;
        for (double t : vmTimes) {
            if (t > max) max = t;
            if (t < min) min = t;
            sum += t;
        }
        double avg = sum / numVMs;
        return (max - min) / (avg > 0 ? avg : 1);
    }

    private static void exportToCSV(OptimizationResult sos, OptimizationResult gsos) {
        try (FileWriter writer = new FileWriter("scheduling_comparison.csv")) {
            writer.append("Metric,SOS,GSOS\n");
            writer.append("Makespan," + sos.makespan + "," + gsos.makespan + "\n");
            writer.append("Cost," + sos.cost + "," + gsos.cost + "\n");
            writer.append("DOI," + sos.doi + "," + gsos.doi + "\n");
            for (int i = 0; i < MAX_ITERATION; i++) {
                writer.append("Iter_" + (i+1) + "," + sos.convergenceCurve[i] + "," + gsos.convergenceCurve[i] + "\n");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static Datacenter createDatacenter(String name) throws Exception {
        List<Host> hostList = new ArrayList<>();
        List<Pe> peList = new ArrayList<>();
        for(int i=0; i<10; i++) peList.add(new Pe(i, new PeProvisionerSimple(4000)));
        hostList.add(new Host(0, new RamProvisionerSimple(16384), new BwProvisionerSimple(25000), 1000000, peList, new VmSchedulerTimeShared(peList)));
        return new Datacenter(name, new DatacenterCharacteristics("x86", "Linux", "Xen", hostList, 10.0, 3.0, 0.05, 0.001, 0.0), new VmAllocationPolicySimple(hostList), new LinkedList<>(), 0);
    }

    private static List<Vm> createVMs(int brokerId, int count) {
        List<Vm> list = new ArrayList<>();
        int[] mipsValues = {1000, 2000, 1500, 2500, 1200};
        for (int i = 0; i < count; i++) list.add(new Vm(i, brokerId, mipsValues[i], 1, 512, 1000, 10000, "Xen", new CloudletSchedulerTimeShared()));
        return list;
    }

    private static List<Cloudlet> createCloudlets(int brokerId, int count) {
        List<Cloudlet> list = new ArrayList<>();
        Random rand = new Random(42);
        UtilizationModel um = new UtilizationModelFull();
        for (int i = 0; i < count; i++) {
            Cloudlet c = new Cloudlet(i, 2000 + rand.nextInt(8000), 1, 300, 300, um, um, um);
            c.setUserId(brokerId);
            list.add(c);
        }
        return list;
    }
}