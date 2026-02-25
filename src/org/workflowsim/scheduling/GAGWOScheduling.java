package org.workflowsim.scheduling;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

/**
 * The Hybrid GA-GWO (Genetic Algorithm - Grey Wolf Optimizer) Algorithm
 * Sequential execution: GA phase first, then GWO phase for refinement
 * 
 * @since FogWorkflowSim Toolkit 1.0
 * @author Hybrid Algorithm Implementation
 */
public class GAGWOScheduling {
	private static final Random RNG = new Random();
	
	// ===== GA Parameters =====
	public static int gaPopsize;                           // GA population size
	public static int gaGenerations;                       // GA generations
	public static double gaCrossoverProb;                  // GA crossover probability
	public static double gaMutationRate;                   // GA mutation probability
	
	// ===== GWO Parameters =====
	public static int gwoPopsize;                          // GWO population size (pack size)
	public static int gwoIterations;                       // GWO iterations
	
	// ===== Shared Data =====
	public static int taskNum;                             // Number of tasks
	public static int vmNum;                               // Number of VMs
	
	// ===== GA Phase Variables =====
	public static ArrayList<int[]> gaSchedules = new ArrayList<int[]>();
	public static ArrayList<int[]> gaNextSchedules = new ArrayList<int[]>();   // Next generation schedules
	public static double gabestFitness = Double.MAX_VALUE;
	public static int[] gabestSchedule;
	public static HashMap<Integer, Double> gaProbs = new HashMap<Integer, Double>();
	public static HashMap<Integer, double[]> gaProbSegments = new HashMap<Integer, double[]>();
	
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
	public static int currentPhase = 0;                    // 0: GA, 1: GWO
	public static int gaStartIndex = 0;                    // Index for GA fitness evaluation
	public static int gwoStartIndex = 0;                   // Index for GWO fitness evaluation
	public static List<Double> fitness = new ArrayList<Double>();
	public static List<Double> updatebest = new ArrayList<Double>();
	private static double[] lastFitness;
	private static double lastBestGA = Double.MAX_VALUE;
	private static double lastBestGWO = Double.MAX_VALUE;
	private static int gaStagnation = 0;
	private static int gwoStagnation = 0;
	private static int maxStagnation = 3;
	
	/**
	 * Initialize the hybrid algorithm with random GA population
	 */
	public static void init(int jobNum, int maxVmNum) {
		taskNum = jobNum;
		vmNum = maxVmNum;
		
		// Initialize GA best schedule
		gabestSchedule = new int[taskNum];
		
		// Initialize GWO wolves
		gwoAlpha = new int[taskNum];
		gwoBeta = new int[taskNum];
		gwoDelta = new int[taskNum];
		
		// Generate initial GA population randomly
		gaSchedules.clear();
		for (int i = 0; i < gaPopsize; i++) {
			int[] schedule = new int[taskNum];
			for (int j = 0; j < taskNum; j++) {
				schedule[j] = RNG.nextInt(vmNum);
			}
			gaSchedules.add(schedule);
		}
		
		initFlag = 1;
		currentPhase = 0;  // Start with GA phase
		gaStartIndex = 0;
		lastBestGA = Double.MAX_VALUE;
		lastBestGWO = Double.MAX_VALUE;
		gaStagnation = 0;
		gwoStagnation = 0;
	}
	
	/**
	 * Execute GA phase - genetic operations (crossover and mutation)
	 * Creates new generation in gaNextSchedules list
	 */
	public static void executeGAPhase() {
		gaNextSchedules.clear();
		
		if (gaSchedules.size() > gaPopsize) {
			// Keep only the current population size
			while (gaSchedules.size() > gaPopsize) {
				gaSchedules.remove(gaSchedules.size() - 1);
			}
		}
		
		if (gaSchedules.size() > 0) {
			// Survival of the fittest: keep top elite fraction, fill rest by crossover.
			int eliteCount = Math.max(1, gaPopsize / 10);
			Integer[] indices = new Integer[gaSchedules.size()];
			for (int i = 0; i < indices.length; i++) {
				indices[i] = i;
			}
			if (lastFitness != null && lastFitness.length >= gaSchedules.size()) {
				Arrays.sort(indices, (a, b) -> Double.compare(lastFitness[a], lastFitness[b]));
			}
			for (int i = 0; i < Math.min(eliteCount, gaSchedules.size()); i++) {
				gaNextSchedules.add(gaSchedules.get(indices[i]).clone());
			}
			while (gaNextSchedules.size() < gaPopsize) {
				int p1Idx = indices[RNG.nextInt(Math.min(eliteCount, indices.length))];
				int p2Idx = indices[RNG.nextInt(Math.min(eliteCount, indices.length))];
				int[] p1 = gaSchedules.get(p1Idx).clone();
				int[] p2 = gaSchedules.get(p2Idx).clone();
				if (RNG.nextDouble() < gaCrossoverProb) {
					int crossPosition = RNG.nextInt(taskNum + 1);
					for (int i = crossPosition; i < taskNum; i++) {
						int temp = p1[i];
						p1[i] = p2[i];
						p2[i] = temp;
					}
				}
				if (RNG.nextDouble() < gaMutationRate) {
					operateGAMutation(p1);
				}
				if (RNG.nextDouble() < gaMutationRate) {
					operateGAMutation(p2);
				}
				gaNextSchedules.add(p1);
				if (gaNextSchedules.size() < gaPopsize) {
					gaNextSchedules.add(p2);
				}
			}
			gaSchedules.clear();
			gaSchedules.addAll(gaNextSchedules);
			gaNextSchedules.clear();
		}
	}
	
	/**
	 * GA Mutation operator: randomly change task assignment
	 */
	private static void operateGAMutation(int[] schedule) {
		int mutationIndex = RNG.nextInt(taskNum);
		int newVmId = RNG.nextInt(vmNum);
		while (schedule[mutationIndex] == newVmId) {
			newVmId = RNG.nextInt(vmNum);
		}
		schedule[mutationIndex] = newVmId;
	}

	public static boolean updateGAStagnation(double bestFitness) {
		if (bestFitness + 1e-9 < lastBestGA) {
			lastBestGA = bestFitness;
			gaStagnation = 0;
			return false;
		}
		gaStagnation++;
		return gaStagnation >= maxStagnation;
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
	 * Helper method for GA selection
	 */
	private static boolean isBetween(double prob, double[] segment) {
		if (segment[0] <= prob && prob <= segment[1])
			return true;
		return false;
	}
	
	/**
	 * Calculate fitness probabilities for GA selection
	 */
	public static void calculateGASegments(double[] fitnesses) {
		gaProbs.clear();
		gaProbSegments.clear();
		lastFitness = fitnesses != null ? fitnesses.clone() : null;
		
		if (fitnesses.length == 0) return;
		
		// Inverse fitness (lower is better, so invert)
		double totalInverse = 0;
		for (double f : fitnesses) {
			if (f > 0) {
				totalInverse += (1.0 / f);
			}
		}
		
		double start = 0;
		for (int i = 0; i < fitnesses.length; i++) {
			double prob = (fitnesses[i] > 0) ? ((1.0 / fitnesses[i]) / totalInverse) : 0;
			gaProbs.put(i, prob);
			
			double end = start + prob;
			double[] segment = new double[2];
			segment[0] = start;
			segment[1] = end;
			gaProbSegments.put(i, segment);
			start = end;
		}
	}
	
	/**
	 * Initialize GWO phase using best GA solution
	 */
	public static void initGWOPhase(double gabestFitnessValue) {
		gwoAlphaFitness = gabestFitnessValue;
		gwoAlpha = gabestSchedule.clone();
		gwoBetaFitness = Double.MAX_VALUE;
		gwoDeltaFitness = Double.MAX_VALUE;
		lastBestGWO = Double.MAX_VALUE;
		gwoStagnation = 0;
		
		gwoSchedules.clear();
		
		// Initialize pack with variations of the best GA solution
		for (int i = 0; i < gwoPopsize; i++) {
			int[] wolf = gabestSchedule.clone();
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
			return gabestSchedule;
		} else {
			return gwoAlpha;
		}
	}
	
	/**
	 * Clear all data for re-initialization
	 */
	public static void clear() {
		gaSchedules.clear();
		gaNextSchedules.clear();
		gwoSchedules.clear();
		gaProbs.clear();
		gaProbSegments.clear();
		fitness.clear();
		updatebest.clear();
		
		gabestFitness = Double.MAX_VALUE;
		gwoAlphaFitness = Double.MAX_VALUE;
		gwoBetaFitness = Double.MAX_VALUE;
		gwoDeltaFitness = Double.MAX_VALUE;
		
		initFlag = 0;
		currentPhase = 0;
		gaStartIndex = 0;
		gwoStartIndex = 0;
		lastBestGA = Double.MAX_VALUE;
		lastBestGWO = Double.MAX_VALUE;
		gaStagnation = 0;
		gwoStagnation = 0;
	}
}
