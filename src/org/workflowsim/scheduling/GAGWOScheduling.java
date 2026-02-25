package org.workflowsim.scheduling;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

/**
 * The Hybrid DE-GWO (Differential Evolution - Grey Wolf Optimizer) Algorithm
 * Sequential execution: DE phase first, then GWO phase for refinement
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
	
	// ===== GWO Parameters =====
	public static int gwoPopsize;                          // GWO population size (pack size)
	public static int gwoIterations;                       // GWO iterations
	
	// ===== Shared Data =====
	public static int taskNum;                             // Number of tasks
	public static int vmNum;                               // Number of VMs
	
	// ===== DE Phase Variables =====
	public static ArrayList<int[]> deSchedules = new ArrayList<int[]>();
	public static ArrayList<int[]> deNextSchedules = new ArrayList<int[]>();   // Next generation schedules
	public static double debestFitness = Double.MAX_VALUE;
	public static int[] debestSchedule;
	
	// ===== GWO Phase Variables =====
	public static ArrayList<int[]> gwoSchedules = new ArrayList<int[]>();    // Current wolves positions
	public static int[] gwoAlpha;                                             // Best wolf
	public static int[] gwoBeta;                                              // Second best wolf
	public static int[] gwoDelta;                                             // Third best wolf
	public static double gwoAlphaFitness = Double.MAX_VALUE;
	public static double gwoBetaFitness = Double.MAX_VALUE;
	public static double gwoDeltaFitness = Double.MAX_VALUE;
	
	// ===== Control Variables =====
	public static int initFlag = 0;
	public static int currentPhase = 0;                    // 0: DE, 1: GWO
	public static int deStartIndex = 0;                    // Index for DE fitness evaluation
	public static int gwoStartIndex = 0;                   // Index for GWO fitness evaluation
	public static List<Double> fitness = new ArrayList<Double>();
	public static List<Double> updatebest = new ArrayList<Double>();
	private static double[] lastFitness;
	private static double lastBestDE = Double.MAX_VALUE;
	private static double lastBestGWO = Double.MAX_VALUE;
	private static int deStagnation = 0;
	private static int gwoStagnation = 0;
	private static int maxStagnation = 3;
	
	/**
	 * Initialize the hybrid algorithm with random DE population
	 */
	public static void init(int jobNum, int maxVmNum) {
		taskNum = jobNum;
		vmNum = maxVmNum;
		
		// Initialize DE best schedule
		debestSchedule = new int[taskNum];
		
		// Initialize GWO wolves
		gwoAlpha = new int[taskNum];
		gwoBeta = new int[taskNum];
		gwoDelta = new int[taskNum];
		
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
		lastBestGWO = Double.MAX_VALUE;
		deStagnation = 0;
		gwoStagnation = 0;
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

	public static boolean updateGWOStagnation(double bestFitness) {
		if (bestFitness + 1e-9 < lastBestGWO) {
			lastBestGWO = bestFitness;
			gwoStagnation = 0;
			return false;
		}
		gwoStagnation++;
		return gwoStagnation >= maxStagnation;
	}
	
	/**
	 * Initialize GWO phase using best DE solution
	 */
	public static void initGWOPhase(double debestFitnessValue) {
		gwoAlphaFitness = debestFitnessValue;
		gwoAlpha = debestSchedule.clone();
		gwoBetaFitness = Double.MAX_VALUE;
		gwoDeltaFitness = Double.MAX_VALUE;
		lastBestGWO = Double.MAX_VALUE;
		gwoStagnation = 0;
		
		gwoSchedules.clear();
		
		// Initialize pack with variations of the best DE solution
		for (int i = 0; i < gwoPopsize; i++) {
			int[] wolf = debestSchedule.clone();
			// Apply small random perturbations
			if (i > 0) {  // Don't perturb the alpha wolf
				int perturbations = RNG.nextInt(Math.max(1, taskNum / 10));
				for (int p = 0; p < perturbations; p++) {
					int taskIdx = RNG.nextInt(taskNum);
					wolf[taskIdx] = RNG.nextInt(vmNum);
				}
			}
			gwoSchedules.add(wolf);
		}
		
		currentPhase = 1;  // Switch to GWO phase
		gwoStartIndex = 0;
	}
	
	/**
	 * Execute GWO phase - grey wolf hunting strategy
	 */
	public static void executeGWOPhase(int iteration, int maxIteration) {
		if (gwoSchedules.size() == 0) return;
		
		// Calculate a (linearly decreases from 2 to 0)
		double a = 2.0 - (2.0 * iteration / maxIteration);
		
		// Update each wolf's position
		for (int i = 0; i < gwoSchedules.size(); i++) {
			int[] wolf = gwoSchedules.get(i);
			int[] newWolf = new int[taskNum];
			
			for (int j = 0; j < taskNum; j++) {
				// Calculate distances
				double d_alpha = Math.abs(2 * RNG.nextDouble() * gwoAlpha[j] - wolf[j]);
				double d_beta = gwoBeta != null ? Math.abs(2 * RNG.nextDouble() * gwoBeta[j] - wolf[j]) : d_alpha;
				double d_delta = gwoDelta != null ? Math.abs(2 * RNG.nextDouble() * gwoDelta[j] - wolf[j]) : d_alpha;
				
				// Update position based on alpha, beta, delta
				double c1 = 2 * RNG.nextDouble() - 1;
				double c2 = 2 * RNG.nextDouble() - 1;
				double c3 = 2 * RNG.nextDouble() - 1;
				
				double a1 = 2 * a * RNG.nextDouble() - a;
				double a2 = 2 * a * RNG.nextDouble() - a;
				double a3 = 2 * a * RNG.nextDouble() - a;
				
				double x1 = gwoAlpha[j] - a1 * d_alpha;
				double x2 = (gwoBeta != null ? gwoBeta[j] : gwoAlpha[j]) - a2 * d_beta;
				double x3 = (gwoDelta != null ? gwoDelta[j] : gwoAlpha[j]) - a3 * d_delta;
				
				// Average the three influences
				double avg = (x1 + x2 + x3) / 3.0;
				newWolf[j] = Math.max(0, Math.min(vmNum - 1, (int) Math.round(avg)));
			}
			
			gwoSchedules.set(i, newWolf);
		}
	}
	
	/**
	 * Update GWO best wolves based on fitness
	 */
	public static void updateGWOPack(double[] fitnesses) {
		if (fitnesses.length == 0) return;
		
		for (int i = 0; i < Math.min(fitnesses.length, gwoSchedules.size()); i++) {
			if (fitnesses[i] < gwoAlphaFitness) {
				// Update delta <- beta and beta <- alpha
				if (gwoBeta != null) {
					gwoDelta = gwoBeta.clone();
					gwoDeltaFitness = gwoBetaFitness;
				}
				gwoBeta = gwoAlpha.clone();
				gwoBetaFitness = gwoAlphaFitness;
				// Update alpha
				gwoAlpha = gwoSchedules.get(i).clone();
				gwoAlphaFitness = fitnesses[i];
			} else if (fitnesses[i] < gwoBetaFitness) {
				if (gwoBeta != null) {
					gwoDelta = gwoBeta.clone();
					gwoDeltaFitness = gwoBetaFitness;
				}
				gwoBeta = gwoSchedules.get(i).clone();
				gwoBetaFitness = fitnesses[i];
			} else if (gwoDelta == null || fitnesses[i] < gwoDeltaFitness) {
				gwoDelta = gwoSchedules.get(i).clone();
				gwoDeltaFitness = fitnesses[i];
			}
		}
	}
	
	/**
	 * Get the best schedule found
	 */
	public static int[] getBestSchedule() {
		if (currentPhase == 0) {
			return debestSchedule;
		} else {
			return gwoAlpha;
		}
	}
	
	/**
	 * Clear all data for re-initialization
	 */
	public static void clear() {
		deSchedules.clear();
		deNextSchedules.clear();
		gwoSchedules.clear();
		fitness.clear();
		updatebest.clear();
		
		debestFitness = Double.MAX_VALUE;
		gwoAlphaFitness = Double.MAX_VALUE;
		gwoBetaFitness = Double.MAX_VALUE;
		gwoDeltaFitness = Double.MAX_VALUE;
		
		initFlag = 0;
		currentPhase = 0;
		deStartIndex = 0;
		gwoStartIndex = 0;
		lastBestDE = Double.MAX_VALUE;
		lastBestGWO = Double.MAX_VALUE;
		deStagnation = 0;
		gwoStagnation = 0;
	}
}
