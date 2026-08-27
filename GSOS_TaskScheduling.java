import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.provisioners.BwProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.PeProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.RamProvisionerSimple;

import java.io.FileWriter;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.*;

public class GSOS_TaskScheduling {

    private static List<Cloudlet> cloudletList;
    private static List<Vm> vmlist;

    // G_SOS Parameters
    private static final int ECOSYSTEM_SIZE = 30; 
    private static final int MAX_ITERATION = 100;
    private static int numTasks = 50;
    private static int numVMs = 5;

    private static int[][] ecosystem = new int[ECOSYSTEM_SIZE][numTasks];
    private static double[] fitness = new double[ECOSYSTEM_SIZE];

    private static int[] bestOrganism = new int[numTasks];
    private static double bestFitness = Double.MAX_VALUE; 

    // Heterogeneous VM Cost per Second (Paper Standard)
    private static double[] vmCostPerSec = {1.5, 2.5, 3.5, 2.0, 4.0}; 

    public static void main(String[] args) {
        System.out.println("Starting Fixed G_SOS Multi-Objective Simulation...");

        try {
            int num_user = 1;
            Calendar calendar = Calendar.getInstance();
            boolean trace_flag = false;
            CloudSim.init(num_user, calendar, trace_flag);

            Datacenter datacenter0 = createDatacenter("Datacenter_0");
            DatacenterBroker broker = createBroker();
            int brokerId = broker.getId();

            vmlist = createVMs(brokerId, numVMs);
            cloudletList = createCloudlets(brokerId, numTasks);

            broker.submitVmList(vmlist);
            broker.submitCloudletList(cloudletList);

            runGSOS();

            System.out.println("\n--- Mapping Tasks to VMs based on G_SOS Best Solution ---");
            for (int i = 0; i < numTasks; i++) {
                int assignedVmId = bestOrganism[i];
                cloudletList.get(i).setVmId(assignedVmId);
            }

            CloudSim.startSimulation();
            List<Cloudlet> newList = broker.getCloudletReceivedList();
            CloudSim.stopSimulation();

            printResults(newList);
            exportToCSV(newList);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void runGSOS() {
        Random rand = new Random();

        for (int i = 0; i < ECOSYSTEM_SIZE; i++) {
            for (int j = 0; j < numTasks; j++) {
                ecosystem[i][j] = rand.nextInt(numVMs); 
            }
            fitness[i] = calculateFitness(ecosystem[i]);
            if (fitness[i] < bestFitness) {
                bestFitness = fitness[i];
                bestOrganism = ecosystem[i].clone();
            }
        }

        for (int iter = 0; iter < MAX_ITERATION; iter++) {
            for (int i = 0; i < ECOSYSTEM_SIZE; i++) {
                int j;
                do {
                    j = rand.nextInt(ECOSYSTEM_SIZE);
                } while (i == j);

                // --- PHASE 1: Mutualism Phase (with Geometric Mean) ---
                int[] mutualVector = new int[numTasks];
                for (int k = 0; k < numTasks; k++) {
                    mutualVector[k] = (int) Math.round(Math.sqrt(ecosystem[i][k] * ecosystem[j][k]));
                }

                int bf1 = rand.nextInt(2) + 1; 
                int bf2 = rand.nextInt(2) + 1;

                int[] newOrganismI = new int[numTasks];
                int[] newOrganismJ = new int[numTasks];

                for (int k = 0; k < numTasks; k++) {
                    double randX1 = rand.nextDouble();
                    double randX2 = rand.nextDouble();

                    newOrganismI[k] = Math.abs((int) (ecosystem[i][k] + randX1 * (bestOrganism[k] - mutualVector[k] * bf1))) % numVMs;
                    newOrganismJ[k] = Math.abs((int) (ecosystem[j][k] + randX2 * (bestOrganism[k] - mutualVector[k] * bf2))) % numVMs;
                }

                double fitI = calculateFitness(newOrganismI);
                if (fitI < fitness[i]) { ecosystem[i] = newOrganismI; fitness[i] = fitI; }
                
                double fitJ = calculateFitness(newOrganismJ);
                if (fitJ < fitness[j]) { ecosystem[j] = newOrganismJ; fitness[j] = fitJ; }

                // --- PHASE 2: Commensalism Phase (rand range [0.4, 0.9]) ---
                do { j = rand.nextInt(ECOSYSTEM_SIZE); } while (i == j);
                int[] newOrganismCommensal = new int[numTasks];
                double randRange = 0.4 + (0.9 - 0.4) * rand.nextDouble(); 

                for (int k = 0; k < numTasks; k++) {
                    newOrganismCommensal[k] = Math.abs((int) (ecosystem[i][k] + randRange * (bestOrganism[k] - ecosystem[j][k]))) % numVMs;
                }
                if (calculateFitness(newOrganismCommensal) < fitness[i]) {
                    ecosystem[i] = newOrganismCommensal;
                    fitness[i] = calculateFitness(newOrganismCommensal);
                }

                // --- PHASE 3: Parasitism Phase ---
                do { j = rand.nextInt(ECOSYSTEM_SIZE); } while (i == j);
                int[] parasiteVector = ecosystem[i].clone();
                parasiteVector[rand.nextInt(numTasks)] = rand.nextInt(numVMs);

                if (calculateFitness(parasiteVector) < fitness[j]) {
                    ecosystem[j] = parasiteVector;
                    fitness[j] = calculateFitness(parasiteVector);
                }

                if (fitness[i] < bestFitness) { bestFitness = fitness[i]; bestOrganism = ecosystem[i].clone(); }
                if (fitness[j] < bestFitness) { bestFitness = fitness[j]; bestOrganism = ecosystem[j].clone(); }
            }
        }
        System.out.println("Optimization Complete. Best Multi-Objective Score: " + bestFitness);
    }

    // --- Balanced Multi-Objective Fitness Function (Paper Standard) ---
    private static double calculateFitness(int[] organism) {
        double[] vmWorkload = new double[numVMs];
        double totalCost = 0;
        double totalResponseTime = 0;

        for (int i = 0; i < numTasks; i++) {
            int vmId = organism[i];
            long taskLength = cloudletList.get(i).getCloudletLength();
            double vmMips = vmlist.get(vmId).getMips();
            
            double execTime = (taskLength / vmMips);
            totalResponseTime += vmWorkload[vmId];
            vmWorkload[vmId] += execTime;
            
            totalCost += execTime * vmCostPerSec[vmId];
        }

        double makespan = 0;
        double minTime = Double.MAX_VALUE;
        double totalTime = 0;
        for (double time : vmWorkload) {
            if (time > makespan) makespan = time;
            if (time < minTime) minTime = time;
            totalTime += time;
        }

        double avgTime = totalTime / numVMs;
        double doi = (makespan - minTime) / (avgTime > 0 ? avgTime : 1);
        double avgResponseTime = totalResponseTime / numTasks;

        // Weighted sum calculation
        return (0.4 * makespan) + (0.3 * totalCost) + (0.2 * doi) + (0.1 * avgResponseTime);
    }

    // --- CSV File Generation (Fixed String Conversion Bug) ---
    private static void exportToCSV(List<Cloudlet> list) {
        String csvFile = "simulation_results.csv";
        try (FileWriter writer = new FileWriter(csvFile)) {
            writer.append("Task_ID,VM_ID,Execution_Time,VM_Cost_Per_Sec,Calculated_Cost\n");
            for (Cloudlet cloudlet : list) {
                if (cloudlet.getCloudletStatus() == Cloudlet.SUCCESS) {
                    int vmId = cloudlet.getVmId();
                    double execTime = cloudlet.getActualCPUTime();
                    double cost = execTime * vmCostPerSec[vmId];
                    
                    // Fixed using String.valueOf() to avoid compilable integer crash
                    writer.append(String.valueOf(cloudlet.getCloudletId())).append(",")
                          .append(String.valueOf(vmId)).append(",")
                          .append(String.format(Locale.US, "%.2f", execTime)).append(",")
                          .append(String.valueOf(vmCostPerSec[vmId])).append(",")
                          .append(String.format(Locale.US, "%.2f", cost)).append("\n");
                }
            }
            System.out.println("[SUCCESS] Exported multi-objective results to: " + csvFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static Datacenter createDatacenter(String name) {
        List<Host> hostList = new ArrayList<>();
        List<Pe> peList = new ArrayList<>();
        
        // Multi-core host setup so all 5 VMs can get resources
        for(int i = 0; i < 10; i++) {
            peList.add(new Pe(i, new PeProvisionerSimple(4000))); 
        }

        hostList.add(new Host(0, new RamProvisionerSimple(32768),
                new BwProvisionerSimple(50000), 2000000, peList,
                new VmSchedulerTimeShared(peList)));

        DatacenterCharacteristics characteristics = new DatacenterCharacteristics(
                "x86", "Linux", "Xen", hostList, 10.0, 3.0, 0.05, 0.001, 0.0);

        try {
            return new Datacenter(name, characteristics, new VmAllocationPolicySimple(hostList), new LinkedList<>(), 0);
        } catch (Exception e) {
            return null;
        }
    }

    private static DatacenterBroker createBroker() {
        try { return new DatacenterBroker("Broker"); } catch (Exception e) { return null; }
    }

    private static List<Vm> createVMs(int brokerId, int count) {
        List<Vm> list = new ArrayList<>();
        int[] mipsValues = {1000, 1500, 2000, 1200, 1800};
        for (int i = 0; i < count; i++) {
            list.add(new Vm(i, brokerId, mipsValues[i], 1, 512, 1000, 10000, "Xen", new CloudletSchedulerTimeShared()));
        }
        return list;
    }

    private static List<Cloudlet> createCloudlets(int brokerId, int count) {
        List<Cloudlet> list = new ArrayList<>();
        Random rand = new Random();
        UtilizationModel utilizationModel = new UtilizationModelFull();
        for (int i = 0; i < count; i++) {
            long length = 2000 + rand.nextInt(8000); 
            Cloudlet cloudlet = new Cloudlet(i, length, 1, 300, 300, utilizationModel, utilizationModel, utilizationModel);
            cloudlet.setUserId(brokerId);
            list.add(cloudlet);
        }
        return list;
    }

    private static void printResults(List<Cloudlet> list) {
        DecimalFormat dft = new DecimalFormat("###.##");
        double makespan = 0;
        for (Cloudlet c : list) {
            if (c.getActualCPUTime() > makespan) makespan = c.getActualCPUTime();
        }
        System.out.println("\nSimulation Finished. Actual Simulated Makespan: " + dft.format(makespan) + " seconds.");
    }
}