package dacd.cabeza;

import com.hazelcast.map.IMap;

import java.util.HashMap;
import java.util.Map;

public class MatrixBlockUtils {

	public static Map<BlockCoordinate, double[][]> splitIntoBlocks(double[][] matrix,
																   int blockSize) {
		int n = matrix.length;
		int numBlocks = n / blockSize;
		Map<BlockCoordinate, double[][]> blocks = new HashMap<>();

		for (int br = 0; br < numBlocks; br++) {
			for (int bc = 0; bc < numBlocks; bc++) {
				double[][] block = new double[blockSize][blockSize];
				for (int i = 0; i < blockSize; i++) {
					for (int j = 0; j < blockSize; j++) {
						int row = br * blockSize + i;
						int col = bc * blockSize + j;
						block[i][j] = matrix[row][col];
					}
				}
				blocks.put(new BlockCoordinate(br, bc), block);
			}
		}
		return blocks;
	}

	public static double[][] composeFromBlocks(
			Map<BlockCoordinate, double[][]> blocks, int n, int blockSize) {

		double[][] matrix = new double[n][n];
		int numBlocks = n / blockSize;

		for (int br = 0; br < numBlocks; br++) {
			for (int bc = 0; bc < numBlocks; bc++) {
				BlockCoordinate coord = new BlockCoordinate(br, bc);
				double[][] block = blocks.get(coord);
				if (block == null) continue;
				for (int i = 0; i < blockSize; i++) {
					for (int j = 0; j < blockSize; j++) {
						int row = br * blockSize + i;
						int col = bc * blockSize + j;
						matrix[row][col] = block[i][j];
					}
				}
			}
		}
		return matrix;
	}

	public static void putBlocksInIMap(
			IMap<BlockCoordinate, double[][]> map,
			Map<BlockCoordinate, double[][]> blocks) {
		map.putAll(blocks);
	}
}
