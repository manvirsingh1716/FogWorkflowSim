# EXACT MAINUI FLOW: LINE-BY-LINE BREAKDOWN

File: `/home/manvir/Btech/Minor/src/org/fog/test/perfeval/MainUI.java`

---

## STEP 1: USER CLICKS "START SIMULATION" BUTTON

### Code Path:
```
JButton event listener → actionPerformed() [Line ~795]
    ↓
Check which algorithm selected
    ├─→ Line 819: if(scheduler_method.equals("GA"))
    │
    └─→ Line 831: if(scheduler_method.equals("GAGWO"))
```

### Line 795-810: actionPerformed() method detects button click
```java
JButton click
    ↓
javax/swing/AbstractButton notifies listener
    ↓
JMHandler.actionPerformed(ActionEvent e)  // Some JButton listener
    ↓
Gets scheduler_method from combobox selection
Gets optimize_objective from radio buttons selection
Gets inputTypeCb, nodeSizeCb selections
```

---

## STEP 2: ALGORITHM SELECTION LOGIC

### If GA Selected [Lines 811-828]:
```java
811: if(scheduler_method.equals("GA")){
812:     if(Settingframe.getgasetting(wfEngine) < 0)  // Check if GA params set
813:         showDialog("GA algorithm parameters are not set", "error");
...
    else {
819:         int repeat = Math.max(1, Settingframe.getgasetting(wfEngine));
820:         List<Double[]> repeats = new ArrayList<Double[]>();
821:         List<Long> times = new ArrayList<Long>();
822:         for(int i = 0; i < repeat; i++){
823:             long time = StartAlgorithm();  ← CALLED HERE FOR GA
824:             repeats.add(record.get((record.size()-1)));
...
828:         drawplot(wfEngine.iterateNum, wfEngine.updatebest, ...)  ← PLOTS GA RESULTS
    }
}
```

### If GAGWO Selected [Lines 831-857]:
```java
831: else if(scheduler_method.equals("GAGWO")){
832:     if(Settingframe.getgagwosetting(wfEngine) < 0)  // Check if GAGWO params set
833:         showDialog("GAGWO algorithm parameters are not set", "error");
...
    else {
836:         int repeat = Math.max(1, Settingframe.getgagwosetting(wfEngine));
837:         List<Double[]> repeats = new ArrayList<Double[]>();
838:         List<Long> times = new ArrayList<Long>();
839:         for(int i = 0; i < repeat; i++){
840:             long time = StartAlgorithm();  ← CALLED HERE FOR GAGWO
841:             repeats.add(record.get((record.size()-1)));
...
847:         drawplot(wfEngine.iterateNum, new ArrayList<Double>(wfEngine.gagwoUpdateBest), ...)  ← PLOTS GAGWO RESULTS
    }
}
```

---

## STEP 3: StartAlgorithm() EXECUTED

### Method Definition [Line 1661]:
```java
1661: private long StartAlgorithm() {
```

### Flow Inside StartAlgorithm() [Lines 1662-1690]:

```java
1662:    clear();  ← Clears previous data (jobList, controllers, etc.)
1663:    Log.printLine("Starting FogWorkflowSim version 1.0");
1664:    System.out.println("Optimization objective : "+optimize_objective);
1665:

1666:    if(XMLFile!=null){
1667:        // Custom DAX file
1668:        daxPath = XMLFile.getPath();
...
    }
    else{
1676:        // Built-in DAX file from config/dax/
1677:        daxPath="config/dax/"+inputTypeCb.getSelectedItem()+"_"+nodeSizeCb.getSelectedItem()+".xml";
1678:        nodeSize = Integer.parseInt((String) nodeSizeCb.getSelectedItem());
    }
1679:

1680:    double deadline = Double.MAX_VALUE;
1681:    if(!inputDL.getText().isEmpty())
1682:        deadline = Double.valueOf(inputDL.getText()).doubleValue();
1683:

1684:    simulate(deadline);  ← CONFIGURES EVERYTHING (see next section)
...
1687:    CloudSim.startSimulation();  ← RUNS SIMULATION
1688:

1689:    List<Job> outputList0 = wfEngine.getJobsReceivedList();  ← GETS COMPLETED JOBS
1690:    CloudSim.stopSimulation();
1691:

1692:    Log.enable();
1693:    printJobList(scheduler_method, outputList0);  ← PRINTS JOB DETAILS
1694:    controller.print();  ← PRINTS RESULTS (makespan, energy, cost)
1695:

1696:    Double[] a = {getAlgorithm(scheduler_method), 
1697:                  controller.TotalExecutionTime,
1698:                  controller.TotalEnergy,
1699:                  controller.TotalCost};
1700:    record.add(a);
1701:    
1702:    return wfEngine.algorithmTime;  ← RETURNS ALGORITHM EXECUTION TIME
1703: }
```

---

## STEP 4: simulate(deadline) SETUP

### Method Definition [Line 1062]:
```java
1062: public void simulate(double deadline) {
```

### What simulate() Does [Lines 1063-1180]:

```java
1063:    System.out.println("Starting Task...");
1064:

         // Initialize CloudSim framework
1069:    CloudSim.init(num_user, calendar, trace_flag);
1070:

         // Create physical infrastructure
1071:    createFogDevices(1, appId);  ← Creates Cloud, Fog, Mobile datacenters
1072:

         // Create VMs (one per Host)
1073:    List<CondorVM> vmlist0 = createVM(...)
1074:    wfEngine.submitVmList(vmlist0, 0);  ← Register VMs with scheduler
1075:

         // Set/Get Scheduling Algorithm
1095:    Parameters.SchedulingAlgorithm sch_method = Parameters.SchedulingAlgorithm.valueOf(scheduler_method);
1096:    // ^^ Converts string "GAGWO" to enum so code can check algorithm
1097:

         // Initialize Parameters
1100:    Parameters.init(vmNum, daxPath, null, null, op, cp, sch_method, 
1101:                     opt_objective, pln_method, null, 0);
1102:    // ^^^ This sets the GLOBAL Parameters.schedulingAlgorithm to GAGWO
1103:

         // Create WorkflowPlanner
1110:    WorkflowPlanner wfPlanner = new WorkflowPlanner("planner_0", 1);
1111:    // ^^^ This schedules START_SIMULATION event at time 0.0
1112:

         // Get WorkflowEngine from planner
1116:    wfEngine = wfPlanner.getWorkflowEngine();
1117:

         // Bind schedulers to datacenters
1161:    wfEngine.bindSchedulerDatacenter(fogdevice.getId(), 0);
1162:    // ^^^ Tells FogBroker which datacenter to send jobs to
1163: }
```

---

## STEP 5: CloudSim.startSimulation() - THE ACTUAL SIMULATION

This is where the **actual events execute**.

### How it Works:

```
Line 1687 in Main: CloudSim.startSimulation()
    ↓
CloudSim event queue processes all scheduled events in order:
    ↓
Event at time 0.0: START_SIMULATION
    │
    └─→ WorkflowPlanner.processEvent(START_SIMULATION) [Line 135 in WorkflowPlanner.java]
        │
        ├─→ Parses DAX file → creates taskList
        │
        └─→ sendNow(ClusteringEngineId, JOB_SUBMIT, taskList)
            └─→ Schedules JOB_SUBMIT event at current time
                ↓
            ClusteringEngine.processEvent(JOB_SUBMIT) [Line 261 in ClusteringEngine.java]
                │
                ├─→ processClustering()
                │   └─→ Creates Job objects from Task objects
                │
                └─→ sendNow(WorkflowEngineId, JOB_SUBMIT, jobList)
                    └─→ Schedules JOB_SUBMIT event
                        ↓
                    WorkflowEngine.processEvent(JOB_SUBMIT) [Line 251 in WorkflowEngine.java]
                        │
                        ├─→ processJobSubmit(ev)
                        │   └─→ jobList.addAll(jobs)
                        │   └─→ sendNow(this, CLOUDLET_SUBMIT, null)
                        │
                        └─→ processEvent(CLOUDLET_SUBMIT) [Line 242]
                            └─→ submitJobs()
                                └─→ sendNow(FogBrokerId, CLOUDLET_SUBMIT, jobsToSubmit)
                                    └─→ Schedules CLOUDLET_SUBMIT event
                                        ↓
                                    FogBroker.processEvent(CLOUDLET_SUBMIT) [Line 149 in FogBroker.java]
                                        │
                                        ├─→ processCloudletSubmit(ev)
                                        │   └─→ cloudletList.addAll(jobs)
                                        │   └─→ sendNow(this, CLOUDLET_UPDATE)
                                        │
                                        └─→ processEvent(CLOUDLET_UPDATE) [depends on algorithm]
                                            │
                                            IF Parameters.getSchedulingAlgorithm() == GA:
                                            └─→ processCloudletUpdateForGAInit() [Line 566]
                                                └─→ Assigns VMs from GA schedule
                                                └─→ schedule(datacenter, CLOUDLET_SUBMIT, job)
                                            
                                            IF Parameters.getSchedulingAlgorithm() == GAGWO:
                                            └─→ processCloudletUpdateForGAGWOGA() [Line 720]
                                                └─→ Assigns VMs from GAGWO schedule
                                                └─→ schedule(datacenter, CLOUDLET_SUBMIT, job)
                                                    ↓
                                                Datacenter receives job
                                                VM executes job (takes seconds)
                                                Job completes, returns to FogBroker
                                                FogBroker schedules CLOUDLET_RETURN
                                                    ↓
                                                WorkflowEngine.processEvent(CLOUDLET_RETURN)
                                                    │
                                                    IF GA:
                                                    └─→ processJobReturnForGA()
                                                        └─→ calculateFitness()
                                                        └─→ Schedule next iteration
                                                    
                                                    IF GAGWO:
                                                    └─→ processJobReturnForGAGWO()
                                                        └─→ calculateFitness()
                                                        └─→ Switch phases if needed
```

### **THE CRITICAL QUESTION FOR YOUR GAGWO:**

After line 1687 (`CloudSim.startSimulation()`), the simulation runs.

**For GA**: You said execution time = **421.45 seconds** ✅
- This means jobs ran for 421 seconds (normal!)
- Jobs must have been submitted successfully

**For GAGWO**: Execution time = **0 ms** but also small... wait let me check 
- VMs destroyed at **0.1 seconds** ❌
- This means NO job events were queued after time 0.1
- **NO JOBS WERE SUBMITTED** to FogBroker!

---

## STEP 6: After Simulation - Collect Results

### Lines 1689-1702 in StartAlgorithm():

```java
1689:    List<Job> outputList0 = wfEngine.getJobsReceivedList();
         // ^^^ Gets all completed jobs
         // For GA: Returns 20 jobs ✅
         // For GAGWO: Returns 0 jobs ❌

1690:    CloudSim.stopSimulation();

1694:    controller.print();
         // ^^^ Prints results
         // For GA: "Total execution time: 421.45s, Energy: 43.19J, Cost: 420.98"
         // For GAGWO: "Total execution time: 0.0s, Energy: 0.0J, Cost: 0.0"

1702:    return wfEngine.algorithmTime;
         // ^^^ Returns algorithm execution time (not simulation time!)
         // This is used in console output: "Algorithm execution time = X ms"
```

### Lines 844-857 Back in actionPerformed() - Display Results:

```java
844:    Double[] mean = GetMean(repeats);  // Average of all repeats
...
847:    algomean[0] = getAlgorithm(scheduler_method);  // Algorithm ID
848:    algomean[1] = mean[0];  System.out.println("Average task execution time = "+mean[0]);
849:    algomean[2] = mean[1];  System.out.println("Average energy consumption = "+mean[1]);
850:    algomean[3] = mean[2];  System.out.println("Average cost = "+mean[2]);
...
856:    System.out.println("Drawing "+scheduler_method+" iteration figure......");
...
858:    drawplot(wfEngine.iterateNum, new ArrayList<Double>(wfEngine.gagwoUpdateBest), "Iterations", optimize_objective);
         // ^^^ CRASHES HERE!
         // Why? gagwoUpdateBest is EMPTY LIST
         // Because no jobs → no fitness calculations → no best updates
```

---

## WHERE IS THE BUG?

By comparing GA vs GAGWO execution:

```
STEP 1: Both call StartAlgorithm() ✅
        (Same code path, line 823 for GA, line 840 for GAGWO)

STEP 2: Both call simulate(deadline) ✅
        (Same code path, all CloudSim initialization is identical)

STEP 3: Both call CloudSim.startSimulation() ✅
        (Same framework starts)

STEP 4: Both execute EventQueue...
        │
        ├─→ GA: WorkflowPlanner parses DAX → sends JOB_SUBMIT
        │       ClusteringEngine receives → sends JOB_SUBMIT
        │       WorkflowEngine receives → adds to jobList
        │       WorkflowEngine sends CLOUDLET_SUBMIT
        │       FogBroker receives 20 jobs ✅
        │       FogBroker routes to processCloudletUpdateForGAInit() ✅
        │       VMs execute jobs for 421 seconds ✅
        │
        └─→ GAGWO: ???????
                WorkflowPlanner parses DAX → [DOES THIS HAPPEN?]
                ClusteringEngine receives → [DOES THIS GET 20 JOBS?]
                WorkflowEngine receives → [ARE 20 JOBS IN jobList?]
                FogBroker receives??? [HOW MANY JOBS HERE?]
                FogBroker routes to processCloudletUpdateForGAGWOGA() [CALLED?]
                VMs execution time: 0 seconds ❌

STEP 5: Both collect results
        GA: outputList0.size() = 20 ✅
        GAGWO: outputList0.size() = 0 ❌
```

---

## THE DEBUGGING CHALLENGE

You need to find: **WHERE DOES THE JOB COUNT BECOME ZERO?**

Add these debug prints at each step and run GAGWO:

### Debug Point 1: In WorkflowPlanner.java (~Line 135)
```java
case WorkflowSimTags.START_SIMULATION:
    System.out.println("[DEBUG] WorkflowPlanner: DAX parsed, tasks = " + getWorkflowParser().getTaskList().size());
    // Expected: "tasks = 20" or whatever your task count is
    // If prints: WorkflowPlanner did its job ✅
    // If doesn't print: START_SIMULATION not triggered ❌
```

### Debug Point 2: In ClusteringEngine.java (~Line 261)
```java
case WorkflowSimTags.JOB_SUBMIT:
    System.out.println("[DEBUG] ClusteringEngine: Received tasks = " + list.size());
    System.out.println("[DEBUG] ClusteringEngine: After clustering, jobs = " + getJobList().size());
    // Expected: "jobs = 20"
    // If prints both: ClusteringEngine worked ✅
    // If doesn't print: JOB_SUBMIT not routed ❌
```

### Debug Point 3: In WorkflowEngine.java (~Line 301)
```java
protected void processJobSubmit(SimEvent ev) {
    List list = (List) ev.getData();
    System.out.println("[DEBUG] WorkflowEngine.processJobSubmit: received jobs = " + list.size());
    setJobsList(list);
    System.out.println("[DEBUG] WorkflowEngine: after setJobsList, jobsList.size = " + getJobsList().size());
    // Expected: "received jobs = 20", "jobsList.size = 20"
    // If prints: WorkflowEngine received jobs ✅
    // If doesn't print: ClusteringEngine didn't send ❌
```

### Debug Point 4: In FogBroker.java (~Line 615)
```java
protected void processCloudletSubmit(SimEvent ev) {
    List<Job> list = (List) ev.getData();
    System.out.println("[DEBUG] FogBroker.processCloudletSubmit: received jobs = " + list.size());
    getCloudletList().addAll(list);
    System.out.println("[DEBUG] FogBroker: after adding, cloudletList.size = " + getCloudletList().size());
    // Expected: "received jobs = 20", "cloudletList.size = 20"
    // If prints "received jobs = 0": WorkflowEngine.submitJobs() sent 0 jobs ❌
    // If doesn't print: CLOUDLET_SUBMIT not routed ❌
```

### Debug Point 5: In FogBroker.java (~Line 720)
```java
protected void processCloudletUpdateForGAGWOGA(SimEvent ev) {
    List<Cloudlet> cloudletList = getCloudletList();
    System.out.println("[DEBUG] GAGWO-GA: cloudletList.size = " + cloudletList.size());
    // Expected: "cloudletList.size = 20"
    // If prints 0: Jobs never submitted to FogBroker ❌
    // If doesn't print: This method not called at all ❌
```

---

## QUICK CHECKLIST TO RUN NOW

1. Add the 5 debug prints above
2. Compile Java files
3. **Run GAGWO** from MainUI
4. Copy full console output
5. **Report which debug print APPEARS and which STOPS**

Based on what stops printing, we'll know exactly where to fix!

