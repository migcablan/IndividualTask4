package dacd.cabeza;

import java.io.Serializable;
import java.util.Objects;

public class BlockCoordinate implements Serializable {
	private final int blockRow;
	private final int blockCol;

	public BlockCoordinate(int blockRow, int blockCol) {
		this.blockRow = blockRow;
		this.blockCol = blockCol;
	}

	public int getBlockRow() { return blockRow; }
	public int getBlockCol() { return blockCol; }

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof BlockCoordinate)) return false;
		BlockCoordinate that = (BlockCoordinate) o;
		return blockRow == that.blockRow && blockCol == that.blockCol;
	}

	@Override
	public int hashCode() {
		return Objects.hash(blockRow, blockCol);
	}

	@Override
	public String toString() {
		return "(" + blockRow + "," + blockCol + ")";
	}
}
