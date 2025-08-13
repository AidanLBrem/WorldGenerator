import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Queue;
import java.util.LinkedList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.PriorityQueue;
import java.util.Comparator;
import java.util.Map;
/**
 * Generates Voronoi diagrams on the world map
 * A Voronoi diagram divides the map into regions based on proximity to seed points
 */
public class VoronoiGenerator {
    private int width;
    private int height;
    private Tile[][] worldMap;
    private List<VoronoiNode> nodes;
    private Random random;
    private OpenSimplexNoise noiseFunction;
    static double noiseCircleRadiusModifier = 6;
    static double lacunarity = 2.5;
    static double persistance = 0.5;
    /**
     * Represents a node (seed point) in the Voronoi diagram
     */
    public static class VoronoiNode {
        int id;
        int x;
        int y;
        Color color;
        boolean isLand;
        HashMap<Integer, PriorityQueue<int[]>> borderTiles;

        public VoronoiNode(int id, int x, int y, Color color, boolean isLand) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.color = color;
            this.isLand = isLand;
            this.borderTiles = new HashMap<Integer, PriorityQueue<int[]>>();
        }
    }
    
    /**
     * Constructor for VoronoiGenerator
     * 
     * @param worldMap The 2D array of tiles representing the world
     * @param width Width of the world map
     * @param height Height of the world map
     */
    public VoronoiGenerator(Tile[][] worldMap, int width, int height, long seed ) {
        this.worldMap = worldMap;
        this.width = width;
        this.height = height;
        this.nodes = new ArrayList<>();
        this.random = new Random();
        this.noiseFunction = new OpenSimplexNoise(seed);
    }
    
    /**
     * Generates Voronoi diagram with specified number of random nodes
     * 
     * @param numNodes Number of Voronoi nodes to generate
     * @param landNodesOnly If true, only place nodes on land tiles
     * @param minDistance Minimum distance between nodes (0 for no minimum)
     */
    public void generateVoronoi(int numNodes, boolean landNodesOnly, double minDistance) {
        // Clear any existing nodes
        nodes.clear();
        
        // Reset all tiles' Voronoi properties
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                worldMap[x][y].setVoronoiNode(-1);
                worldMap[x][y].setVoronoiDistance(Double.MAX_VALUE);
            }
        }
        
        // Generate new nodes with random positions
        generateNodes(numNodes, landNodesOnly, minDistance);
        
        // Assign each tile to its closest node
        assignTilesToNodes();
        getBorderTiles();
    }
    
    /**
     * Generate random nodes for the Voronoi diagram
     * 
     * @param numNodes Number of nodes to generate
     * @param landNodesOnly If true, only place nodes on land tiles
     * @param minDistance Minimum distance between nodes
     */
    private void generateNodes(int numNodes, boolean landNodesOnly, double minDistance) {
        int attemptsPerNode = 100; // Max attempts to place a node
        
        for (int id = 0; id < numNodes; id++) {
            boolean placed = false;
            int attempts = 0;
            
            while (!placed && attempts < attemptsPerNode) {
                int x = random.nextInt(width);
                int y = random.nextInt(height);
                
                // Check if the position is valid
                boolean validPosition = true;
                
                // Check if node should be on land and if this position is land
                if (landNodesOnly && worldMap[x][y].isOcean()) {
                    validPosition = false;
                }
                
                // Check minimum distance from other nodes
                if (validPosition && minDistance > 0) {
                    for (VoronoiNode node : nodes) {
                        double dist = calculateDistance(x, node.x, y, node.y);
                        if (dist < minDistance) {
                            validPosition = false;
                            break;
                        }
                    }
                }
                
                if (validPosition) {
                    // Generate a random color for this node's region
                    Color color = new Color(
                        random.nextInt(256),
                        random.nextInt(256),
                        random.nextInt(256)
                    );
                    
                    boolean isLand = !worldMap[x][y].isOcean();
                    nodes.add(new VoronoiNode(id, x, y, color, isLand));
                    placed = true;
                }
                
                attempts++;
            }
            
            if (!placed) {
                System.out.println("Warning: Could not place node " + id + " after " + attemptsPerNode + " attempts");
            }
        }
        
        System.out.println("Generated " + nodes.size() + " Voronoi nodes");
    }
    
    /**
     * Assign each tile in the world map to its closest Voronoi node
     */
    private void assignTilesToNodes() {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                double minDist = Double.MAX_VALUE;
                int closestNode = -1;
                
                for (VoronoiNode node : nodes) {
                    double dist = calculateDistance(x, node.x, y, node.y);
                    
                    if (dist < minDist) {
                        minDist = dist;
                        closestNode = node.id;
                    }
                }
                
                worldMap[x][y].setVoronoiNode(closestNode);
                worldMap[x][y].setVoronoiDistance(minDist);
            }
        }
    }
    
    /**
     * Calculate the distance between two points, accounting for world wrap
     * 
     * @param x1 X-coordinate of first point
     * @param x2 X-coordinate of second point
     * @param y1 Y-coordinate of first point
     * @param y2 Y-coordinate of second point
     * @return The shortest distance between the points
     */
    private double calculateDistance(int x1, int x2, int y1, int y2) {
        double dAbs, dRight, dLeft;
        
        // Direct distance
        dAbs = Math.sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2));
        
        // Distance if wrapping around the right edge
        dRight = Math.sqrt((x1 - x2 + width) * (x1 - x2 + width) + (y1 - y2) * (y1 - y2));
        
        // Distance if wrapping around the left edge
        dLeft = Math.sqrt((x1 - x2 - width) * (x1 - x2 - width) + (y1 - y2) * (y1 - y2));
        
        // Return the shortest of the three distances
        return Math.min(dAbs, Math.min(dRight, dLeft));
    }
    
    /**
     * Get all the Voronoi nodes
     * 
     * @return List of Voronoi nodes
     */
    public List<VoronoiNode> getNodes() {
        return nodes;
    }
    
    /**
     * Get a specific Voronoi node by ID
     * 
     * @param id The ID of the node to get
     * @return The Voronoi node with the given ID, or null if not found
     */
    public VoronoiNode getNode(int id) {
        for (VoronoiNode node : nodes) {
            if (node.id == id) {
                return node;
            }
        }
        return null;
    }
    
    /**
     * Get the color of a specific Voronoi node
     * 
     * @param id The ID of the node to get the color for
     * @return The color of the node, or null if the node doesn't exist
     */
    public Color getNodeColor(int id) {
        VoronoiNode node = getNode(id);
        return node != null ? node.color : null;
    }

    public void getBorderTiles() {
        for (VoronoiNode node : nodes) {
            node.borderTiles.clear();
        }
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                //if (!worldMap[x][y].isContinentBorder()) {
                    int currentNode = worldMap[x][y].getVoronoiNode();
                    boolean isBorder = false;
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = -1; dy <= 1; dy++) {
                            if (dx == 0 && dy == 0) continue;

                            int nx = (x + dx + width) % width;  
                            int ny = y + dy;

                            if (ny >= 0 && ny < height) {
                                if (worldMap[nx][ny].getVoronoiNode() != currentNode) {
                                    //System.out.println(currentNode + " " + worldMap[nx][ny].getVoronoiNode());
                                    worldMap[x][y].setContinentBorder(true);
                                    isBorder = true;
                                    //System.out.println("Border tile found at " + x + "," + y);
                                    if (nodes.get(currentNode).borderTiles.containsKey(worldMap[nx][ny].getVoronoiNode())) {
                                        //System.out.println("Adding tile to existing border tiles");
                                        nodes.get(currentNode).borderTiles.get(worldMap[nx][ny].getVoronoiNode()).add(new int[] {nx, ny});
                                    }
                                    else {
                                        //System.out.println("Adding tile to new border tiles" + worldMap[nx][ny].getVoronoiNode());
                                        PriorityQueue<int[]> edgePriorityQueue = new PriorityQueue<int[]>(new Comparator<int[]>() {
                                            public int compare(int[] a, int[] b) {
                                                return Integer.compare(a[0], b[0]);
                                            }
                                        });
                                        nodes.get(currentNode).borderTiles.put(worldMap[nx][ny].getVoronoiNode(), edgePriorityQueue);
                                        nodes.get(currentNode).borderTiles.get(worldMap[nx][ny].getVoronoiNode()).add(new int[] {nx, ny});
                                    }
                                }
                            }
                        }
                    }

                    if (!isBorder) {
                        worldMap[x][y].setContinentBorder(false);
                    }
                }
           // }
        }

        for (VoronoiNode node : nodes) {
            System.out.println("node " + node.id);
            
            for (PriorityQueue<int[]> edgePriorityQueue : node.borderTiles.values()) {
                PriorityQueue<int[]> contingiousLineSection = new PriorityQueue<int[]>(new Comparator<int[]>() {
                    public int compare(int[] a, int[] b) {
                        return Integer.compare(a[0], b[0]);
                    }
                });
                int key = -1;
                int lastX = -1;
                int lastY = -1;
                while (!edgePriorityQueue.isEmpty()) {
                    int[] tile = edgePriorityQueue.peek();
                    if (lastX == -1) {
                        lastX = tile[0];
                        lastY = tile[1];
                        contingiousLineSection.add(tile);
                        edgePriorityQueue.poll();
                        key = worldMap[tile[0]][tile[1]].getVoronoiNode();
                        System.out.println("key is " + key);
                        continue;
                    }
                    if (tile[0] - lastX > 10) { //non contiguous line section - it means the line wrapped around the world
                        System.out.println(tile[0] + " " + lastX);
                        while (!edgePriorityQueue.isEmpty()) {
                            contingiousLineSection.add(new int[] {tile[0]-width, tile[1]});
                            tile = edgePriorityQueue.poll();
                        }
                    }

                    contingiousLineSection.add(tile); //no issues, keep adding tiles to the contingious line section
                    edgePriorityQueue.poll();
                }

                node.borderTiles.replace(key, contingiousLineSection);
            }
            
        }
    }
    
    /**
     * Create a modified Voronoi diagram with noise on the borders
     * 
     * @param noiseFactor Amount of noise to apply (0-1)
     */
    public void addNoiseToVoronoi(double noiseFactor, double noiseScale, int noiseLayers) {
        for (int i = 0; i < 1; i++) {
            applyLayeredNoise(noiseFactor, noiseScale, noiseLayers);
            getBorderTiles();
        }
        /*for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                // Only affect tiles near borders
                if (worldMap[x][y].getVoronoiDistance() > 5) {
                    continue;
                }

                // Check neighbors for different regions
                boolean nearBorder = false;
                int currentNode = worldMap[x][y].getVoronoiNode();

                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        if (dx == 0 && dy == 0) continue;

                        int nx = (x + dx + width) % width;
                        int ny = y + dy;

                        if (ny >= 0 && ny < height) {
                            if (worldMap[nx][ny].getVoronoiNode() != currentNode) {
                                nearBorder = true;
                                break;
                            }
                        }
                    }
                    if (nearBorder) break;
                }

                // Apply noise to borders
                if (nearBorder && random.nextDouble() < noiseFactor) {
                    // Find a neighboring region to switch to
                    ArrayList<Integer> neighborNodes = new ArrayList<>();

                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = -1; dy <= 1; dy++) {
                            if (dx == 0 && dy == 0) continue;

                            int nx = (x + dx + width) % width;
                            int ny = y + dy;

                            if (ny >= 0 && ny < height) {
                                int neighborNode = worldMap[nx][ny].getVoronoiNode();
                                if (neighborNode != currentNode) {
                                    neighborNodes.add(neighborNode);
                                }
                            }
                        }
                    }

                    if (!neighborNodes.isEmpty()) {
                        int newNode = neighborNodes.get(random.nextInt(neighborNodes.size()));
                        worldMap[x][y].setVoronoiNode(newNode);
                    }
                }
            }
        }*/
    }

    /**
     * Apply layered noise to the Voronoi map
     *
     * @param noiseFactor Amount of noise to apply (0-1)
     * @param noiseScale Scale of the noise
     * @param noiseLayers Number of layers of noise
     */
    public void applyLayeredNoise(double noiseFactor, double noiseScale, int noiseLayers) {
        Set<String> completedEdges = new HashSet<>();
        for (VoronoiNode node : nodes) {
            int nodeID = node.id;
            for (PriorityQueue<int[]> borderTiles : node.borderTiles.values()) {
                int peekX = borderTiles.peek()[0];
                String edgeString = nodeID + "," + worldMap[(peekX + width) % width][borderTiles.peek()[1]].getVoronoiNode();
                if (completedEdges.contains(edgeString)) {
                    continue;
                }
                completedEdges.add(edgeString);
                int x1 = borderTiles.peek()[0];

                int y1 = borderTiles.peek()[1];
                int[] lastTile = (int[])borderTiles.toArray()[borderTiles.size() - 1];
                int x2 = lastTile[0];
                int y2 = lastTile[1];
                System.out.println("edge " + edgeString + " is being painted");
                System.out.println((x1 + width) % width + " " + y1 + " " + (x2 + width) % width + " " + y2);
                int[] edgeVector = new int[] {x2-x1, y2-y1};
                int edgeLength = (int) Math.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1));
                System.out.println("edge length is " + edgeLength);
                System.out.println("edge vector is " + edgeVector[0] + " " + edgeVector[1]);
                double[] normalizedVector = new double[] {(double)edgeVector[0]/edgeLength, (double)edgeVector[1]/edgeLength};
                double[] normalVector = new double[] {-normalizedVector[1], normalizedVector[0]};
                System.out.println(normalVector[0] + " " + normalVector[1]);
                for (int i = 1000; i >= 1; i--) {
                    int[] pointOnLine = new int[] {x1 + (edgeVector[0] / i), y1 + (edgeVector[1] / i)};
                    if (pointOnLine[0] < 0) {
                        pointOnLine[0] = pointOnLine[0] + width;
                    }

                    if (pointOnLine[0] >= width) {
                        pointOnLine[0] = pointOnLine[0] % width;
                    }
                    double frequency = 1;
                    double walkValue = 0;
                    double greatestNoiseValue = 0;
                    double lowestNoiseValue = 0;
                    double curAmp = 1;
                    for (int j = 0; j < noiseLayers; j++) {
            
                        double fNX = pointOnLine[0]*(2*Math.PI)/width; //at width of the world, we want to go a full circle
                        double a = Math.sin(fNX) * (width/noiseCircleRadiusModifier);
                        double b = Math.cos(fNX) * (width/noiseCircleRadiusModifier);
                        double simplexVal = noiseFunction.eval(a * frequency/noiseScale,b * frequency/noiseScale);
                        simplexVal = (simplexVal + 1) * 0.5 * curAmp;
                        greatestNoiseValue += (1 + 1) * 0.5 * curAmp;
                        lowestNoiseValue += (-1 + 1) * 0.5 * curAmp;
                        //System.out.println(simplexVal);
                        
                        walkValue += simplexVal;
                        
                        curAmp *= persistance;
                        frequency *= lacunarity;
                        //System.out.println("frequency is " + frequency);
                        //System.out.println(height);
                    }

                    walkValue = (walkValue - lowestNoiseValue) / (greatestNoiseValue - lowestNoiseValue);
                    walkValue *= 5;
                    //System.out.println(walkValue);
                    //System.out.println(pointOnLine[0] + " " + pointOnLine[1]);
                    for (int j = 1; j < walkValue; j++) {
                        int walkX =  (int) pointOnLine[0] + (int) (normalVector[0] * j);
                        int walkY =  (int) pointOnLine[1] + (int) (normalVector[1] * j);
                        int tilePosX = (walkX + width) % width;
                        int tilePosY = (walkY);
                        tilePosY = Math.max(0, Math.min(tilePosY, height - 1));
                        Tile t = worldMap[tilePosX][tilePosY];
                        //t.setVoronoiNode(nodeID);
                        //System.out.println(tilePosX + " " + tilePosY + " painted");
                    }
                }
            }
        }
    }
    
    /**
     * Save the current Voronoi pattern to a file
     * 
     * @param filename The name of the file to save to
     * @return true if successful, false otherwise
     */
    public boolean saveVoronoiPattern(String filename) {
        try {
            // Create a file to save the Voronoi pattern
            java.io.File file = new java.io.File(filename);
            java.io.PrintWriter writer = new java.io.PrintWriter(file);
            
            // Write the number of nodes
            writer.println(nodes.size());
            
            // Write each node's data
            for (VoronoiNode node : nodes) {
                writer.println(node.id + "," + node.x + "," + node.y + "," + 
                              node.color.getRed() + "," + node.color.getGreen() + "," + 
                              node.color.getBlue() + "," + (node.isLand ? "1" : "0"));
            }
            
            writer.close();
            System.out.println("Voronoi pattern saved to " + filename);
            return true;
        } catch (Exception e) {
            System.out.println("Error saving Voronoi pattern: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Load a Voronoi pattern from a file
     * 
     * @param filename The name of the file to load from
     * @return true if successful, false otherwise
     */
    public boolean loadVoronoiPattern(String filename) {
        try {
            // Open the file to read
            java.io.File file = new java.io.File(filename);
            java.util.Scanner scanner = new java.util.Scanner(file);
            
            // Clear existing nodes
            nodes.clear();
            
            // Read the number of nodes
            int numNodes = Integer.parseInt(scanner.nextLine());
            
            // Read each node's data
            for (int i = 0; i < numNodes; i++) {
                String[] parts = scanner.nextLine().split(",");
                int id = Integer.parseInt(parts[0]);
                int x = Integer.parseInt(parts[1]);
                int y = Integer.parseInt(parts[2]);
                int r = Integer.parseInt(parts[3]);
                int g = Integer.parseInt(parts[4]);
                int b = Integer.parseInt(parts[5]);
                boolean isLand = parts[6].equals("1");
                
                Color color = new Color(r, g, b);
                nodes.add(new VoronoiNode(id, x, y, color, isLand));
            }
            
            scanner.close();
            
            // Reset all tiles' Voronoi properties
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    worldMap[x][y].setVoronoiNode(-1);
                    worldMap[x][y].setVoronoiDistance(Double.MAX_VALUE);
                }
            }
            
            // Assign tiles to nodes
            assignTilesToNodes();
            
            System.out.println("Voronoi pattern loaded from " + filename);
            return true;
        } catch (Exception e) {
            System.out.println("Error loading Voronoi pattern: " + e.getMessage());
            return false;
        }
    }
} 