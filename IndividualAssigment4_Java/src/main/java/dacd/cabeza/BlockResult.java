package dacd.cabeza;

import java.io.Serializable;

public class BlockResult implements Serializable {
	private final BlockCoordinate coordinate;
	private final double[][] blockData;

	public BlockResult(BlockCoordinate coordinate, double[][] blockData) {
		this.coordinate = coordinate;
		this.blockData = blockData;
	}

	public BlockCoordinate getCoordinate() { return coordinate; }
	public double[][] getBlockData() { return blockData; }
}
