package dacd.cabeza;

import com.hazelcast.core.Hazelcast;
import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.core.IExecutorService;
import com.hazelcast.map.IMap;

import java.io.FileWriter;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.Future;

public class DistributedMatrixMultiplicationHazelcast {

	private static final String MAP_A = "blocksA";
	private static final String MAP_B = "blocksB";

	public static void main(String[] args) throws Exception {

		int[] sizes = {32, 64, 128, 256, 512, 1024, 2048};
		int BLOCK_SIZE = 32; // N debe ser múltiplo de BLOCK_SIZE

		HazelcastInstance hz = Hazelcast.newHazelcastInstance();

		try (FileWriter csv = new FileWriter("results_java_hazelcast.csv")) {
			csv.write("N,blockSize,naiveMs,blockedMs,distributedMs,"
					+ "equalNaiveBlocked,equalNaiveDistributed\n");

			for (int N : sizes) {
				if (N % BLOCK_SIZE != 0) {
					System.out.println("Saltando N=" + N +
							" porque no es múltiplo de BLOCK_SIZE=" + BLOCK_SIZE);
					continue;
				}

				System.out.println("==== N = " + N + " ====");

				double[][] A = new double[N][N];
				double[][] B = new double[N][N];
				initializeMatrix(A);
				initializeMatrix(B);

				double[][] Cnaive = new double[N][N];
				long t0Naive = System.nanoTime();
				naiveMatrixMultiplication(A, B, Cnaive, N);
				long t1Naive = System.nanoTime();
				long naiveMs = (t1Naive - t0Naive) / 1_000_000;
				System.out.println("Naive local: " + naiveMs + " ms");

				double[][] CblockedLocal = new double[N][N];
				long t0BlockLocal = System.nanoTime();
				blockMatrixMultiplication(A, B, CblockedLocal, N, BLOCK_SIZE);
				long t1BlockLocal = System.nanoTime();
				long blockedMs = (t1BlockLocal - t0BlockLocal) / 1_000_000;
				System.out.println("Blocked local: " + blockedMs + " ms");

				IMap<BlockCoordinate, double[][]> blocksA = hz.getMap(MAP_A);
				IMap<BlockCoordinate, double[][]> blocksB = hz.getMap(MAP_B);
				blocksA.clear();
				blocksB.clear();

				Map<BlockCoordinate, double[][]> localBlocksA =
						MatrixBlockUtils.splitIntoBlocks(A, BLOCK_SIZE);
				Map<BlockCoordinate, double[][]> localBlocksB =
						MatrixBlockUtils.splitIntoBlocks(B, BLOCK_SIZE);

				MatrixBlockUtils.putBlocksInIMap(blocksA, localBlocksA);
				MatrixBlockUtils.putBlocksInIMap(blocksB, localBlocksB);

				int numBlocks = N / BLOCK_SIZE;

				IExecutorService exec = hz.getExecutorService("matmulExec");
				List<Future<BlockResult>> futures = new ArrayList<>();

				long t0Dist = System.nanoTime();
				for (int br = 0; br < numBlocks; br++) {
					for (int bc = 0; bc < numBlocks; bc++) {
						BlockMultiplyTask task = new BlockMultiplyTask(
								br, bc, numBlocks, BLOCK_SIZE, MAP_A, MAP_B);
						futures.add(exec.submit(task));
					}
				}

				Map<BlockCoordinate, double[][]> blocksC = new HashMap<>();
				for (Future<BlockResult> f : futures) {
					BlockResult res = f.get();
					blocksC.put(res.getCoordinate(), res.getBlockData());
				}
				long t1Dist = System.nanoTime();
				long distMs = (t1Dist - t0Dist) / 1_000_000;

				double[][] Cdistributed =
						MatrixBlockUtils.composeFromBlocks(blocksC, N, BLOCK_SIZE);

				boolean eqNB = matricesAreEqual(Cnaive, CblockedLocal);
				boolean eqND = matricesAreEqual(Cnaive, Cdistributed);

				System.out.println("Distributed Hazelcast: " + distMs + " ms");
				System.out.println("Naive vs Blocked local iguales?: " + eqNB);
				System.out.println("Naive vs Distributed iguales?: " + eqND);
				System.out.println();

				csv.write(N + "," + BLOCK_SIZE + "," +
						naiveMs + "," + blockedMs + "," + distMs + "," +
						eqNB + "," + eqND + "\n");
				csv.flush();
			}
		} catch (IOException e) {
			e.printStackTrace();
		}

		hz.shutdown();
	}


	private static void initializeMatrix(double[][] m) {
		for (int i = 0; i < m.length; i++) {
			for (int j = 0; j < m[i].length; j++) {
				m[i][j] = Math.random() * 10;
			}
		}
	}

	private static void naiveMatrixMultiplication(double[][] A, double[][] B,
												  double[][] C, int N) {
		for (int i = 0; i < N; i++) {
			for (int j = 0; j < N; j++) {
				double sum = 0;
				for (int k = 0; k < N; k++) {
					sum += A[i][k] * B[k][j];
				}
				C[i][j] = sum;
			}
		}
	}

	private static void blockMatrixMultiplication(double[][] A, double[][] B,
												  double[][] C, int N, int BLOCK_SIZE) {
		for (int i = 0; i < N; i += BLOCK_SIZE) {
			for (int j = 0; j < N; j += BLOCK_SIZE) {
				for (int k = 0; k < N; k += BLOCK_SIZE) {
					multiplyBlock(A, B, C, i, j, k, N, BLOCK_SIZE);
				}
			}
		}
	}

	private static void multiplyBlock(double[][] A, double[][] B, double[][] C,
									  int rowBlock, int colBlock, int kBlock,
									  int N, int BLOCK_SIZE) {
		for (int i = rowBlock; i < Math.min(rowBlock + BLOCK_SIZE, N); i++) {
			for (int j = colBlock; j < Math.min(colBlock + BLOCK_SIZE, N); j++) {
				double sum = 0;
				for (int k = kBlock; k < Math.min(kBlock + BLOCK_SIZE, N); k++) {
					sum += A[i][k] * B[k][j];
				}
				C[i][j] += sum;
			}
		}
	}

	private static boolean matricesAreEqual(double[][] C1, double[][] C2) {
		if (C1.length != C2.length || C1[0].length != C2[0].length) return false;
		for (int i = 0; i < C1.length; i++) {
			for (int j = 0; j < C1[i].length; j++) {
				if (Math.abs(C1[i][j] - C2[i][j]) > 1e-6) {
					return false;
				}
			}
		}
		return true;
	}
}
