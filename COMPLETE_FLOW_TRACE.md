# COMPLETE FLOW: START SIMULATION → RESULTS

Looking at: `/home/manvir/Btech/Minor/src/org/fog/test/perfeval/MainUI.java`

---

## FLOW DIAGRAM

```
User clicks "Start Simulation" button
    ↓ [Line 795 in MainUI.java]
JMHandler.actionPerformed(ActionEvent e)
    ↓
Check which algorithm selected (Line 819)
    ↓╔════════════════════════════════════════════════════════════╗
    ║ IF GAGWO selected:                                         ║
    ║ (Lines 831-857)                                            ║
    ║                                                             ║
    ║ 1. Check if parameters set: Settingframe.getgagwosetting() ║
    ║ 2. If yes: repeat = parameter value (1 by default)         ║
    ║ 3. Create repeat loop:                                     ║
    ║    FOR (i = 0; i < repeat; i++) {                          ║
    ║      long time = StartAlgorithm()  ← LINE 837             ║
    ║      repeats.add(results)                                  ║
    ║      times.add(time)                                       ║
    ║    }                                                        ║
    ║ 4. Calculate means: GetMean(repeats)                       ║
    ║ 5. Display: Average time, energy, cost                     ║
    ║ 6. Plot: drawplot(..., gagwoUpdateBest, ...)               ║
    ║                                                             ║
    └════════════════════════════════════════════════════════════┘
    ↓
StartAlgorithm() [Line 1505]
    ↓
    ├─→ 1. clear() [Line 1507] - Clear previous data
    │   └─→ wfEngine.jobList.removeAll()
    │   └─→ controller.clear()
    │   └─→ wfEngine.clearFlag()
    │
    ├─→ 2. Setup DAX file [Lines 1515-1534]
    │   └─→ Set daxPath (from custom or built-in)
    │   └─→ Sets nodeSize (number of tasks)
    │
    ├─→ 3. Call simulate(deadline) [Line 1535]
    │   │
    │   └─→ simulate(double deadline) [Line 1299]
    │       │
    │       ├─→ Initialize CloudSim [Lines 1306-1309]
    │       │   └─→ CloudSim.init()
    │       │
    │       ├─→ Create Fog Devices [Line 1312]
    │       │   └─→ createFogDevices(1, appId)
    │       │       └─→ Creates cloud, fog, mobile devices
    │       │
    │       ├─→ Set Parameters [Lines 1330-1336]
    │       │   └─→ Parameters.SchedulingAlgorithm sch_method = GAGWO
    │       │   └─→ Parameters.Optimization opt_objective = Time/Energy/Cost
    │       │   └─→ Parameters.init(...)
    │       │
    │       ├─→ Create WorkflowPlanner [Line 1348]
    │       │   └─→ wfPlanner = new WorkflowPlanner("planner_0", 1)
    │       │
    │       ├─→ Get WorkflowEngine [Line 1352]
    │       │   └─→ wfEngine = wfPlanner.getWorkflowEngine()
    │       │
    │       ├─→ Create VMs [Line 1365]
    │       │   └─→ vmlist0 = createVM(...)
    │       │   └─→ wfEngine.submitVmList(vmlist0)
    │       │
    │       ├─→ Create Controller [Line 1368]
    │       │   └─→ controller = new Controller(...)
    │       │
    │       └─→ Bind Schedulers to Datacenters [Lines 1373-1386]
    │           └─→ wfEngine.bindSchedulerDatacenter(...)
    │
    ├─→ 4. Start Simulation [Line 1540]
    │   └─→ CloudSim.startSimulation()
    │
    └─→ 5. Collect Results [Lines 1541-1545]
        └─→ List<Job> outputList0 = wfEngine.getJobsReceivedList()
        └─→ CloudSim.stopSimulation()
        └─→ printJobList(scheduler_method, outputList0)
        └→ controller.print()  ← Prints makespan, energy, cost
        └─→ record.add(results)

    ↓ RETURN execution time to MainUI
    └→ MainUI displays results
```

---

## DETAILED FLOW: What Happens During Simulation

### PHASE 0: Entity Initialization (CloudSim Time = 0.0)

```
CloudSim starts simulation
    ↓
All entities call startEntity():
    ├─→ WorkflowPlanner.startEntity() [Line 283 in WorkflowPlanner.java]
    │   └─→ schedule(getId(), 0, WorkflowSimTags.START_SIMULATION)
    │       └─→ Schedules event at time 0.0
    │
    ├─→ FogBroker.startEntity()
    │   └─→ Sends REGISTER_RESOURCE to GIS
    │
    └─→ Other entities start...

CloudSim processes first event (START_SIMULATION at time 0.0):
    ↓
WorkflowPlanner.processEvent(START_SIMULATION) [Line 135 in WorkflowPlanner.java]
    │
    ├─→ getWorkflowParser().parse()  ← READS DAX FILE
    │   └─→ **FOR GAGWO**: Creates job list from DAX
    │   └─→ **FOR GA**: Creates same job list from DAX
    │
    ├─→ processPlanning()  [Line 157]
    │   └─→ Runs planning algorithm (HEFT, DHEFT, etc.)
    │
    └─→ sendNow(ClusteringEngineId, JOB_SUBMIT, taskList)
        └─→ **Sends jobs to ClusteringEngine**
```

### PHASE 1: Job Creation → ClusteringEngine

```
ClusteringEngine.processEvent(JOB_SUBMIT) [Line 261 in ClusteringEngine.java]
    │
    ├─→ setTaskList(list)
    │
    ├─→ processClustering()
    │   └─→ Combines tasks into jobs (if clustering enabled)
    │   └─→ **FOR GAGWO**: Creates 20 jobs (or your task count)
    │   └─→ **FOR GA**: Creates same 20 jobs
    │
    ├─→ processDatastaging()
    │   └─→ Creates stage-in jobs
    │
    └─→ sendNow(WorkflowEngineId, JOB_SUBMIT, jobList)
        └─→ **Sends jobs to WorkflowEngine**
```

### PHASE 2: Job Submission → WorkflowEngine

```
WorkflowEngine.processEvent(JOB_SUBMIT) [Line 251 in WorkflowEngine.java]
    │
    └─→ processJobSubmit(SimEvent ev) [Line 301]
        │
        ├─→ List list = (List) ev.getData()
        │   └─→ **Gets 20 jobs from ClusteringEngine**
        │
        ├─→ setJobsList(list)
        │   └─→ jobsList = list
        │
        ├─→ Add to jobList:
        │   for(Object job1 : getJobsList()) {
        │       jobList.add(job)
        │   }
        │   └─→ **jobList now has 20 jobs**
        │
        ├─→ Run offloading strategy (if set)
        │
        └─→ sendNow(this.getId(), CLOUDLET_SUBMIT, null) [Line 317]
            └─→ **Triggers submitJobs() method**
```

**⚠️ CRITICAL: At this point:**
- **GA**: jobList.size = 20 ✅
- **GAGWO**: jobList.size should = 20, but...?

### PHASE 3: Job Routing → FogBroker

```
WorkflowEngine.processEvent(CLOUDLET_SUBMIT) [Line 242]
    │
    └─→ submitJobs() [Line 886]
        │
        ├─→ List<Job> list = getJobsList()
        │   └─→ Gets jobsList (which came from ClusteringEngine)
        │
        ├─→ For loop: processes each job
        │   └─→ Checks parent dependencies
        │   └─→ Adds to submittedList if ready
        │
        ├─→ SendNow to FogBroker:
        │   sendNow(getSchedulerId(i), CLOUDLET_SUBMIT, submittedList)
        │   └─→ **Sends 20 jobs to FogBroker**
        │
        └─→ jobsSubmitted += submittedList.size()
            └─→ **Marks jobs as "submitted"**
```

**⚠️ CRITICAL: At this point:**
- **GA**: Submits 20 jobs to FogBroker ✅
- **GAGWO**: Should submit 20, but...?

### PHASE 4: Job Scheduling → FogBroker

```
FogBroker.processEvent(CLOUDLET_SUBMIT) [Line 615 in FogBroker.java]
    │
    └─→ processCloudletSubmit(SimEvent ev)
        │
        ├─→ List<Job> list = (List) ev.getData()
        │   └─→ **Gets 20 jobs from WorkflowEngine**
        │
        ├─→ getCloudletList().addAll(list)
        │   └─→ **cloudletList now has 20 jobs**
        │
        ├─→ sendNow(this.getId(), CLOUDLET_UPDATE) [Line 621]
        │   └─→ **Triggers routing based on algorithm**
        │
        └─→ cloudletsSubmitted += 20

FogBroker.processEvent(CLOUDLET_UPDATE) [Line 149]
    │
    └─→ switch(Parameters.getSchedulingAlgorithm()):
        │
        ├─→ IF GAGWO:
        │   │
        │   └─→ if(WorkflowEngine.gagwoPhase == 0):
        │       └─→ processCloudletUpdateForGAGWOGA(ev) [Line 720]
        │           │
        │           ├─→ List<Cloudlet> cloudletList = getCloudletList()
        │           │   └─→ Should be 20 jobs
        │           │
        │           ├─→ If initFlag == 0:
        │           │   └─→ GAGWOScheduling.init()
        │           │       └─→ Creates random schedules
        │           │
        │           ├─→ Get schedule[count]:
        │           │   └─→ int scheduleIndex = count % schedules.size()
        │           │
        │           ├─→ For each job:
        │           │   └─→ Assign VM from schedule
        │           │
        │           └─→ schedule(datacenter, delay, CLOUDLET_SUBMIT, job)
        │               └─→ **Submits to datacenter**
        │
        └─→ IF GA:
            │
            └─→ if(WorkflowEngine.gaFlag == 0):
                └─→ processCloudletUpdateForGAInit(ev)
                    └─→ **Same process: assign VMs, submit to datacenter**
```

**⚠️ CRITICAL: At this point:**
- **GA**: 20 jobs submitted to datacenter ✅
- **GAGWO**: Should submit 20, but might be 0? ❌

### PHASE 5: Job Execution (DataCenter)

```
Datacenter receives jobs at time 0.0+delay
    │
    └─→ For each job (20 total):
        │
        ├─→ VM receives job
        │
        ├─→ VM executes job (takes time based on length/MIPS)
        │   └─→ **GA**: Each job takes 15-25 seconds
        │   └─→ **GAGWO**: Should take same time
        │
        └─→ Job completes after execution
            │
            └─→ FogBroker.processCloudletReturn(ev) [Line 848]
                │
                ├─→ VM marked as IDLE
                │
                └─→ schedule(WorkflowEngineId, delay, CLOUDLET_RETURN, job)
                    └─→ **Returns completed job to WorkflowEngine**
```

**Simulation Clock at this point:**
- **GA**: Clock = 400-420 seconds (jobs finishing) ✅
- **GAGWO**: Clock = 0.1 seconds (NO jobs executed) ❌

### PHASE 6: Job Return & Results (WorkflowEngine)

```
WorkflowEngine.processEvent(CLOUDLET_RETURN)
    │
    └─→ switch(Parameters.getSchedulingAlgorithm()):
        │
        ├─→ IF GA:
        │   └─→ processJobReturnForGA(ev) [Line 571]
        │       │
        │       ├─→ Check if job successful
        │       │
        │       ├─→ caculatefitness() [Line 476]
        │       │   └─→ controller.updateExecutionTime()
        │       │   └─→ Returns time, energy, cost
        │       │
        │       ├─→ Add to results
        │       │
        │       └─→ IF all jobs done: prepare next iteration
        │
        └─→ IF GAGWO:
            └─→ processJobReturnForGAGWO(ev) [Line 711]
                │
                └─→ Should do same: calculate fitness, prepare next
```

### PHASE 7: Simulation Ends → Results Displayed

```
Simulation ends when:
    ├─→ All jobs completed AND
    └─→ No more events queued

CloudSim.stopSimulation()
    │
WorkflowEngine returns:
    └─→ getJobsReceivedList() [All completed jobs]

MainUI.StartAlgorithm() collects:
    │
    ├─→ controller.TotalExecutionTime (makespan)
    ├─→ controller.TotalEnergy
    ├─→ controller.TotalCost
    └─→ wfEngine.algorithmTime (algorithm duration)

Display Results:
    │
    ├─→ Print metrics to console
    ├─→ Add to results table
    ├─→ Plot convergence graph (gagwoUpdateBest vs iterations)
    └─→ Show in UI
```

---

## THE CRITICAL DIFFERENCE: GA vs GAGWO

### GA (WORKING) ✅

```
processCloudletUpdateForGAInit():
    ├─→ cloudletList.size = 20 ✅
    ├─→ initIndexForGA = 0
    ├─→ Get schedule[0]
    ├─→ Assign all 20 jobs to VMs
    ├─→ Submit to datacenter ✅
    │
    └─→ Execution:
        ├─→ Time: 0.1 ~ 421.45 seconds ✅
        ├─→ Jobs executed: 20 ✅
        ├─→ Results: makespan=421.45, energy=43.19J, cost=420.98
```

### GAGWO (BROKEN) ❌

```
processCloudletUpdateForGAGWOGA():
    ├─→ cloudletList.size = ??? (0 or 20?)
    ├─→ If 0: Jobs never reached here! ❌
    ├─→ If 20: Should execute same as GA, but doesn't? ❌
    │
    └─→ Execution:
        ├─→ Time: 0.1 ~ 0.1 seconds ❌
        ├─→ Jobs executed: 0 ❌
        ├─→ Results: makespan=0.0, energy=0.0, cost=0.0
        └─→ gagwoUpdateBest = EMPTY LIST → NullPointerException
```

---

## WHERE TO ADD DEBUGGING

To trace flow and find the break:

### 1. Check if jobs reach WorkflowPlanner
```java
// WorkflowPlanner.java, line 135
case WorkflowSimTags.START_SIMULATION:
    System.out.println("[TEST] Tasks from DAX: " + getWorkflowParser().getTaskList().size());
```

### 2. Check if jobs reach ClusteringEngine
```java
// ClusteringEngine.java, line 261
case WorkflowSimTags.JOB_SUBMIT:
    System.out.println("[TEST] Jobs from ClusteringEngine: " + getJobList().size());
```

### 3. Check if jobs reach WorkflowEngine
```java
// WorkflowEngine.java, line 301
protected void processJobSubmit(SimEvent ev) {
    List list = (List) ev.getData();
    System.out.println("[TEST] Jobs in WorkflowEngine.processJobSubmit: " + list.size());
```

### 4. Check if jobs reach FogBroker
```java
// FogBroker.java, line 615
protected void processCloudletSubmit(SimEvent ev) {
    List<Job> list = (List) ev.getData();
    System.out.println("[TEST] Jobs in FogBroker: " + list.size());
```

### 5. Check if jobs assigned to VMs
```java
// FogBroker.java, line 720 (GAGWO GA phase)
protected void processCloudletUpdateForGAGWOGA(SimEvent ev) {
    List<Cloudlet> cloudletList = getCloudletList();
    System.out.println("[TEST] Cloudlets ready for scheduling: " + cloudletList.size());
```

---

## ONE CRITICAL OBSERVATION

Look at the **output you received**:

**GA output:**
```
0.1: FogScheduler: VM #0 has been created in Datacenter #2, Host #1
0.1: FogScheduler: VM #1 has been created in Datacenter #3, Host #2
0.1: FogScheduler: VM #2 has been created in Datacenter #4, Host #3
421.4583173076923: FogScheduler: Destroying VM #0  ← JOBS EXECUTED FOR 421 SECONDS!
421.4583173076923: FogScheduler: Destroying VM #1
421.4583173076923: FogScheduler: Destroying VM #2
```

**GAGWO output:**
```
0.1: FogScheduler: VM #0 has been created in Datacenter #2, Host #1
0.1: FogScheduler: VM #1 has been created in Datacenter #3, Host #2
0.1: FogScheduler: VM #2 has been created in Datacenter #4, Host #3
Simulation: No more future events    ← IMMEDIATE SHUTDOWN!
0.1: FogScheduler: Destroying VM #0  ← NO EXECUTION HAPPENED!
```

**This means:** After VMs are created at 0.1s, GAGWO has NO JOB EVENTS scheduled for the simulator, so it immediately stops.

**This proves:** Jobs are NOT being submitted to FogBroker for GAGWO.

---

## HYPOTHESIS

The break is likely between WorkflowEngine.submitJobs() and FogBroker.processCloudletSubmit().

**Either:**
1. Jobs are not reaching FogBroker (event routing issue)
2. FogBroker is receiving them but GAGWO routing is wrong (line 149-165)
3. processCloudletUpdateForGAGWOGA is not being called

**Next debug step:** Add prints at those exact points and we'll see which it is!

