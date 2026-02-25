package org.workflowsim.scheduling;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

/**
 * The Hybrid DE+2-opt (Differential Evolution + 2-opt Local Search) Algorithm
 * Sequential execution: DE phase first, then 2-opt local search for refinement
 * 
 * @since FogWorkflowSim Toolkit 1.0
 * @author Hybrid Algorithm Implementation
 */
public class GAGWOScheduling {
	private static final Random RNG = new Random();
	
	// ===== DE Parameters =====
	public static int dePopsize;                           // DE population size
	public static int deGenerations;                       // DE generations (iterations)
	public static double deF;                              // DE mutation factor (0.5 - 2.0)
	public static double deCr;                             // DE crossover rate (0.0 - 1.0)
	
	// ===== 2-opt Parameters =====
	public static int twoOptMaxIterations;                 // 2-opt maximum iterations (0 = unlimited until convergence)
	
	// ===== Shared Data =====
	public static int taskNum;                             // Number of tasks
	public static int vmNum;                               // Number of VMs
	
	// ===== DE Phase Variables =====
	public static ArrayList<int[]> deSchedules = new ArrayList<int[]>();
	public static ArrayList<int[]> deNextSchedules = new ArrayList<int[]>();   // Next generation schedules
	public static double debestFitness = Double.MAX_VALUE;
	public static int[] debestSchedule;
	
	// ===== 2-opt Local Search Phase Variables =====
	public static int[] twoOptCurrentSchedule;                                // Current solution being refined
	public static int[] twoOptBestSchedule;                                   // Best solution found
	public static double twoOptBestFitness = Double.MAX_VALUE;               // Best fitness found
	public static double twoOptCurrentFitness = Double.MAX_VALUE;            // Current fitness
	
	// ===== Control Variables =====
	public static int initFlag = 0;
	public static int currentPhase = 0;                    // 0: DE, 1: 2-opt
	public static int deStartIndex = 0;                    // Index for DE fitness evaluation
	public static int twoOptStartIndex = 0;               // Index for 2-opt fitness evaluation
	public static List<Double> fitness = new ArrayList<Double>();
	public static List<Double> updatebest = new ArrayList<Double>();
	private static double[] lastFitness;
	private static double lastBestDE = Double.MAX_VALUE;
	private static double lastBest2opt = Double.MAX_VALUE;
	private static int deStagnation = 0;
	private static int twoOptStagnation = 0;
	private static int maxStagnation = 3;
	
	/**
	 * Initialize the hybrid algorithm with random DE population
	 */
	public static void init(int jobNum, int maxVmNum) {
		taskNum = jobNum;
		vmNum = maxVmNum;
		
		// Initialize DE best schedule
		debestSchedule = new int[taskNum];
		
		// Initialize 2-opt variables
		twoOptCurrentSchedule = new int[taskNum];
		twoOptBestSchedule = new int[taskNum];
		
		// Generate initial DE population randomly
		deSchedules.clear();
		for (int i = 0; i < dePopsize; i++) {
			int[] schedule = new int[taskNum];
			for (int j = 0; j < taskNum; j++) {
				schedule[j] = RNG.nextInt(vmNum);
			}
			deSchedules.add(schedule);
		}
		
		initFlag = 1;
		currentPhase = 0;  // Start with DE phase
		deStartIndex = 0;
		lastBestDE = Double.MAX_VALUE;
		lastBest2opt = Double.MAX_VALUE;
		deStagnation = 0;
		twoOptStagnation = 0;
	}
	
	/**
	 * Execute DE phase - Differential Evolution with mutation and crossover
	 * Creates trial vectors and updates population
	 */
	public static void executeDEPhase() {
		deNextSchedules.clear();
		
		if (deSchedules.size() > dePopsize) {
			while (deSchedules.size() > dePopsize) {
				deSchedules.remove(deSchedules.size() - 1);
			}
		}
		
		if (deSchedules.size() > 0) {
			for (int i = 0; i < deSchedules.size(); i++) {
				int[] target = deSchedules.get(i);
				
				// Select three random distinct individuals for mutation
				int r1, r2, r3;
				r1 = RNG.nextInt(deSchedules.size());
				do { r2 = RNG.nextInt(deSchedules.size()); } while (r2 == r1);
				do { r3 = RNG.nextInt(deSchedules.size()); } while (r3 == r1 || r3 == r2);
				
				int[] ind1 = deSchedules.get(r1);
				int[] ind2 = deSchedules.get(r2);
				int[] ind3 = deSchedules.get(r3);
				
				// Create mutant vector via weighted average of differences
				int[] mutant = new int[taskNum];
				for (int j = 0; j < taskNum; j++) {
					// For discrete: blend three indices with weighted probability
					double[] weights = new double[3];
					weights[0] = 1.0;  // ind1 weight
					weights[1] = deF;  // difference weight  
					weights[2] = deF;  // difference weight
					
					// Compute weighted contribution
					double contrib1 = ind1[j];
					double contrib2 = ind2[j];
					double contrib3 = ind3[j];
					double weighted = contrib1 + deF * (contrib2 - contrib3);
					
					// Clamp and round to valid VM index
					weighted = Math.max(0, Math.min(vmNum - 1, weighted));
					mutant[j] = (int) Math.round(weighted);
				}
				
				// Crossover: create trial vector
				int[] trial = target.clone();
				int jRand = RNG.nextInt(taskNum);  // Ensure at least one dimension from mutant
				for (int j = 0; j < taskNum; j++) {
					if (j == jRand || RNG.nextDouble() < deCr) {
						trial[j] = mutant[j];
					}
				}
				
				deNextSchedules.add(trial);
			}
			
			// Greedy selection: keep better solutions (handled in WorkflowEngine)
			deSchedules.clear();
			deSchedules.addAll(deNextSchedules);
			deNextSchedules.clear();
		}
	}
	
	/**
	 * DE Mutation operator: discrete adaptation
	 */
	private static void operateDEMutation(int[] schedule) {
		int mutationIndex = RNG.nextInt(taskNum);
		schedule[mutationIndex] = RNG.nextInt(vmNum);
	}

	public static boolean updateDEStagnation(double bestFitness) {
		if (bestFitness + 1e-9 < lastBestDE) {
			lastBestDE = bestFitness;
			deStagnation = 0;
			return false;
		}
		deStagnation++;
		return deStagnation >= maxStagnation;
	}

	public static boolean update2optStagnation(double bestFitness) {
		if (bestFitness + 1e-9 < lastBest2opt) {
			lastBest2opt = bestFitness;
			twoOptStagnation = 0;
			return false;
		}
		twoOptStagnation++;
		return twoOptStagnation >= maxStagnation;
	}
	
	/**
	 * Initialize 2-opt phase using best DE solution
	 */
	public static void init2optPhase(double debestFitnessValue) {
		twoOptCurrentSchedule = debestSchedule.clone();
		twoOptBestSchedule = debestSchedule.clone();
		twoOptCurrentFitness = debestFitnessValue;
		twoOptBestFitness = debestFitnessValue;
		lastBest2opt = Double.MAX_VALUE;
		twoOptStagnation = 0;
		currentPhase = 1;  // Switch to 2-opt phase
		twoOptStartIndex = 0;
	}
	
	/**
	 * Execute 2-opt local search - try all pairs of task swaps
	 * Returns the candidate for next evaluation (single mission per iteration)
	 */
	public static int[] execute2optPhase(int iteration, int maxIteration) {
		// Try swapping pair of tasks and return the best candidate
		// This is called once per iteration, evaluating one candidate
		
		// Schedule 2-opt move: try swapping tasks i and j
		int taskIdx1 = (iteration / taskNum) % taskNum;  // Which task to swap
		int taskIdx2 = iteration % taskNum;              // With which other task
		
		if (taskIdx1 != taskIdx2) {
			int[] candidate = twoOptCurrentSchedule.clone();
			// Swap task assignments
			int temp = candidate[taskIdx1];
			candidate[taskIdx1] = candidate[taskIdx2];
			candidate[taskIdx2] = temp;
			return candidate;
		} else {
			// Return current if swapping with itself
			return twoOptCurrentSchedule.clone();
		}
	}
	
	/**
	 * Update 2-opt best solution with greedy selection
	 */
	public static void update2optBest(double candidateFitness) {
		if (candidateFitness < twoOptCurrentFitness) {
			// Better solution found, accept it
			twoOptCurrentFitness = candidateFitness;
			if (candidateFitness < twoOptBestFitness) {
				twoOptBestSchedule = twoOptCurrentSchedule.clone();
				twoOptBestFitness = candidateFitness;
			}
		}
		// 2-opt is greedy - doesn't accept worse solutions
	}
	
	/**
	 * Get the best schedule found
	 */
	public static int[] getBestSchedule() {
		System.out.println("[DEBUG-getBestSchedule] currentPhase=" + currentPhase);
		if (currentPhase == 0) {
			System.out.println("[DEBUG-getBestSchedule] Returning debestSchedule, fitness=" + debestFitness);
			return debestSchedule;
		} else {
			System.out.println("[DEBUG-getBestSchedule] Returning twoOptBestSchedule, fitness=" + twoOptBestFitness);
			System.out.println("[DEBUG-getBestSchedule] twoOptBestSchedule is null? " + (twoOptBestSchedule == null));
			if(twoOptBestSchedule != null) {
				System.out.println("[DEBUG-getBestSchedule] twoOptBestSchedule length=" + twoOptBestSchedule.length);
			}
			return twoOptBestSchedule;
		}
	}
	
	/**
	 * Clear all data for re-initialization
	 */
	public static void clear() {
		deSchedules.clear();
		deNextSchedules.clear();
		fitness.clear();
		updatebest.clear();
		
		debestFitness = Double.MAX_VALUE;
		twoOptBestFitness = Double.MAX_VALUE;
		twoOptCurrentFitness = Double.MAX_VALUE;
		
		initFlag = 0;
		currentPhase = 0;
		deStartIndex = 0;
		twoOptStartIndex = 0;
		lastBestDE = Double.MAX_VALUE;
		lastBest2opt = Double.MAX_VALUE;
		deStagnation = 0;
		twoOptStagnation = 0;
	}
}
