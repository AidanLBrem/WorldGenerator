import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
public class FantasyMapTest {
    public static double createHeight(int octaves, int x, int y, double persistence, double scale, double lacunarity, OpenSimplexNoise simplex_noise, int width) {
        double curAmp = 1;
        double frequency = 1;
        double height = 0;


        for (int i = 0; i < octaves; i++) {
            double fNX = x * (2 * Math.PI) / width;
            double a = Math.sin(fNX) * (width / 2) / 3;
            double b = Math.cos(fNX) * (width / 2) / 3;
            double simplexVal = simplex_noise.eval(a * frequency / scale, b * frequency / scale, y * frequency / scale);
            simplexVal = (simplexVal + 1) * curAmp;


            height += simplexVal;


            curAmp *= persistence;
            frequency *= lacunarity;
        }
        height = Math.pow(height, 1.2);
        return height;
    }
    @Test
    public void testTileability() {
        int octaves = 5;
        double persistence = 0.5;
        double scale = 250.0;
        double lacunarity = 2.5;
        // Set different seeds for testing
        long[] seeds = {12345, 67890, 54321, 98765, 11223};
        int[] widths = {100, 200, 300, 400, 1000};


        for (int i = 0; i < seeds.length; i++) {
            long seed = seeds[i];
            OpenSimplexNoise simplex_noise = new OpenSimplexNoise(seed);
            for (int j = 0; j < widths.length; j++) {
                int width = widths[j];
                double[] leftEdgeHeights = new double[width];
                double[] rightEdgeHeights = new double[width];
                double[] leftEdgeMinusOneHeights = new double[width];
                double[] rightEdgePlusOneHeights = new double[width];
                for (int y = 0; y < width; y++) {
                    leftEdgeHeights[y] = createHeight(octaves, 0, y, persistence, scale, lacunarity, simplex_noise, width);
                    rightEdgeHeights[y] = createHeight(octaves, width - 1, y, persistence, scale, lacunarity, simplex_noise, width);
                    leftEdgeMinusOneHeights[y] = createHeight(octaves, -1, y, persistence, scale, lacunarity, simplex_noise, width);
                    rightEdgePlusOneHeights[y] = createHeight(octaves, width, y, persistence, scale, lacunarity, simplex_noise, width);
                }
                for (int y = 0; y < width; y++) {
                    assertEquals(leftEdgeHeights[y], rightEdgePlusOneHeights[y], 0.001, "The map is not tileable along the x-axis for seed " + seed);
                    assertEquals(leftEdgeMinusOneHeights[y], rightEdgeHeights[y], 0.001, "The map is not tileable along the x-axis for seed " + seed);
                }
            }
        }
        System.out.println("All tileability tests passed");
    }


    @Test
    public void testRepeatability() {
        int octaves = 5;
        double persistence = 0.5;
        double scale = 250.0;
        double lacunarity = 2.5;
        // Set different seeds for testing
        long[] seeds = {12345, 67890, 54321, 98765, 11223};
        int[] widths = {100, 200, 300, 400, 1000};


        for (int i = 0; i < seeds.length; i++) {
            long seed = seeds[i];
            OpenSimplexNoise simplex_noise = new OpenSimplexNoise(seed);
            for (int j = 0; j < widths.length; j++) {
                int width = widths[j];
                double[][] heights = new double[width][width];
                for (int x = 0; x < width; x++) { //Generates the height map
                    for (int y = 0; y < width; y++) {
                        double height = createHeight(octaves, x, y, persistence, scale, lacunarity, simplex_noise, width);
                        heights[x][y] = height;
                    }
                }
                for (int x = 0; x < width; x++) {
                    double[] heightsInThisColumn = new double[width];
                    for (int y = 0; y < width; y++) { //Populate the test column
                        double height = heights[x][y];
                        heightsInThisColumn[y] = height;
                    }
                    for (int x2 = x + 1; x2 < width; x2++) { //Check all columns to the right of the test column
                        double[] heightsInTestColumn = new double[width];
                        for (int y = 0; y < width; y++) { //Populate the second test column
                            double height = heights[x2][y];
                            heightsInTestColumn[y] = height;
                        }
                        for (int y = 0; y < width; y++) { //Check if the two columns are the same
                            assertFalse(Arrays.equals(heightsInThisColumn, heightsInTestColumn), "The map is repeatable for seed " + seed + " at column " + x + " and column " + x2);
                        }
                    }


                    //System.out.println("Finished column " + x);
                }
                //ystem.out.println("Finished width " + width);
            }
        }
        System.out.println("All repeatability tests passed");
    }
}