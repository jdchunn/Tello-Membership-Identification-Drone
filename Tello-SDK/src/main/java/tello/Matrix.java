package tello;

import java.util.ArrayList;
import java.util.List;

public class Matrix {
    private final int[][][] matrix;
    private final int xSize;
    private final int ySize;
    private final int zSize;

    public Matrix(int xSize, int ySize, int zSize) {
        this.xSize = xSize;
        this.ySize = ySize;
        this.zSize = zSize;
        this.matrix = new int[xSize][ySize][zSize];
    }

    public int set(int x, int y, int z, int value) {
        if (isInBounds(x, y, z)) {
           return matrix[x][y][z] = value;
        } else {
            return 0;
        }
    }
    public int get(int x, int y, int z) {
        if (isInBounds(x, y, z)) {
            return matrix[x][y][z];
        } else {
            return 0;
        }
    }
    private boolean isInBounds(int x, int y, int z) {
        return x >= 0 && x < xSize &&
               y >= 0 && y < ySize &&
               z >= 0 && z < zSize;
    }

    public void fill(int value) {
        for (int x = 0; x < xSize; x++) {
            for (int y = 0; y < ySize; y++) {
                for (int z = 0; z < zSize; z++) {
                    matrix[x][y][z] = value;
                }
            }
        }
    }

    public int[] findPosition(int value) {
        for (int x = 0; x < xSize; x++) {
            for (int y = 0; y < ySize; y++) {
                for (int z = 0; z < zSize; z++) {
                    if (matrix[x][y][z] == value) {
                        return new int[]{x, y, z};
                    }
                }
            }
        }
        return null; // Not found
    }



    public int getXSize() { 
        return xSize; 
    }
    public int getYSize() { 
        return ySize; 
    }
    public int getZSize() { 
        return zSize; 
    }
}
