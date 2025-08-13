import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
public class Nation {
    private Color color;
    private List<City> cities;
    PriorityQueue expansionQueue;
    private double expansionRadius;
    boolean[][] visitedMap;
    private double strength;
    public Nation(Color color) {
        this.color = color;
        this.cities = new ArrayList<>();
        this.visitedMap = new boolean[WorldGen.width][WorldGen.height];
        this.strength = 0;
    }

    public Color getColor() {
        return color;
    }

    public List<City> getCities() {
        return cities;
    }

    public void addCity(City city) {
        cities.add(city);
    }

    public void setExpansionQueue(PriorityQueue expansionQueue) {
        this.expansionQueue = expansionQueue;
    }

    public PriorityQueue getExpansionQueue() {
        return expansionQueue;
    }

    public void addToExpansionQueue(int[] position) {
        expansionQueue.add(position);
    }

    public void setExpansionRadius(double expansionRadius) {
        this.expansionRadius = expansionRadius;
    }

    public double getExpansionRadius() {
        return expansionRadius;
    }

    public boolean[][] getVisitedMap() {
        return visitedMap;
    }

    public void setVisitedMap(boolean[][] visitedMap) {
        this.visitedMap = visitedMap;
    }

    public void setVisited(int x, int y, boolean visited) {
        visitedMap[x][y] = visited;
    }

    public boolean isVisited(int x, int y) {
        return visitedMap[x][y];
    }
    
    /**
     * Calculate nation strength based on territory size and habitability
     * @param worldMap The world map containing all tiles
     */
    public void calculateStrength(Tile[][] worldMap) {
        double totalStrength = 0;
        int tileCount = 0;
        
        for (int x = 0; x < WorldGen.width; x++) {
            for (int y = 0; y < WorldGen.height; y++) {
                if (worldMap[x][y].getNation() == this) {
                    tileCount++;
                    // Base value for each tile
                    double tileValue = 1.0;
                    
                    // Adjust value based on terrain type
                    switch (worldMap[x][y].subTerrain) {
                        case Plains:
                            tileValue *= 1.5; // Plains are great for agriculture
                            break;
                        case Forest:
                            tileValue *= 1.3; // Forests provide resources
                            break;
                        case Tropical:
                            tileValue *= 1.2; // Tropical regions are productive
                            break;
                        case Desert:
                            tileValue *= 0.6; // Deserts are harsh
                            break;
                        case Arctic:
                        case IceSheet:
                            tileValue *= 0.3; // Frozen regions are hard to develop
                            break;
                        case Tundra:
                            tileValue *= 0.7; // Tundra is difficult but usable
                            break;
                        case RainForest:
                            tileValue *= 1.1; // Rainforests have resources but are hard to develop
                            break;
                        case Savanna:
                            tileValue *= 1.2; // Savannas are decent
                            break;
                        case Shrubland:
                            tileValue *= 0.9; // Shrublands are somewhat useful
                            break;
                        case Boreal:
                        case Taiga:
                            tileValue *= 0.8; // Cold forests
                            break;
                    }
                    
                    // Penalize mountains
                    if (worldMap[x][y].terrain == terrainType.Mountian) {
                        tileValue *= 0.6;
                    }
                    
                    // Bonus for rivers (trade, agriculture)
                    if (worldMap[x][y].isRiver()) {
                        tileValue *= 1.5;
                    }
                    
                    // Bonus for having city
                    boolean hasCity = false;
                    for (City city : cities) {
                        if (city.getX() == x && city.getY() == y) {
                            hasCity = true;
                            break;
                        }
                    }
                    if (hasCity) {
                        tileValue *= 2.0;
                    }
                    
                    totalStrength += tileValue;
                }
            }
        }
        
        // Size factor - larger nations are stronger, but with diminishing returns
        double sizeFactor = Math.sqrt(tileCount) / 3.0;
        
        // Final strength calculation
        this.strength = totalStrength * sizeFactor;
    }
    
    /**
     * Get the calculated strength of the nation
     * @return Nation's strength value
     */
    public double getStrength() {
        return strength;
    }
}