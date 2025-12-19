package dacd.cabeza;

import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.core.HazelcastInstanceAware;
import com.hazelcast.map.IMap;

import java.io.Serializable;
import java.util.concurrent.Callable;

public class BlockMultiplyTask
		implements Callable<BlockResult>, Serializable, HazelcastInstanceAware {

	private transient HazelcastInstance hazelcastInstance;

	private final int blockRow;
	private final int blockCol;
	private final int numBlocks;
	private final int blockSize;
	private final String mapNameA;
	private final String mapNameB;

	public BlockMultiplyTask(int blockRow, int blockCol,
							 int numBlocks, int blockSize,
							 String mapNameA, String mapNameB) {
		this.blockRow = blockRow;
		this.blockCol = blockCol;
		this.numBlocks = numBlocks;
		this.blockSize = blockSize;
		this.mapNameA = mapNameA;
		this.mapNameB = mapNameB;
	}

	@Override
	public void setHazelcastInstance(HazelcastInstance hazelcastInstance) {
		this.hazelcastInstance = hazelcastInstance;
	}

	@Override
	public BlockResult call() throws Exception {
		IMap<BlockCoordinate, double[][]> blocksA = hazelcastInstance.getMap(mapNameA);
		IMap<BlockCoordinate, double[][]> blocksB = hazelcastInstance.getMap(mapNameB);

		double[][] cBlock = new double[blockSize][blockSize];

		for (int k = 0; k < numBlocks; k++) {
			BlockCoordinate coordA = new BlockCoordinate(blockRow, k);
			BlockCoordinate coordB = new BlockCoordinate(k, blockCol);

			double[][] aBlock = blocksA.get(coordA);
			double[][] bBlock = blocksB.get(coordB);

			if (aBlock == null || bBlock == null) continue;

			multiplyAddBlock(aBlock, bBlock, cBlock);
		}
		return new BlockResult(new BlockCoordinate(blockRow, blockCol), cBlock);
	}

	private void multiplyAddBlock(double[][] a, double[][] b, double[][] c) {
		int n = a.length;
		for (int i = 0; i < n; i++) {
			for (int j = 0; j < n; j++) {
				double sum = 0.0;
				for (int k = 0; k < n; k++) {
					sum += a[i][k] * b[k][j];
				}
				c[i][j] += sum;
			}
		}
	}
}

