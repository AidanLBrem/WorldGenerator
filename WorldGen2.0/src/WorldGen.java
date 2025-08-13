import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.TrayIcon.MessageType;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Scanner;
import java.util.LinkedList;
import java.util.Queue;
import javax.imageio.ImageIO;

public class WorldGen {
    static int width = 1000;
    static int height = 1000;

    static Tile[][] FinalMap = new Tile[width][height];
    static List<Nation> nations = new ArrayList<>();
    static List<City> cities = new ArrayList<>();
    static VoronoiGenerator voronoiGenerator;
    static Random rand = new Random();
    static long heightSeed = rand.nextLong();
    static long ampSeed = rand.nextLong();
    static long tempSeed = rand.nextLong();
    static long humiditySeed = rand.nextLong();
    static long cloudSeed = rand.nextLong();
    static long continentalitySeed = rand.nextLong();
    static OpenSimplexNoise simplex_noise = new OpenSimplexNoise(heightSeed);
    static OpenSimplexNoise continentality_noise = new OpenSimplexNoise(continentalitySeed);
    static OpenSimplexNoise amp_noise = new OpenSimplexNoise(ampSeed);
    static OpenSimplexNoise temp_noise = new OpenSimplexNoise(tempSeed);
    static OpenSimplexNoise humidity_noise = new OpenSimplexNoise(humiditySeed);
    static OpenSimplexNoise cloud_noise = new OpenSimplexNoise(cloudSeed);
    static int iteration = 0;
    static double persistance = 0.5;
    static int octaves = 5;
    static double seaLevel = 0.71;
    static double lacunarity = 2.5;
    static double scale = 250;
    static double riverChance = 0.001;
    static double minHeightForRiver = 0.2;
    static int maxNations = 50;
    static int minNations = 25;
    static int maxNationBorderStrength = 50000;
    static int minNationBorderStrength = 10000;
    static String curDir = System.getProperty("user.dir");
    static Color cityColor = new Color(0,0,0);
    static double tempModifier = 1;
    static double humidityModifier = 1;
    static double noiseCircleRadiusModifier = 6;
    static double percC = 0;
    static double percL = 0;
    static int numContinents = 5;
    static double kmPerDegree = 111.32;
    static double maxHeight = 0;
    static double minHeight = 1000;
    static ArrayList<int[]> continentCenters = new ArrayList<>();
    static List<Tile> weatherPatternStartTiles = new ArrayList<>();
    /*
     * Creates rivers on the map
     * 
     */
    public static void createRivers() {
        boolean[][] visited = new boolean[width][height];
        
        // Iterate over all tiles to find mountains and start rivers
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (FinalMap[x][y].getHeight() > seaLevel + minHeightForRiver && !visited[x][y] && Math.random() < riverChance) {
                    generateRiver(x, y, visited);
                }
            }
        }
    }

    /**
     * Generates a river starting from the given coordinates.
     * The river flows downhill following the steepest descent path.
     * 
     * @param startX The x-coordinate of the river source
     * @param startY The y-coordinate of the river source
     * @param visited A 2D boolean array to track visited tiles
     */
    private static void generateRiver(int startX, int startY, boolean[][] visited) {
        int[] dx = {1, -1, 0, 0, 1, -1, 1, -1};
        int[] dy = {0, 0, 1, -1, 1, -1, -1, 1};
        
        Queue<int[]> queue = new LinkedList<>();
        queue.add(new int[]{startX, startY});
        visited[startX][startY] = true;
        FinalMap[startX][startY].setRiver();
        
        while (!queue.isEmpty()) {
            int[] current = queue.poll();
            int x = current[0];
            int y = current[1];
            
            double currentHeight = FinalMap[x][y].getHeight();
            double steepest = 0;
            int steepestX = -1;
            int steepestY = -1;
            
            for (int i = 0; i < dx.length; i++) {
                int newX = (x + dx[i] + width) % width;
                int newY = y + dy[i];
                
                if (newY >= 0 && newY < height) {
                    if (!visited[newX][newY]) {
                        double newHeight = FinalMap[newX][newY].getHeight();
                        
                        if (newHeight < currentHeight && newHeight > seaLevel && currentHeight - newHeight > steepest) {
                            steepest = currentHeight - newHeight;
                            steepestX = newX;
                            steepestY = newY;
                        }
                    }
                }
            }
            
            for (int riverEffectX = -3; riverEffectX <= 3; riverEffectX++) {
                for (int riverEffectY = -3; riverEffectY <= 3; riverEffectY++) {
                    // Now we safely access the array because we've checked the boundaries
                    int newX = (x + riverEffectX + width) % width;
                    int newY = y + riverEffectY;
                    if (newY >= 0 && newY < height) {
                        if (!FinalMap[newX][newY].riverBuff) {
                            double humidityMod = Math.pow(FinalMap[newX][newY].humidity, 0.5);
                            //System.out.println(FinalMap[newX][newY].humidity + " river buff turns into " + humidityMod);
                            FinalMap[newX][newY].setHumidity(Math.min(humidityMod, 1));
                            FinalMap[newX][newY].riverBuff = true;
                        }
                    }
                }
            }
            
            if (steepestX != -1 && steepestY != -1) {
                visited[steepestX][steepestY] = true;
                FinalMap[steepestX][steepestY].setRiver();
                queue.add(new int[]{steepestX, steepestY});
            } else {
                int[] lowestCoords = new int[] {-1, -1};
                double lowestHeight = 1;
                
                for (int i = 0; i < dx.length; i++) {
                    int newX = (x + dx[i] + width) % width;
                    int newY = y + dy[i];
                    
                    if (newY >= 0 && newY < height && !visited[newX][newY]) {
                        double newHeight = FinalMap[newX][newY].getHeight();
                        
                        if (newHeight <= seaLevel) {
                            return;
                        }
                        
                        if (newHeight < lowestHeight) {
                            lowestHeight = newHeight;
                            lowestCoords = new int[] {newX, newY};
                        }
                    }
                }
                
                if (lowestHeight != 1) {
                    visited[lowestCoords[0]][lowestCoords[1]] = true;
                    FinalMap[lowestCoords[0]][lowestCoords[1]].setRiver();
                    queue.add(lowestCoords);
                }
            }
        }
    }
    /**
     * Generates nations and starting city
     * Finds a valid location for the city and then floods fills the border
     */
    public static void generateNationsAndCities() {
        int numNations = rand.nextInt(maxNations - minNations) + minNations; 
        
        for (int i = 0; i < numNations; i++) {
            Color nationColor = new Color(rand.nextInt(256), rand.nextInt(256), rand.nextInt(256));
            Nation nation = new Nation(nationColor);
            nations.add(nation);

            // Add a maximum attempt limit to prevent infinite loops
            int maxAttempts = 1000;
            int attempts = 0;
            int x = 0, y = 0;
            boolean foundValidLocation = false;
            
            do {
                x = rand.nextInt(width);
                y = rand.nextInt(height);
                attempts++;
                
                // Either we find a valid location or we've exceeded max attempts
                if ((isValidCityLocation(x, y) && FinalMap[x][y].isRiver() == false) || attempts >= maxAttempts) {
                    foundValidLocation = true;
                }
            } while (!foundValidLocation);
            
            // If we couldn't find an ideal location after many attempts,
            // relax some criteria
            if (attempts >= maxAttempts) {
                // Look for any non-ocean, non-river tile
                do {
                    x = rand.nextInt(width);
                    y = rand.nextInt(height);
                    attempts++;
                    // Just check for basic habitability - not ocean and not river
                } while (!(basicHabitability(x, y) && FinalMap[x][y].isRiver() == false) && FinalMap[x][y].nation == null);
                
                System.out.println("Couldn't find ideal city location for nation " + i + 
                                  ". Placed at non-ideal location.");
            }

            City city = new City(x, y, nation);
            cities.add(city);
            nation.addCity(city);
            PriorityQueue<int[]> nationBorderQueue = new PriorityQueue<int[]>(new Comparator<int[]>() {
                public int compare(int[] a, int[] b) { //Compares two tiles based on their rating and the square of their distance to the capital
                    /*int aRating = (int) (getTileRating(a[0], a[1]));
                    int bRating = (int) (getTileRating(b[0], b[1]));
                    if (a[2] == 1) {
                        //aRating += 10000;
                    }
                    if (b[2] == 1) {
                        //bRating += 10000;
                    }
    
                    int aDistance = (int) (Math.pow(distance(a[0], city.getX(), a[1], city.getY()), 2));
                    int bDistance = (int) (Math.pow(distance(b[0], city.getX(), b[1], city.getY()), 2));
    
                    return (int) ((aRating * aDistance) - (bRating * bDistance));
                }*/
                double aRating = getTileRating(a[0], a[1]);
                double aDistance = Math.pow(distance(a[0], city.getX(), a[1], city.getY()), 3.0);
                double bRating = getTileRating(b[0], b[1]);
                double bDistance = Math.pow(distance(b[0], city.getX(), b[1], city.getY()), 3.0);
                double aRiverPenalty = a[2] == 1 ? 10 : 1;
                double bRiverPenalty = b[2] == 1 ? 10 : 1;  
                double aBorderPenalty = a[3] == 1 ? 10000 : 1;
                double bBorderPenalty = b[3] == 1 ? 10000 : 1;
                double aFinalRating = aRating * aDistance * aRiverPenalty * aBorderPenalty;
                double bFinalRating = bRating * bDistance * bRiverPenalty * bBorderPenalty;
                return (int) Double.compare(aFinalRating, bFinalRating);
                //return 1;
            }
            });
            nation.setExpansionQueue(nationBorderQueue);
            nation.addToExpansionQueue(new int[] {city.getX(), city.getY()});
            nation.setExpansionRadius(rand.nextInt(maxNationBorderStrength - minNationBorderStrength) + minNationBorderStrength);
            //drawBordersLegacy(city);
            //cityColor = new Color(cityColor.getRed()+3, cityColor.getGreen()+3, cityColor.getBlue()+3);
        }

        for (int i = 0; i < 10000; i++) {
            boolean nationsStillExpanding = false;
            for (Nation n : nations) {
                if (!n.getExpansionQueue().isEmpty() && n.getExpansionRadius() > 0) {
                    nationsStillExpanding = true;
                    drawBorders(n);
                }
                else {
                    continue;
                }
            }

            if (i % 1000 == 0) {
                System.out.println("Year " + i);
                try {
                    buildImage(FinalMap, false, false, false, true, false, false, false);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }

            if (nationsStillExpanding == false) {
                break;
            }
            
        }
    }

    /**
     * Checks if a tile is basicallly habitable
     * Not ocean, not occupied
     * @Param x - x coordinate
     * @Param y - y coordinate
     * @Return true if basicallly habitable
     */
    private static boolean basicHabitability(int x, int y) {
        return ((FinalMap[x][y].terrain != terrainType.Ocean || (FinalMap[x][y].terrain == terrainType.Ocean && FinalMap[x][y].subTerrain == subTerrainType.IceSheet)));
    }

    private static boolean riverInThisDirection(int startX, int startY, int[] searchDirection) {
        boolean movingUp = false;
        boolean movingRight = false;
        int searchX = (startX+searchDirection[0] + width) % width;
        int searchY = (startY+searchDirection[1]);
        //System.out.println("Searching for river in the direction of " + searchX + " " + searchY + " from " + startX + " " + startY);
        if (searchDirection[0] > 0) {
            movingRight = true;
        }

        if (searchDirection[1] > 0) {
            movingUp = true;
        }

        if (FinalMap[searchX][searchY].isRiver()) {
            return true;
        }

        if (movingRight) {
            for (int y = startY - 1; y <= startY + 1; y++) {
                if (y < 0 || y >= height) {
                    continue;
                }
                if (FinalMap[searchX][y].isRiver()) {
                    //System.out.println(startX + " " + startY);
                    //System.out.println("River in the right direction " + (startX + 1) + " " + y);
                    return true;
                }
            }
        }

        else if (startX != searchX) {
            for (int y = startY - 1; y <= startY + 1; y++) {
                if (y < 0 || y >= height) {
                    continue;
                }
                if (FinalMap[searchX][y].isRiver()) {
                        //System.out.println(startX + " " + startY);
                        //System.out.println("River in the left direction " + (startX - 1) + " " + y);
                    return true;
                }
            }
        }

        if (movingUp) {
            if (startY + 1 < height) {
                for (int x = startX - 1; x <= startX + 1; x++) {
                    if (FinalMap[(x + width) % width][startY+1].isRiver()) {
                        //System.out.println(startX + " " + startY);
                        //System.out.println("River in the up direction " + x + " " + (startY + 1));
                        return true;
                    }
                }

            }
        }

        else if (startY != searchY) {
            if (startY - 1 >= 0) {
                for (int x = startX - 1; x <= startX + 1; x++) {
                    if (FinalMap[(x + width) % width][startY-1].isRiver()) {
                        //System.out.println(startX + " " + startY);
                        //System.out.println("River in the down direction " + x + " " + (startY - 1));
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean otherBorderInThisDirection(int startX, int startY, int[] searchDirection, Nation nation) {
        boolean movingUp = false;
        boolean movingRight = false;
        int searchX = (startX+searchDirection[0] + width) % width;
        int searchY = (startY+searchDirection[1]);
        //System.out.println("Searching for river in the direction of " + searchX + " " + searchY + " from " + startX + " " + startY);
        if (searchDirection[0] > 0) {
            movingRight = true;
        }

        if (searchDirection[1] > 0) {
            movingUp = true;
        }


        if (movingRight) {
            for (int y = startY - 1; y <= startY + 1; y++) {
                if (y < 0 || y >= height) {
                    continue;
                }
                if (FinalMap[searchX][y].getNation() != nation && FinalMap[searchX][y].getNation() != null) {
                //System.out.println(startX + " " + startY);
                //System.out.println("Other border in the right direction " + (startX + 1) + " " + y);
                return true;
                }
            }
        }

        else if (startX != searchX) {
            for (int y = startY - 1; y <= startY + 1; y++) {
                if (y < 0 || y >= height) {
                    continue;
                }
                if (FinalMap[searchX][y].getNation() != nation && FinalMap[searchX][y].getNation() != null) {
                    //System.out.println(startX + " " + startY);
                    //System.out.println("Other border in the left direction " + (startX - 1) + " " + y);
                    return true;
                }
            }
        }

        if (movingUp) {
            if (startY + 1 < height) {
                for (int x = startX - 1; x <= startX + 1; x++) {
                    if (FinalMap[(x + width) % width][searchY].getNation() != nation && FinalMap[(x + width) % width][searchY].getNation() != null) {
                        //System.out.println(startX + " " + startY);
                        //System.out.println("Other border in the up direction " + x + " " + (startY + 1));
                        return true;
                    }
                }

            }
        }

        else if (startY != searchY) {
            for (int x = startX - 1; x <= startX + 1; x++) {
                if (x < 0 || x >= width) {
                    continue;
                }
                if (FinalMap[(x + width) % width][searchY].getNation() != nation && FinalMap[(x+width) % width][searchY].getNation() != null) {
                    //System.out.println(startX + " " + startY);
                    //System.out.println("Other border in the down direction " + x + " " + (startY - 1));
                    return true;
                }
            }
        }
        return false;
    }
    /**
     * Gets a rating for a tile
     * Height, temp, humidity, terrain, river proximity
     * @Param x - x coordinate
     * @Param y - y coordinate
     * @Return rating
     */
    
    private static double getTileRating(int x, int y) {
        Tile tile = FinalMap[x][y];
        double tileRating = 1.0;
        // Height-based penalty/bonus with gradient
        double heightDiff = tile.getHeight() - (seaLevel + 0.25);
        if (heightDiff > 0) {
            tileRating += Math.min(2.0, heightDiff * 2.0); // Steeper penalty for higher elevation
        } else if (heightDiff < -0.1) {
            tileRating -= Math.min(0.5, Math.abs(heightDiff) * 1.5); // Small bonus for slightly lower elevation
        }
        // Temperature suitability with quadratic scaling
        double temp = tile.getTemp();
        double tempDeviation = Math.abs(temp - 15.0); // Optimal temp around 15°C
        if (tempDeviation > 5) {
            tileRating += (tempDeviation - 5) * 0.2; // Increasing penalty beyond 5°C deviation
        }
        // Humidity suitability with non-linear scaling
        double humidity = tile.getHumidity();
        double humidityDeviation = Math.abs(humidity - 0.5); // Optimal humidity around 0.5
        if (humidityDeviation > 0.2) {
            tileRating += (humidityDeviation - 0.2) * 3.0; // Strong penalty for extreme humidity
        }
        // Terrain type modifiers
        terrainType terrainType = tile.terrain;
        subTerrainType subTerrainType = tile.subTerrain;

        switch (subTerrainType) {
            case RainForest:
                tileRating += 0.25; // Slight penalty for rainforests
                break;
            case Tropical:
                tileRating -= 0.2; // Slight bonus for tropical
                break;
            case Forest:
                tileRating += 0.0; // Slight penalty for forests
                break;
            case Plains:
                tileRating -= 0.5; // Slight bonus for plains
                break;
            case Savanna:
                tileRating -= 0.2; // Slight bonus for savannas
                break;
            case Desert:
                tileRating += 1.0; // Significant penalty for deserts
                break;
            case Boreal:
                tileRating += 0.25; // Slight penalty for boreal forests
                break;
            case Tundra:
                tileRating += 0.5; // Slight penalty for tundra
                break;
            case Arctic:
                tileRating += 1.0; // Significant penalty for arctic
                break;
            case IceSheet:
                tileRating += 2.0; // Extreme penalty for ice sheets
                break;
            case Shrubland:
                tileRating += 0.25; // Slight penalty for shrublands
                break;
            case Taiga:
                tileRating += 1.0; // Slight penalty for taigas
                break;
        }
        

        // River proximity bonus (scaled by distance)
        if (hasRiverNearby(x, y) && FinalMap[x][y].isRiver() == false) {
            tileRating /= 3.0;
        }

        if (FinalMap[x][y].isRiver()) {
            tileRating *= 50;
        }

        if (terrainType == terrainType.Mountian) {
            tileRating *= 2.0; // Significant penalty for mountains
        }
        return tileRating;
    }

    /**
     * Draws the borders of a city
     * @Param city - capital city
     */

     private static void drawBorders(Nation nation) {
        int[] position = (int[]) nation.getExpansionQueue().poll();
        int x = position[0];
        int y = position[1];
        FinalMap[x][y].setNation(nation);
        nation.setVisited(x, y, true);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                int nx = (x + dx + width) % width;
                int ny = y + dy;

                if (ny >= 0 && ny < height) { //basic checks to ensure compilation
                    if (FinalMap[nx][ny].getNation() != nation && FinalMap[nx][ny].getNation() != null) { //not the same nation
                        continue;
                    }
                    else if (basicHabitability(nx, ny) && !nation.isVisited(nx, ny)) {
                        //System.out.println("Filling tile " + bestTile[0] + " " + bestTile[1]);
                        //System.out.println("Filling tile " + nx + " " + ny);
                        boolean isBorder = otherBorderInThisDirection(x, y, new int[] {dx, dy}, nation);
                        double tileCost = getTileRating(nx, ny);
                        if (isBorder) {
                            tileCost *= 100;
                        }
                        nation.setExpansionRadius(nation.getExpansionRadius() - tileCost);
                        //System.out.println("Tile rating is " + getTileRating(nx, ny));
                        //System.out.println("Flood fill strength is " + floodFillStrength);
                        //System.out.println(minTileRating);
                        nation.addToExpansionQueue(new int[] {nx, ny, riverInThisDirection(x, y, new int[] {dx, dy}) ? 1 : 0, isBorder ? 1 : 0});
                        nation.setVisited(nx, ny, true);
                    }
                }
            }
        }
    }

    
    /**
     * Checks if a tile is a valid city location    
     * @Param x - x coordinate
     * @Param y - y coordinate
     * @Return true if valid
     */

    private static boolean isValidCityLocation(int x, int y) {
        //A city can be created when the tile is not an ocean, not a river, not a mountain, and not occupied, along with the correct temperature and humidity
        Tile tile = FinalMap[x][y];
        return tile.getHeight() < seaLevel + 0.25 && tile.getHeight() > seaLevel
                && (tile.subTerrain != subTerrainType.IceSheet && tile.subTerrain != subTerrainType.Arctic && (tile.subTerrain != subTerrainType.Desert || (tile.subTerrain == subTerrainType.Desert && hasRiverNearby(x, y))) 
                && tile.getNation() == null);
    }

    /**
     * Checks if a tile has a river nearby  
     * @Param x - x coordinate
     * @Param y - y coordinate
     * @Return true if there is a river within a 10 tile radius
     */

    private static boolean hasRiverNearby(int x, int y) {
        int radius = 5; // Check within a 5-tile radius
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                int nx = (x + dx + width) % width;
                int ny = y + dy;
                if (ny >= 0 && ny < height) {
                    if (FinalMap[nx][ny].isRiver()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static void main(String args[]) {
        Scanner scanner = new Scanner(System.in);

        // Voronoi diagram generation with user input

        
        createBasicHeightMap();
        System.out.println("\n=== Voronoi Diagram Generation ===");
        System.out.println("Would you like to generate a Voronoi diagram? (y/n)");
        String generateVoronoi = scanner.next().toLowerCase();

        if (generateVoronoi.equals("y")) {
            System.out.println("Choose action:");
            System.out.println("1. Generate new Voronoi diagram");
            System.out.println("2. Load Voronoi pattern from file");
            int voronoiAction = scanner.nextInt();
            
            if (voronoiAction == 1) {
                // Generate new Voronoi diagram
                System.out.println("Choose Voronoi type:");
                System.out.println("1. Standard Voronoi");
                System.out.println("2. Weighted Voronoi (for climate zones, resource regions, etc.)");
                int voronoiType = scanner.nextInt();
                
                System.out.println("How many Voronoi nodes would you like to generate? (10-200)");
                int numNodes = Math.min(200, Math.max(10, scanner.nextInt()));
                
                System.out.println("Place nodes only on land? (y/n)");
                boolean landNodesOnly = scanner.next().toLowerCase().equals("y");
                
                if (voronoiType == 1) {
                    // Standard Voronoi
                    System.out.println("Minimum distance between nodes (0-100, 0 for no minimum):");
                    double minDistance = Math.min(100.0, Math.max(0.0, scanner.nextDouble()));
                    
                    System.out.println("Add noise to Voronoi borders? (y/n)");
                    boolean addNoise = scanner.next().toLowerCase().equals("y");
                    
                    double noiseFactor = 0.0;
                    if (addNoise) {
                        System.out.println("Noise factor (0.0-1.0):");
                        noiseFactor = Math.min(1.0, Math.max(0.0, scanner.nextDouble()));
                    }
                    
                    generateVoronoiDiagram(numNodes, landNodesOnly, minDistance, addNoise, noiseFactor);
                } else {
                    // Weighted Voronoi
                    System.out.println("Use weighted nodes (different influence for each region)? (y/n)");
                    boolean weightedNodes = scanner.next().toLowerCase().equals("y");
                    
                    System.out.println("Border blend factor (0.0-1.0, 0 for sharp borders):");
                    double blendFactor = Math.min(1.0, Math.max(0.0, scanner.nextDouble()));
                    
                    createWeightedVoronoiMap(numNodes, landNodesOnly, weightedNodes, blendFactor);
                }
                
                // Ask if user wants to save this pattern
                System.out.println("Save this Voronoi pattern for future use? (y/n)");
                if (scanner.next().toLowerCase().equals("y")) {
                    System.out.println("Enter filename to save pattern:");
                    String filename = scanner.next();
                    voronoiGenerator.saveVoronoiPattern(curDir + "\\" + filename + ".voronoi");
                }
            } else {
                // Load existing Voronoi pattern
                System.out.println("Enter filename to load pattern from:");
                String filename = scanner.next();
                
                if (voronoiGenerator == null) {
                    voronoiGenerator = new VoronoiGenerator(FinalMap, width, height, rand.nextLong());
                }
                
                boolean success = voronoiGenerator.loadVoronoiPattern(curDir + "\\" + filename + ".voronoi");
                if (!success) {
                    System.out.println("Failed to load Voronoi pattern. Continuing without Voronoi.");
                }
            }
            
            try {
                buildImage(FinalMap, false, false, false, false, false, false, true);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        try {
            buildImage(FinalMap, true, false, false, false, false, false, false);
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        
        try {
            buildImage(FinalMap, false, false, false, false, true, false, false);
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        System.out.println("Enter temperature anomaly (in C):");
        tempModifier = scanner.nextDouble();
        System.out.println("Enter humidity modifier:");
        humidityModifier = scanner.nextDouble();
        addTempLayer();
        try {
            buildImage(FinalMap, false, true, false, false, false, false, false);
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        try {
            buildImage(FinalMap, false, false, false, false, false, false, false);
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        
        addRainfallLayer();        
        try {
            buildImage(FinalMap, false, false, false, false, false, true, false);
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        
        addHumidityLayer();
        try {
            buildImage(FinalMap, false, false, true, false, false, false, false);
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        try {
            buildImage(FinalMap, false, false, false, false, false, false, false);
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        createRivers(); // Add this line to generate rivers
        try {
            buildImage(FinalMap, false, false, false, false, false, false, false);
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        generateNationsAndCities();
        try {
            buildImage(FinalMap, false, false, false, false, false, false, false);
        } catch (IOException e) {
            e.printStackTrace();
        }
        try {
            buildImage(FinalMap, false, false, false, true, false, false, false);
        } catch (IOException e) {
            e.printStackTrace();
        }
        
        
        // Calculate nation strengths and display ranking
        calculateAndDisplayNationStrengths();
    }
    
    /**
     * Calculates strengths for all nations and displays them in order of strength
     */
    public static void calculateAndDisplayNationStrengths() {
        System.out.println("\n=== NATION STRENGTH RANKINGS ===");
        
        // Calculate strength for each nation
        for (Nation nation : nations) {
            nation.calculateStrength(FinalMap);
        }
        
        // Create a copy of nations list for sorting
        List<Nation> rankedNations = new ArrayList<>(nations);
        
        // Sort nations by strength (descending order)
        Collections.sort(rankedNations, new Comparator<Nation>() {
            @Override
            public int compare(Nation n1, Nation n2) {
                return Double.compare(n2.getStrength(), n1.getStrength());
            }
        });
        
        // Display nation rankings
        System.out.println("Color      | Rank | Strength | Territory Size | Cities | Primary Terrain");
        System.out.println("-----------|------|----------|----------------|--------|----------------");
        
        for (int i = 0; i < rankedNations.size(); i++) {
            Nation nation = rankedNations.get(i);
            
            // Count territory size
            int territorySize = 0;
            // Track terrain types to find the primary terrain
            int[] terrainCounts = new int[subTerrainType.values().length];
            
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    if (FinalMap[x][y].getNation() == nation) {
                        territorySize++;
                        if (FinalMap[x][y].subTerrain != null) {
                            terrainCounts[FinalMap[x][y].subTerrain.ordinal()]++;
                        }
                    }
                }
            }
            
            // Find the primary terrain
            subTerrainType primaryTerrain = null;
            int maxTerrainCount = 0;
            for (int j = 0; j < terrainCounts.length; j++) {
                if (terrainCounts[j] > maxTerrainCount) {
                    maxTerrainCount = terrainCounts[j];
                    primaryTerrain = subTerrainType.values()[j];
                }
            }
            
            // Display nation information
            System.out.printf("%-11s| %-4d | %-9.2f | %-14d | %-6d | %s%n", 
                    formatColor(nation.getColor()),
                    i + 1, 
                    nation.getStrength(), 
                    territorySize,
                    nation.getCities().size(),
                    primaryTerrain != null ? primaryTerrain.toString() : "Unknown");
        }
        
        System.out.println("\nStrongest nation has a strength of: " + rankedNations.get(0).getStrength());
        System.out.println("Weakest nation has a strength of: " + rankedNations.get(rankedNations.size() - 1).getStrength());
        System.out.println("Strength ratio (strongest/weakest): " + 
                String.format("%.2f", rankedNations.get(0).getStrength() / rankedNations.get(rankedNations.size() - 1).getStrength()));
        
        // Generate a strength map image
        try {
            buildStrengthMapImage(FinalMap, rankedNations);
            generateStrengthReport(rankedNations);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static String formatColor(Color color) {
        return String.format("%d,%d,%d", color.getRed(), color.getGreen(), color.getBlue());
    }
    
    /**
     * Generates an HTML report with detailed information about nation strengths
     * 
     * @param rankedNations Nations sorted by strength
     * @throws IOException If the file cannot be written
     */
    public static void generateStrengthReport(List<Nation> rankedNations) throws IOException {
        StringBuilder html = new StringBuilder();
        
        // Start HTML document
        html.append("<!DOCTYPE html>\n");
        html.append("<html>\n");
        html.append("<head>\n");
        html.append("  <title>Nation Strength Report</title>\n");
        html.append("  <style>\n");
        html.append("    body { font-family: Arial, sans-serif; margin: 20px; }\n");
        html.append("    h1 { color: #333; }\n");
        html.append("    table { border-collapse: collapse; width: 100%; margin-top: 20px; }\n");
        html.append("    th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }\n");
        html.append("    th { background-color: #f2f2f2; }\n");
        html.append("    tr:nth-child(even) { background-color: #f9f9f9; }\n");
        html.append("    .nation-color { width: 20px; height: 20px; display: inline-block; }\n");
        html.append("    .strength-bar { height: 20px; background-color: #4CAF50; }\n");
        html.append("  </style>\n");
        html.append("</head>\n");
        html.append("<body>\n");
        
        // Header
        html.append("  <h1>Nation Strength Report</h1>\n");
        
        // Summary
        html.append("  <h2>Summary</h2>\n");
        html.append("  <p>Total Nations: ").append(rankedNations.size()).append("</p>\n");
        html.append("  <p>Strongest Nation: Strength of ").append(String.format("%.2f", rankedNations.get(0).getStrength())).append("</p>\n");
        html.append("  <p>Weakest Nation: Strength of ").append(String.format("%.2f", rankedNations.get(rankedNations.size()-1).getStrength())).append("</p>\n");
        
        // Nation Table
        html.append("  <h2>Nation Rankings</h2>\n");
        html.append("  <table>\n");
        html.append("    <tr>\n");
        html.append("      <th>Rank</th>\n");
        html.append("      <th>Color</th>\n");
        html.append("      <th>Strength</th>\n");
        html.append("      <th>Relative Strength</th>\n");
        html.append("      <th>Territory Size</th>\n");
        html.append("      <th>Cities</th>\n");
        html.append("      <th>Primary Terrain</th>\n");
        html.append("      <th>Rivers</th>\n");
        html.append("    </tr>\n");
        
        // Get max strength for normalization
        double maxStrength = rankedNations.get(0).getStrength();
        
        for (int i = 0; i < rankedNations.size(); i++) {
            Nation nation = rankedNations.get(i);
            Color nationColor = nation.getColor();
            
            // Calculate nation statistics
            int territorySize = 0;
            int riverCount = 0;
            int[] terrainCounts = new int[subTerrainType.values().length];
            
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    if (FinalMap[x][y].getNation() == nation) {
                        territorySize++;
                        if (FinalMap[x][y].isRiver()) {
                            riverCount++;
                        }
                        if (FinalMap[x][y].subTerrain != null) {
                            terrainCounts[FinalMap[x][y].subTerrain.ordinal()]++;
                        }
                    }
                }
            }
            
            // Find primary terrain
            subTerrainType primaryTerrain = null;
            int maxTerrainCount = 0;
            for (int j = 0; j < terrainCounts.length; j++) {
                if (terrainCounts[j] > maxTerrainCount) {
                    maxTerrainCount = terrainCounts[j];
                    primaryTerrain = subTerrainType.values()[j];
                }
            }
            
            // Calculate percent of max strength
            int strengthPercent = (int)((nation.getStrength() / maxStrength) * 100);
            
            // Add row to table
            html.append("    <tr>\n");
            html.append("      <td>").append(i + 1).append("</td>\n");
            html.append("      <td><div class='nation-color' style='background-color: rgb(")
                .append(nationColor.getRed()).append(",").append(nationColor.getGreen()).append(",").append(nationColor.getBlue())
                .append(");'></div></td>\n");
            html.append("      <td>").append(String.format("%.2f", nation.getStrength())).append("</td>\n");
            html.append("      <td><div class='strength-bar' style='width: ").append(strengthPercent).append("%;'></div></td>\n");
            html.append("      <td>").append(territorySize).append("</td>\n");
            html.append("      <td>").append(nation.getCities().size()).append("</td>\n");
            html.append("      <td>").append(primaryTerrain != null ? primaryTerrain.toString() : "Unknown").append("</td>\n");
            html.append("      <td>").append(riverCount).append("</td>\n");
            html.append("    </tr>\n");
        }
        
        html.append("  </table>\n");
        
        // Terrain Distribution Section
        html.append("  <h2>Terrain Distribution</h2>\n");
        html.append("  <p>This section shows the terrain distribution across nations.</p>\n");
        
        // Add table for terrain distribution
        html.append("  <table>\n");
        html.append("    <tr>\n");
        html.append("      <th>Nation Rank</th>\n");
        
        // Add column for each terrain type
        for (subTerrainType terrain : subTerrainType.values()) {
            html.append("      <th>").append(terrain.toString()).append("</th>\n");
        }
        
        html.append("    </tr>\n");
        
        // Add rows for each nation
        for (int i = 0; i < rankedNations.size(); i++) {
            Nation nation = rankedNations.get(i);
            
            // Count terrain types
            int[] terrainCounts = new int[subTerrainType.values().length];
            int totalTerritorySize = 0;
            
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    if (FinalMap[x][y].getNation() == nation) {
                        totalTerritorySize++;
                        if (FinalMap[x][y].subTerrain != null) {
                            terrainCounts[FinalMap[x][y].subTerrain.ordinal()]++;
                        }
                    }
                }
            }
            
            // Add row
            html.append("    <tr>\n");
            html.append("      <td>").append(i + 1).append("</td>\n");
            
            // Add percentage for each terrain type
            for (int j = 0; j < terrainCounts.length; j++) {
                double percentage = (totalTerritorySize > 0) ? (terrainCounts[j] * 100.0 / totalTerritorySize) : 0;
                html.append("      <td>").append(String.format("%.1f%%", percentage)).append("</td>\n");
            }
            
            html.append("    </tr>\n");
        }
        
        html.append("  </table>\n");
        
        // End HTML document
        html.append("</body>\n");
        html.append("</html>\n");
        
        // Write to file
        File reportFile = new File(curDir + "\\nation_strength_report.html");
        java.io.FileWriter writer = new java.io.FileWriter(reportFile);
        writer.write(html.toString());
        writer.close();
        
        System.out.println("Nation strength report generated: " + reportFile.getAbsolutePath());
    }
    
    /**
     * Builds an image showing nations colored by their strength
     * Strong nations appear in red, weak nations in blue
     * 
     * @param tiles The world map tiles
     * @param rankedNations Nations sorted by strength (strongest first)
     * @throws IOException If the image cannot be written
     */
    public static void buildStrengthMapImage(Tile[][] tiles, List<Nation> rankedNations) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        
        // Get max and min strength for normalization
        double maxStrength = rankedNations.get(0).getStrength();
        double minStrength = rankedNations.get(rankedNations.size() - 1).getStrength();
        double strengthRange = maxStrength - minStrength;
        
        // Create a color mapping for each nation based on its strength
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                Tile tile = FinalMap[x][y];
                Color color;
                
                if (tile.getNation() != null) {
                    // Calculate color based on nation strength (red = strong, blue = weak)
                    double normalizedStrength = (tile.getNation().getStrength() - minStrength) / strengthRange;
                    
                    int red = (int)(255 * normalizedStrength);
                    int blue = (int)(255 * (1 - normalizedStrength));
                    int green = 0;
                    
                    color = new Color(red, green, blue);
                } else if (tile.terrain == terrainType.Ocean) {
                    // Ocean
                    color = new Color(0, 0, 100);
                } else {
                    // Unclaimed land
                    color = new Color(200, 200, 200);
                }
                
                // Apply the color
                image.setRGB(x, y, color.getRGB());
            }
        }
        
        // Mark cities with yellow dots
        for (City city : cities) {
            int radius = 5;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    int nx = (city.getX() + dx + width) % width;
                    int ny = city.getY() + dy;
                    if (ny >= 0 && ny < height) {
                        image.setRGB(nx, ny, Color.YELLOW.getRGB());
                    }
                }
            }
        }
        
        // Add a title and legend
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 20));
        g.drawString("Nation Strength Map", 20, 30);
        
        // Draw strength legend
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        g.drawString("Strongest", 20, 60);
        g.setColor(Color.RED);
        g.fillRect(100, 50, 20, 10);
        
        g.setColor(Color.WHITE);
        g.drawString("Weakest", 20, 80);
        g.setColor(Color.BLUE);
        g.fillRect(100, 70, 20, 10);
        
        // Save the image
        File f = new File(curDir + "\\strength_map.png");
        ImageIO.write(image, "png", f);
        System.out.println("Strength map generated: " + f.getAbsolutePath());
    }
    
    public static void createContinentCenters(int numContinents) {
        for (int i = 0; i < numContinents; i++) {
            int x = rand.nextInt(width);
            int y = 0;
            if (Math.random() < 0.5) {
                y = rand.nextInt(height / 4) + height/4;
            }
            else {
                y = rand.nextInt(height / 2) + height/4;
            }

            int continentDirection = rand.nextInt(4);
            for (int j = 0; j < 3; j++) {
                int x2 = x;
                int y2 = y;

                if (continentDirection == 0) {
                    x2 = (x + (50 * (j+1)) + width) % width;
                    y2 = y + rand.nextInt(20) - 10;
                    y2 = Math.max(y2, 0);
                    y2 = Math.min(y2, height - 1);
                    continentCenters.add(new int[]{x2,y2});
                }
                else if (continentDirection == 1) {
                    x2 = (x - (50 * (j+1)) + width) % width;
                    y2 = y + rand.nextInt(20) - 10;
                    y2 = Math.max(y2, 0);
                    y2 = Math.min(y2, height - 1);
                    continentCenters.add(new int[]{x2,y2});
                }

                else if (continentDirection == 2) {
                    x2 = x + rand.nextInt(20) - 10;
                    x2 = (x2 + width) % width;
                    y2 = Math.min((y + (50 * (j+1))), height - 1);
                    continentCenters.add(new int[]{x2,y2});
                }
                else if (continentDirection == 3) {
                    x2 = x + rand.nextInt(20) - 10;
                    x2 = (x2 + width) % width;
                    y2 = Math.max((y - (50 * (j+1))), 0);
                    continentCenters.add(new int[]{x2,y2});
                }
                
                
            }
        }
    }
    /**
     * Helper function to create clouds on the map
     */
    public static void createClouds() {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                Integer[] pos = new Integer[] {x,y};
                double cloudNoise = createClouds(octaves,x,y,persistance,scale);
                //System.out.println(cloudNoise);
                if (cloudNoise > 0.2) {
                    FinalMap[x][y].setCloudAlpha(cloudNoise * 50);
                }
                
            }
        }
    }

    /**
     * Creates the basic height map using simplex noise
     */
    public static void createBasicHeightMap() {
        double seaTiles = 0;
        double landTiles = 0;
        int[] highestPoint = new int[2];
        createContinentCenters(numContinents);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                Integer[] pos = new Integer[]{x,y};
                //double continentality = createContinentality(octaves,x,y,persistance,scale);
                double height = createHeight(octaves,x,y,persistance,scale);
                if (height > maxHeight) {
                    maxHeight = height;

                }
                
                if (height < minHeight) {
                    minHeight = height;
                }
                double distFromEquator = Math.abs(y - width/2);
                double lat = lerp(0,width/2,distFromEquator);
                lat *= 90;
                FinalMap[x][y] = new Tile(pos, height, 0, lat);
            }
        }
        System.out.println(maxHeight);
        PriorityQueue<Tile> heightQueue = new PriorityQueue<>(new Comparator<Tile>() {
            @Override
            public int compare(Tile t1, Tile t2) {
                return Double.compare(t1.getHeight(), t2.getHeight());
            }
        });
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                double height = FinalMap[x][y].getHeight();
                height = lerp(minHeight,maxHeight,height);
                FinalMap[x][y].setHeight(height, 0);
                heightQueue.add(FinalMap[x][y]);
            }
        }

        int i = 0;
        int startingSize = heightQueue.size();
        System.out.println(seaLevel);
        while (i < startingSize * (seaLevel)) {
            heightQueue.poll();
            i++;
        }
        System.out.println(heightQueue.size());
        Tile t = heightQueue.poll();
        seaLevel = t.getHeight();
        maxHeight = 0;
        double avgHeight = 0;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                double height = FinalMap[x][y].getHeight();
                FinalMap[x][y].setHeight(height, seaLevel);
                //System.out.println("Height: " + height + " SeaLevel: " + seaLevel);
                if (height > seaLevel) {
                    landTiles++;
                }
                else {
                    seaTiles++;
                    weatherPatternStartTiles.add(FinalMap[x][y]);
                }

                if (FinalMap[x][y].height > maxHeight) {
                    maxHeight = FinalMap[x][y].height;
                    highestPoint[0] = x;
                    highestPoint[1] = y;
                }
                if (FinalMap[x][y].height < minHeight) {
                    minHeight = FinalMap[x][y].height;
                }

                if (FinalMap[x][y].isOcean == false) {
                    avgHeight += FinalMap[x][y].height;
                    if (checkCoastal(FinalMap[x][y])) {
                        FinalMap[x][y].setCoastal();
                    }
                }
                
            }
        }
        
        avgHeight /= (landTiles);
        percC = seaTiles / (landTiles + seaTiles);
        percL = 1 - percC;
        percC *= 100;
        percL *= 100;
        System.out.println("The world is " + percC + "% ocean and " + percL + "% land");
        System.out.println("The world is " + minHeight + " to " + maxHeight + " units tall");
        System.out.println("The world sea level is " + seaLevel * 8800);
        System.out.println("The highest point is " + highestPoint[0] + " " + highestPoint[1] + " at " + maxHeight * 8800);
        System.out.println("The average land height is " + avgHeight*8800);
    }
    /**
     * Adds the temperature layer to the map using simplex noise
     */
    public static void addTempLayer() {
        double totalTemp = 0;
        double hottestTemp = 0;
        double coldestTemp = 1000;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                Integer[] pos = new Integer[] {x,y};
                double temp = createTemp(octaves,x,y,persistance,scale) * 15;
                //System.out.println(temp);
                //temp*=(10);
                //temp += 32;
                //temp += tempModifier;
                //System.out.println(temp + " temp");
                FinalMap[x][y].setTemp(temp);   
                totalTemp += FinalMap[x][y].getTemp();
                temp = FinalMap[x][y].getTemp();
                if (temp > hottestTemp) {
                    hottestTemp = temp;
                }
                if (temp < coldestTemp) {
                    coldestTemp = temp;
                }
            }
        }
        totalTemp /= (width * height);
        System.out.println("The average temperature is " + totalTemp);
        System.out.println("The hottest temperature is " + hottestTemp);
        System.out.println("The coldest temperature is " + coldestTemp);
        totalTemp = 0;
        int totalTiles = 0;
        for (int y = width/2+(width/4); y > width/2-(width/4); y--) {
            for (int x = 0; x < width; x++) {
                totalTemp += FinalMap[x][y].getTemp();
                totalTiles++;
            }
        }
        totalTiles = 0;
        totalTemp = 0;
        for (int y = width-(width/10); y < width; y++) {
            for (int x = 0; x < width; x++) {
                totalTemp += FinalMap[x][y].getTemp();
                totalTiles++;
            }
        }
        totalTemp /= totalTiles;
        System.out.println("The average temperature in the poles is " + totalTemp);

    }

    public static void addRainfallLayer() {
        PriorityQueue<Tile> rainfallQueue = new PriorityQueue<>(new Comparator<Tile>() {
            public int compare(Tile t1, Tile t2) {
                return Double.compare(t1.getRainfall(),t2.getRainfall());
            }
        });
        for (Tile t : weatherPatternStartTiles) {
            double tileTemp = t.getTemp();
            tileTemp = Math.max(tileTemp, 0);
            tileTemp = Math.min(tileTemp, 26);
            double rainfallStrength = lerp(0,40,tileTemp);
            t.setRainfall(rainfallStrength + 0.1);
            rainfallQueue.add(t);
        }

        long i = 0;
        try {
            buildImage(FinalMap, false, false, false, false, false, true, false);
        } catch (IOException e) {
            e.printStackTrace();
        }
        while (rainfallQueue.size() > 0) {
            i++;
            Tile t = rainfallQueue.poll();
            int x = t.getX();
            int y = t.getY();
            //System.out.println(x + " " + y);
            //System.out.println(rainfallQueue.size());
            
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    double rainfall = t.getRainfall();
                    int nx = (x + dx + width) % width;
                    int ny = (y + dy);
                    if (nx == 0 && ny == 0) {
                        continue;
                    }

                    if (ny < 0 || ny >= height) {
                        continue;
                    }

                    double altitudeGain = Math.max(0,FinalMap[nx][ny].height - t.height);
                    rainfall -= altitudeGain;
                    rainfall -= 0.002;
                    if (FinalMap[nx][ny].isOcean == false) {
                        rainfall -= 0.001;
                    }
                    //System.out.println(rainfall);
                    if (rainfall < 0.01) {
                        rainfall = 0;
                    }

                    //System.out.println(rainfall + " " + nx + " " + ny);
                    if (rainfall > FinalMap[nx][ny].getRainfall() + 0.001) {
                        FinalMap[nx][ny].setRainfall(rainfall);
                        rainfallQueue.add(FinalMap[nx][ny]);
                        //System.out.println(rainfallQueue.size() + " added " + nx + " " + ny);
                    }
                }
            }

            if (i % 10000000 == 0) {
                System.out.println(i);
                try {
                    buildImage(FinalMap, false, false, false, false, false, true, false);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Adds the humidity layer to the map using simplex noise
     */
    public static void addHumidityLayer() {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y< height; y++) {
                double humidity = FinalMap[x][y].getRainfall();
                //System.out.println(humidity);
                FinalMap[x][y].setHumidity(humidity);
            }
        }
    }
    
    /**
     * Linear interpolation
     * @param min - minimum value
     * @param max - maximum value
     * @param val - value to interpolate
     * @return interpolated value
     */
    public static double lerp(double min, double max, double val) {
        double ans = (val - min)/(max-min);
        //System.out.println(ans + " ans");
        return ans;
    }
    /**
     * Creates the height map using simplex noise
     * @param octaves - number of octaves
     * @param x - x coordinate
     * @param y - y coordinate
     * @param persistance - persistance
     * @param scale - scale
     * @return height at the given coordinates
     */

     public static double createContinentality(int octaves, int x, int y, double persistance, double scale) {
        double curAmp = 1;

        //System.out.println(curAmp);
        double frequency = 1;
        double height = 0;
        double distanceToContinentCenter = 1000000;
        for (int i = 0; i < continentCenters.size(); i++) {
            int[] continentCenter = continentCenters.get(i);
            double distanceToContinentCenterCheck = distance(x, continentCenter[0], y, continentCenter[1]);
            if (distanceToContinentCenterCheck < distanceToContinentCenter) {
                distanceToContinentCenter = distanceToContinentCenterCheck;
            }
        }
        distanceToContinentCenter = Math.max(distanceToContinentCenter, 1);
        //System.out.println(distanceToContinentCenter);
        for (int i = 0; i < octaves; i++) {
            double fNX = x*(2*Math.PI)/width; //at width of the world, we want to go a full circle
            double a = Math.sin(fNX) * (width/noiseCircleRadiusModifier);
            double b = Math.cos(fNX) * (width/noiseCircleRadiusModifier);
            double simplexVal = (continentality_noise.eval(a * frequency/scale,b * frequency/scale,y * frequency/scale));
            simplexVal = (simplexVal + 1) * curAmp;
            //System.out.println(simplexVal);
            
            height += simplexVal;
            
            curAmp *= persistance;
            frequency *= lacunarity;
            //System.out.println("frequency is " + frequency);
            //System.out.println(height);
            
        }
        if (distanceToContinentCenter > 1000) {
            distanceToContinentCenter = 1000;
        }

        double continentMultiplier = lerp(1,1000, distanceToContinentCenter);
        if (continentMultiplier < 0.5) {
            continentMultiplier = 0.5;
        }
        height /= continentMultiplier;
        height = Math.pow(height, 3);
        //System.out.println(height);
        return height;
    }     
    public static double createHeight(int octaves, int x, int y, double persistance, double scale) {
        double curAmp = 1;

        //System.out.println(curAmp);
        double frequency = 1;
        double height = 0;
        double distanceToContinentCenter = 1000000;
        for (int i = 0; i < continentCenters.size(); i++) {
            int[] continentCenter = continentCenters.get(i);
            double distanceToContinentCenterCheck = distance(x, continentCenter[0], y, continentCenter[1]);
            if (distanceToContinentCenterCheck < distanceToContinentCenter) {
                distanceToContinentCenter = distanceToContinentCenterCheck;
            }
        }
        distanceToContinentCenter = Math.max(distanceToContinentCenter, 1);
        for (int i = 0; i < octaves; i++) {
            
            double fNX = x*(2*Math.PI)/width; //at width of the world, we want to go a full circle
            double a = Math.sin(fNX) * (width/noiseCircleRadiusModifier);
            double b = Math.cos(fNX) * (width/noiseCircleRadiusModifier);
            double simplexVal = (simplex_noise.eval(a * frequency/scale,b * frequency/scale,y * frequency/scale));
            simplexVal = (simplexVal + 1) * 0.5 * curAmp;
            //System.out.println(simplexVal);
            
            height += simplexVal;
            
            curAmp *= persistance;
            frequency *= lacunarity;
            //System.out.println("frequency is " + frequency);
            //System.out.println(height);
        }
        if (distanceToContinentCenter > 1000) {
            distanceToContinentCenter = 1000;
        }

        double continentMultiplier = lerp(1,1000, distanceToContinentCenter);
        if (continentMultiplier < 0.15) {
            continentMultiplier = 0.15;
        }
        height += 1 - continentMultiplier;
        height = Math.pow(height, 1/(continentMultiplier * 10));
        height = Math.pow(height,35.0);
        return height;
    }
    
    /**
     * Creates the cloud layer using simplex noise
     * @param octaves - number of octaves
     * @param x - x coordinate
     * @param y - y coordinate
     * @param persistance - persistance
     * @param scale - scale
     * @return cloud density at the given coordinates
     */
    public static double createClouds(int octaves, int x, int y, double persistance, double scale) {
        double curAmp = 1;

        //System.out.println(curAmp);
        double frequency = 1;
        double cloudNoise = 0;
        
        for (int i = 0; i < octaves; i++) {
            double fNX = x*(2*Math.PI)/width; //at width of the world, we want to go a full circle
            double a = Math.sin(fNX) * (width/noiseCircleRadiusModifier);
            double b = Math.cos(fNX) * (width/noiseCircleRadiusModifier);
            double simplexVal = (cloud_noise.eval(a * frequency/scale,b * frequency/scale,y * frequency/scale));
            simplexVal = (simplexVal + 1) * curAmp * 0.5;
            //System.out.println(simplexVal);
            
            cloudNoise += simplexVal;
            
            curAmp *= persistance;
            frequency *= lacunarity;
            //System.out.println("frequency is " + frequency);
            //System.out.println(height);
        }
        cloudNoise = Math.pow(cloudNoise, 3) - 0.5;
        return cloudNoise;
    }

    /**
     * Creates the temperature layer using simplex noise
     * @param octaves - number of octaves
     * @param x - x coordinate
     * @param y - y coordinate
     * @param persistance - persistance
     * @param scale - scale
     * @return temperature at the given coordinates
     */
    
    public static double createTemp(int octaves,int x, int y, double persistance, double scale) {
        double curAmp = 1;
        double frequency = 1;
        double temp = 0;
        
        for (int i = 0; i < octaves; i++) {
            double fNX = x*(2*Math.PI)/width; //at width of the world, we want to go a full circle
            double a = Math.sin(fNX) * (width/noiseCircleRadiusModifier);
            double b = Math.cos(fNX) * (width/noiseCircleRadiusModifier);
            double simplexVal = (temp_noise.eval(a * frequency/scale,b * frequency/scale,y * frequency/scale));
            simplexVal = (simplexVal + 1) * curAmp * 0.5;
            //System.out.println(simplexVal);
            
            temp += simplexVal;
            
            curAmp *= persistance;
            frequency *= lacunarity;
            //System.out.println("frequency is " + frequency);
            //System.out.println(height);
        }

        return temp;
    }

    /**
     * Creates the humidity layer using simplex noise   
     * @param octaves - number of octaves
     * @param x - x coordinate
     * @param y - y coordinate
     * @param persistance - persistance
     * @param scale - scale
     * @return humidity at the given coordinates
     */
    
    public static double createHumidity(int octaves,int x, int y, double persistance, double scale) {
        double curAmp = 1;
        double frequency = 1;
        double temp = 0;
        
        for (int i = 0; i < octaves; i++) {
            double fNX = x*(2*Math.PI)/width; //at width of the world, we want to go a full circle
            double a = Math.sin(fNX) * (width/noiseCircleRadiusModifier);
            double b = Math.cos(fNX) * (width/noiseCircleRadiusModifier);
            double simplexVal = (humidity_noise.eval(a * frequency/scale,b * frequency/scale,y * frequency/scale));
            simplexVal = (simplexVal) * curAmp;
            //System.out.println(simplexVal);
            
            temp += simplexVal;
            
            curAmp *= persistance;
            frequency *= lacunarity;
            //System.out.println("frequency is " + frequency);
            //System.out.println(height);
        }

        return temp;
    }

    /**
     * Builds the image of the map  
     * @param tiles - tiles of the map
     * @param heightMap - whether to draw the height map
     * @param TempMap - whether to draw the temperature map
     * @param HumidityMap - whether to draw the humidity map
     * @param drawNations - whether to draw the nations
     * @param topographicMap - whether to draw the topographic map
     * @param rainfallMap - whether to draw the rainfall map
     * @param voronoiMap - whether to draw the Voronoi diagram
     * @throws IOException - if the image cannot be written
     */
    
    public static void buildImage(Tile[][] tiles, boolean heightMap, boolean TempMap, boolean HumidityMap, 
                                boolean drawNations, boolean topographicMap, boolean rainfallMap, 
                                boolean voronoiMap) throws IOException {
        BufferedImage image = null;
        File f = null;
        Graphics2D g;
        System.out.println("Iteration: " + iteration + " " + curDir);
        System.out.println("Height map: " + heightMap);
        System.out.println("Temp map: " + TempMap);
        System.out.println("Humidity map: " + HumidityMap);
        System.out.println("Topographic map: " + topographicMap);   
        System.out.println("Rainfall map: " + rainfallMap);
        System.out.println("Voronoi map: " + voronoiMap);
        image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        
        g = image.createGraphics();
        
        
        System.out.println("Drawing nations: " + drawNations);
        try {
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    Tile pix = FinalMap[x][y];
                    if (FinalMap[x][y] != null) {
                        Color c = new Color(0,0,0);
                        if (heightMap) {
                            pix.setRGBHeightMap(minHeight, maxHeight);
                        }

                        else if (topographicMap) {
                            pix.setRGBTerrainMode();
                            c = new Color(pix.R, pix.G, pix.B);
                            image.setRGB(x, y, c.getRGB());
                            continue;
                        }
                        else if (TempMap) {
                            pix.setRGBTempMode();
                            c = new Color(pix.R, pix.G, pix.B);
                            image.setRGB(x, y, c.getRGB());
                            continue;
                        }
                        else if (HumidityMap) {
                            pix.setRGBHumidityMode();
                            c = new Color(pix.R, pix.G, pix.B);
                            image.setRGB(x, y, c.getRGB());
                            continue;
                        }
                        else if (rainfallMap) {
                            pix.setRGBRainfallMode();
                        }
                        else if (voronoiMap && pix.getVoronoiNode() != -1) {
                            // Use the color from the Voronoi node
                            Color nodeColor = voronoiGenerator.getNodeColor(pix.getVoronoiNode());
                            if (nodeColor != null) {
                                // For ocean tiles, make the color more transparent/darker
                                /*if (pix.isOcean()) {
                                    int rVal = Math.max(0, nodeColor.getRed() - 100);
                                    int gVal = Math.max(0, nodeColor.getGreen() - 100);
                                    int bVal = Math.max(0, nodeColor.getBlue() - 100);
                                    c = new Color(rVal, gVal, bVal);
                                } else {
                                    c = nodeColor;
                                }*/
                                c = nodeColor;
                                image.setRGB(x, y, c.getRGB());
                                if (pix.isContinentBorder()) {
                                    //c = new Color(255,255,255);
                                    //image.setRGB(x, y, c.getRGB());
                                    //continue;
                                }
                                continue;
                            }


                        }

                        else {
                            pix.setRGBSubTerrainMode();
                        }
                        c = new Color(pix.R, pix.G, pix.B);
                        if (drawNations) {
                            //System.out.println("Setting color to " + pix.getNation().getColor().toString() + " at " + x + " " + y);
                            if (pix.getNation() != null && pix.isRiver() == false) {
                                //System.out.println("Setting color to " + pix.getNation().getColor().toString() + " at " + x + " " + y);
                                c = pix.getNation().getColor();
                                //System.out.println("Setting color to " + c.toString() + " at " + x + " " + y);
                            }

                            else {
                                c = new Color(pix.R, pix.G, pix.B);
                            }
                        }

                        else {
                            c = new Color(pix.R, pix.G, pix.B);
                        }
                        image.setRGB(x, y, c.getRGB());

                    }
                    
                    else {
                        image.setRGB(x, y, new Color(255,255,255).getRGB());
                    }
                }
            }
            if (drawNations) {
                for (City city : cities) {
                    int radius = 5; // Check within a 10-tile radius
                    for (int dx = -radius; dx <= radius; dx++) {
                        for (int dy = -radius; dy <= radius; dy++) {
                            int nx = (city.getX() + dx + width) % width;
                            int ny = city.getY() + dy;
                            if (ny >= 0 && ny < height) {
                                image.setRGB(nx, ny, new Color(255,0,0).getRGB());
                            }
                        }
                    }
                }
            }
            if (heightMap) {
                for (int i = 0; i < continentCenters.size(); i++) {
                    int[] continentCenter = continentCenters.get(i);
                    g.setColor(new Color(255,0,0));
                    g.drawRect(continentCenter[0] - 10, continentCenter[1] - 10, 20, 20);
                }
            }
            
            if (voronoiMap && voronoiGenerator != null) {
                // Draw node centers
                for (VoronoiGenerator.VoronoiNode node : voronoiGenerator.getNodes()) {
                    g.setColor(Color.WHITE);
                    g.fillOval(node.x - 3, node.y - 3, 6, 6);
                    g.setColor(Color.BLACK);
                    g.drawOval(node.x - 3, node.y - 3, 6, 6);
                    
                    // Draw node IDs
                    g.setColor(Color.WHITE);
                    g.setFont(new Font("Arial", Font.BOLD, 10));
                    g.drawString(String.valueOf(node.id), node.x + 5, node.y + 5);
                }
            }
            
              f = new File(curDir + "\\" + iteration + ".png");  //output file path
              if (!f.exists()) {
                f.createNewFile();
                System.out.println("File created.");
              }
              
              ImageIO.write(image, "png", f);
              System.out.println("Writing complete.");
            }catch(IOException e){
              System.out.println("Error: "+e);
            }
        
        iteration++;
    }

    /**
     * Calculates the distance between two points   
     * @param x1 - x coordinate of the first point
     * @param x2 - x coordinate of the second point
     * @param y1 - y coordinate of the first point
     * @param y2 - y coordinate of the second point
     * @return distance between the two points
     */

    static double distance(int x1, int x2, int y1, int y2) {
		double dAbs, dRight, dLeft;
	    dAbs = Math.sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2)); // Euclidian
        dRight = Math.sqrt((x1 - x2 + width) * (x1 - x2 + width) + (y1 - y2) * (y1 - y2)); 
        dLeft = Math.sqrt((x1 - x2 - width) * (x1 - x2 - width) + (y1 - y2) * (y1 - y2));
        return Math.min(dAbs, Math.min(dRight, dLeft));
	}

    public static boolean checkCoastal(Tile t) {
        int[] dxAr = {-1, 0, 1};
        int[] dyAr = {-1, 0, 1}; 
        for (int dx : dxAr) {
            for (int dy : dyAr) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                int nx = (t.getX() + dx + width) % width;
                int ny = t.getY() + dy;
                if (ny < 0 || ny >= height) {
                    continue;
                }
                if (FinalMap[nx][ny].height <= seaLevel) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Generates a Voronoi diagram on the world map
     * 
     * @param numNodes Number of nodes to generate
     * @param landNodesOnly If true, only place nodes on land tiles
     * @param minDistance Minimum distance between nodes
     * @param addNoise Whether to add noise to the Voronoi borders
     * @param noiseFactor Amount of noise to apply (0-1) if addNoise is true
     */
    public static void generateVoronoiDiagram(int numNodes, boolean landNodesOnly, double minDistance, boolean addNoise, double noiseFactor) {
        System.out.println("Generating Voronoi diagram with " + numNodes + " nodes...");
        
        if (voronoiGenerator == null) {
            voronoiGenerator = new VoronoiGenerator(FinalMap, width, height, rand.nextLong());
        }
        
        // Generate the Voronoi diagram
        voronoiGenerator.generateVoronoi(numNodes, landNodesOnly, minDistance);
        
        // Optionally add noise to the borders
        if (addNoise) {
            voronoiGenerator.addNoiseToVoronoi(noiseFactor, scale, octaves);
        }
        
        System.out.println("Voronoi diagram generation complete");
    }

    /**
     * Creates a special weighted Voronoi diagram where nodes can have different influence levels
     * This can be used for creating climate zones, resource distributions, or cultural regions
     * 
     * @param numNodes Number of nodes to generate
     * @param landNodesOnly If true, only place nodes on land tiles
     * @param weightedNodes If true, nodes will have different weights/influence
     * @param blendFactor How much to blend the Voronoi regions (0-1)
     */
    public static void createWeightedVoronoiMap(int numNodes, boolean landNodesOnly, boolean weightedNodes, double blendFactor) {
        System.out.println("Generating weighted Voronoi map...");
        
        if (voronoiGenerator == null) {
            voronoiGenerator = new VoronoiGenerator(FinalMap, width, height, rand.nextLong());
        }
        
        // Generate basic Voronoi diagram
        voronoiGenerator.generateVoronoi(numNodes, landNodesOnly, 0);
        
        // Apply weights to nodes if requested
        if (weightedNodes) {
            // Create a map to store weights for each node
            double[] nodeWeights = new double[numNodes];
            
            // Assign random weights to each node (1.0 to 3.0)
            for (int i = 0; i < numNodes; i++) {
                nodeWeights[i] = 1.0 + rand.nextDouble() * 2.0;
            }
            
            // Apply weights to distances - this will change region boundaries
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    int closestNode = -1;
                    double minWeightedDistance = Double.MAX_VALUE;
                    
                    // For each node, calculate weighted distance
                    for (VoronoiGenerator.VoronoiNode node : voronoiGenerator.getNodes()) {
                        double distance = distance(x, node.x, y, node.y);
                        double weightedDistance = distance / nodeWeights[node.id];
                        
                        if (weightedDistance < minWeightedDistance) {
                            minWeightedDistance = weightedDistance;
                            closestNode = node.id;
                        }
                    }
                    
                    FinalMap[x][y].setVoronoiNode(closestNode);
                    FinalMap[x][y].setVoronoiDistance(minWeightedDistance);
                }
            }
        }
        
        // Blend region boundaries if requested
        if (blendFactor > 0) {
            blendVoronoiRegions(blendFactor);
        }
        
        System.out.println("Weighted Voronoi map generation complete");
    }

    /**
     * Blends the borders between Voronoi regions to create smoother transitions
     * 
     * @param blendFactor How strong the blending effect should be (0-1)
     */
    private static void blendVoronoiRegions(double blendFactor) {
        // Make a copy of the current region assignments
        int[][] originalRegions = new int[width][height];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                originalRegions[x][y] = FinalMap[x][y].getVoronoiNode();
            }
        }
        
        // Apply blending by looking at neighbor tiles
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                // Only blend tiles near borders
                boolean isNearBorder = false;
                int currentRegion = originalRegions[x][y];
                
                // Check if this tile is near a border by looking at neighbors
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        if (dx == 0 && dy == 0) continue;
                        
                        int nx = (x + dx + width) % width;
                        int ny = y + dy;
                        
                        if (ny >= 0 && ny < height && originalRegions[nx][ny] != currentRegion) {
                            isNearBorder = true;
                            break;
                        }
                    }
                    if (isNearBorder) break;
                }
                
                // If near a border, apply blending
                if (isNearBorder && rand.nextDouble() < blendFactor) {
                    // Count occurrences of different regions in neighborhood
                    int[] regionCounts = new int[voronoiGenerator.getNodes().size()];
                    
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = -1; dy <= 1; dy++) {
                            int nx = (x + dx + width) % width;
                            int ny = y + dy;
                            
                            if (ny >= 0 && ny < height) {
                                int neighborRegion = originalRegions[nx][ny];
                                if (neighborRegion >= 0 && neighborRegion < regionCounts.length) {
                                    regionCounts[neighborRegion]++;
                                }
                            }
                        }
                    }
                    
                    // Find the most common region in the neighborhood
                    int maxCount = 0;
                    int dominantRegion = currentRegion;
                    
                    for (int i = 0; i < regionCounts.length; i++) {
                        if (regionCounts[i] > maxCount) {
                            maxCount = regionCounts[i];
                            dominantRegion = i;
                        }
                    }
                    
                    // Set this tile to the dominant region in the neighborhood
                    FinalMap[x][y].setVoronoiNode(dominantRegion);
                }
            }
        }
    }
}