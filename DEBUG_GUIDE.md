# GAGWO Debug Output Guide

## WHERE TO LOOK FOR DEBUG MESSAGES

When you recompile and run GAGWO, watch for these debug messages IN ORDER:

---

## EXPECTED DEBUG FLOW FOR WORKING GAGWO

### Step 1: WorkflowPlanner Parses DAX
```
[DEBUG-WorkflowPlanner] START_SIMULATION received, parsing DAX...
[DEBUG-WorkflowPlanner] DAX parsed, taskList.size: 20
[DEBUG-WorkflowPlanner] Sending JOB_SUBMIT with 20 tasks to ClusteringEngine
```
**What this means**: DAX file found and 20 tasks created ✅

---

### Step 2: ClusteringEngine Processes Jobs
```
[DEBUG-ClusteringEngine] JOB_SUBMIT received with 20 tasks
[DEBUG-ClusteringEngine] Sending JOB_SUBMIT to WorkflowEngine with 20 jobs
```
**What this means**: Clustering and datastaging complete, jobs ready ✅

---

### Step 3: WorkflowEngine Receives & Submits Jobs
```
[DEBUG-WorkflowEngine] processJobSubmit() called, jobs received: 20
[DEBUG-WorkflowEngine] jobList.size after adding: 20
[DEBUG-WorkflowEngine] Sending CLOUDLET_SUBMIT event to submitJobs()
[DEBUG-WorkflowEngine] submitJobs() called, jobsList.size: 20
[DEBUG-WorkflowEngine] Scheduler 0 submittedList.size: 20
[DEBUG-WorkflowEngine] Sending all 20 jobs to FogBroker (interval=10)
```
**What this means**: Jobs flowing through WorkflowEngine correctly ✅

---

### Step 4: FogBroker Receives & Schedules Jobs
```
[DEBUG] FogBroker.processCloudletSubmit() called, jobList.size: 20
[DEBUG] FogBroker cloudletList.size after adding: 20
[GAGWO-GA] processCloudletUpdateForGAGWOGA called - cloudletList.size: 20, initFlag: 0
[GAGWO-GA] Initializing GAGWO with jobCount=20, vmCount=3
[GAGWO-GA] GAGWOScheduling initialized, gaSchedules.size=10, gaPopsize=10
[GAGWO-GA] Available schedules: 10, count: 0
[GAGWO-GA] Using scheduleIndex: 0
[GAGWO-GA] Scheduled 20 cloudlets
```
**What this means**: Jobs assigned to VMs and submitted to datacenter ✅

---

### Step 5: Jobs Execute
```
... (simulation runs for 400+ seconds with job execution) ...
```

### Step 6: Final Results
```
0.1: FogScheduler: VM #0 has been created in Datacenter #2, Host #1
0.1: FogScheduler: VM #1 has been created in Datacenter #3, Host #2
0.1: FogScheduler: VM #2 has been created in Datacenter #4, Host #3
420.0: FogScheduler: Destroying VM #0  ← JOBS EXECUTED FOR 420 SECONDS!
420.0: FogScheduler: Destroying VM #1
420.0: FogScheduler: Destroying VM #2

Algorithm is running 450ms
Workflow Makespan = 420.0
m-0-0 : Energy Consumed = 43.19 J
Total Cost = 420.98
Offloading to Cloud: 9, to Fog: 7, and in mobile: 4  ← JOBS COUNTED!
```

---

## TROUBLESHOOTING: WHERE IT BREAKS

### Issue 1: No messages at all from WorkflowPlanner
```
[Nothing prints] ✗
0.1: FogScheduler: VM #0 has been created...
Simulation: No more future events
```
**Diagnosis**: DAX file not being parsed  
**Probable cause**: DAX file path wrong or file not found  
**Solution**: Check config/dax/ directory for your DAX file

---

### Issue 2: WorkflowPlanner shows 0 tasks
```
[DEBUG-WorkflowPlanner] DAX parsed, taskList.size: 0 ✗
[DEBUG-WorkflowPlanner] Sending JOB_SUBMIT with 0 tasks
```
**Diagnosis**: DAX file parsed but contains no tasks  
**Probable cause**: Wrong DAX file or file is empty  
**Solution**: Verify DAX file is correct

---

### Issue 3: ClusteringEngine doesn't receive jobs
```
[DEBUG-WorkflowPlanner] Sending JOB_SUBMIT with 20 tasks
[Nothing from ClusteringEngine] ✗
```
**Diagnosis**: ClusteringEngine didn't receive JOB_SUBMIT event  
**Probable cause**: Event routing issue between planner and clustering engine  
**Solution**: Check if workflowEngineId is set correctly

---

### Issue 4: Message stops at processJobSubmit
```
[DEBUG-WorkflowEngine] processJobSubmit() called, jobs received: 20
[DEBUG-WorkflowEngine] jobList.size after adding: 20
[DEBUG-WorkflowEngine] Sending CLOUDLET_SUBMIT event to submitJobs()
[Then nothing for submitJobs] ✗
```
**Diagnosis**: processjobSubmit() runs but submitJobs() not called  
**Probable cause**: CLOUDLET_SUBMIT event not being processed  
**Solution**: Check processEvent() in WorkflowEngine

---

### Issue 5: Message stops at FogBroker receive
```
[DEBUG-WorkflowEngine] Sending all 20 jobs to FogBroker
[Then nothing from FogBroker] ✗
```
**Diagnosis**: Jobs sent but FogBroker doesn't receive  
**Probable cause**: FogBroker address wrong or event routing issue  
**Solution**: Check FogBroker entity ID

---

### Issue 6: FogBroker cloudletList is 0
```
[DEBUG] FogBroker.processCloudletSubmit() called, jobList.size: 20
[DEBUG] FogBroker cloudletList.size after adding: 0 ✗
```
**Diagnosis**: Jobs sent but cloudletList doesn't contain them  
**Probable cause**: Default scheduler already processed and removed  
**Solution**: Check if processCloudletUpdate() is being called before GAGWO routing

---

### Issue 7: processCloudletUpdateForGAGWOGA is never called
```
[DEBUG] FogBroker cloudletList.size after adding: 20
[No GAGWO-GA message] ✗
```
**Diagnosis**: CLOUDLET_UPDATE routing doesn't reach GAGWO case  
**Probable cause**: Parameters.getSchedulingAlgorithm() != GAGWO  
**Solution**: Verify MainUI correctly sets GAGWO algorithm in Parameters

---

## HOW TO RUN AND CAPTURE OUTPUT

### Option 1: Terminal with File Capture
```bash
cd /home/manvir/Btech/Minor
# Run from IDE, or:
java -jar YourApp.jar > GAGWO_output.txt 2>&1
# Then:
cat GAGWO_output.txt
```

### Option 2: IDE Console
1. Run from Eclipse/IntelliJ
2. In console view, right-click → Select All (Ctrl+A)
3. Copy (Ctrl+C)
4. Paste into text file or chat

### Option 3: Redirect in IDE
- Eclipse: Run Configuration → Arguments → Program arguments → add output redirection
- IntelliJ: Run → Edit Configurations → add console output to file

---

## WHAT TO REPORT BACK

When you run it and post the output, include:

1. **All debug messages** (copy from [DEBUG-*] onwards)
2. **Screenshot or copy** the ENTIRE console output
3. **Mark where it stops** - use ← STOPS HERE or similar
4. **Check which issue** it matches from the list above

Example bad output format:
```
✗ "I ran it but got nothing"
✗ "It didn't work" 
✗ "Same error as before" 
```

Example good output format:
```
✅ [Copy full console output here]
✅ "Debug stops after: [DEBUG-FogBroker] FogBroker cloudletList.size: 0"
✅ "VMs created at 0.1, destroyed at 0.1 (no execution)"
✅ "Expected to see [GAGWO-GA] but it never printed"
```

---

## KEY FILES READY

These files have debug messages added:

1. ✅ `src/org/workflowsim/WorkflowPlanner.java` - Shows DAX parsing
2. ✅ `src/org/workflowsim/ClusteringEngine.java` - Shows job count before/after
3. ✅ `src/org/workflowsim/WorkflowEngine.java` - Shows job submission 
4. ✅ `src/org/fog/entities/FogBroker.java` - Shows job scheduling for GAGWO
5. ✅ `src/org/fog/test/perfeval/MainUI.java` - Fixed ArrayList cast

---

**NOW RECOMPILE AND RUN - copy output here!** 👇

