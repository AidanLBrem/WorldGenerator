import java.io.IOException;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
//Tile function
//V.005

//V.001: Created
//V.002: Added secondary types
//V.003: Added rivers
//V.004: Added WIP rainfall simulation
//V.005: Assigned each tile a continent
enum terrainType {
	Ocean,
	Beach,
	Plains,
	Highlands,
	Mountian
}

enum subTerrainType {
	RainForest,
	Tropical,
	Forest,
	Savanna,
	Desert,
	Boreal,
	Tundra,
	Arctic,
	IceSheet,
	Plains,
	Shrubland,
	Taiga,
	Ocean
}
public class Tile {
	int R;
	int G;
	int B;
	double height;
	Integer[] whereAreWe;
	terrainType terrain;
	double temp;
	double lat = 0;
	boolean isOcean = false;
	subTerrainType subTerrain;
	double seaLevel = 0;
	double rainfall = 0;
	double humidity = 0;
	boolean riverBuff = false;
	boolean isRiver = false;
	boolean isCoastal = false;
	boolean isContinentBorder = false;
	Nation nation;
	
	// Voronoi diagram properties
	int voronoiNode = -1;      // ID of the Voronoi node this tile belongs to
	double voronoiDistance = Double.MAX_VALUE;  // Distance to the nearest Voronoi node
	
	public Tile(Integer[] pos, double height, double seaLevel, double lat) {
		whereAreWe = pos;
		setHeight(height, seaLevel);
		this.lat = lat;
		this.seaLevel = seaLevel;
		if (height <= seaLevel) {
			this.isOcean = true;
		}
	}
	
	// Getters and setters for Voronoi properties
	public int getVoronoiNode() {
		return voronoiNode;
	}
	
	public void setVoronoiNode(int nodeId) {
		this.voronoiNode = nodeId;
	}
	
	public double getVoronoiDistance() {
		return voronoiDistance;
	}
	
	public void setVoronoiDistance(double distance) {
		this.voronoiDistance = distance;
	}
	
	public void setHeight(double h, double seaLevel) {
		height = h;
		this.seaLevel = seaLevel;
		if (h <= seaLevel) {
			this.isOcean = true;
		}
	}

	public void setNation(Nation n) {
		nation = n;
	}

	public Nation getNation() {
		return nation;
	}

	public void setTemp(double ambientTemp) {
		//System.out.println(lat);
		double degreeLostPerLatitude = -0.8;

		double amplitude = (32 + 20) / 2;
		double offset = -20;
		double latSub = amplitude * Math.cos(Math.toRadians(lat)) + offset;

		//System.out.println(latSub);
		double heightSub = 0;
		if (isOcean == false) {
			double highestAltitude = 8800; //in meters;
			double altitude = WorldGen.lerp(seaLevel, 1, height);
			//System.out.println(height);
			heightSub = (((altitude * highestAltitude) / 1000) * -4.3); //according to everyone, temperature drops by 4.3 C every 1km going up
		}
		
		//System.out.println("latsub: " + latSub);
		//System.out.println("Heightsub: " + heightSub + " at " + ((height - seaLevel) * 8800));
		//System.out.println("Ambient temp: " + ambientTemp);
		temp = (ambientTemp + latSub + heightSub);
		
		if (temp > 30 && isOcean == false) {
			subTerrain = subTerrainType.Desert;
			R = 255;
			G = 255;
			B = 0;
		}
		
		else if (temp > 5 && isOcean == false) {
			subTerrain = subTerrainType.Tropical;
			R = 144;
			G = 238;
			B = 144;
		}
		else if (temp > -10 && isOcean == false) {
			subTerrain = subTerrainType.Boreal;
			R = 1;
			G = 50;
			B = 32;
		}
		
		else if (temp > -10 && isOcean == false)  {
			subTerrain = subTerrainType.Tundra;
			R = 181;
			G = 101;
			B = 29;
		}
		else if ((temp < -10 && isOcean == false)){
			subTerrain = subTerrainType.Arctic;
			R = 211;
			G = 211;
			B = 211;
		}
		
		if (temp < -20) {
			//System.out.println("ICE!");
			subTerrain = subTerrainType.IceSheet;
			R = 255;
			G = 255;
			B = 255;
		}

		if (this.height > 0.8) {
			R = 255;
			G = 0;
			B = 0;
		}
		
		//System.out.println(temp + " temp");
		
	}
	public void setRGBTerrainMode() { //seaLevel by default is 0.55
		//System.out.println("Height: " + height + " SeaLevel: " + seaLevel);
		if (this.isOcean) {
			R = 0;
			G = 0;
			B = 255;
			terrain = terrainType.Ocean;
		}
		
		else if (isCoastal()) {
			R = 194;
			G = 178;
			B = 128;
			terrain = terrainType.Beach;
		}

		else if (height < seaLevel + 0.25) {
			R = 0;
			G = 255;
			B = 0;
			terrain = terrainType.Plains;
		}
		
		else if (height < seaLevel + 0.5) {
			R = 139;
			G = 119;
			B = 101;
			terrain = terrainType.Highlands;
		}
		
		else {
			R = 105;
			G = 105;
			B = 105;
			terrain = terrainType.Mountian;
		}

		if (isRiver) {
			R = 0;
			G = 0;
			B = 255;
		}

		if (subTerrain == subTerrainType.IceSheet && isRiver == false) {
			R = 255;
			G = 255;
			B = 255;
		}

		
		/*R = (int)Math.round((255*height));
		G = (int)Math.round((255*height));
		B = (int)Math.round((255*height));*/
		//System.out.println(R + " " + G + " " + B);
	}
	
	public void setRGBHeightMap(double minHeight, double maxHeight) {
		//System.out.println("Height: " + height + " SeaLevel: " + seaLevel);
		double heightRange = maxHeight - seaLevel;
		double heightNormalized = (height - seaLevel) / heightRange;
		R = (int)Math.round(255.0 * heightNormalized);
		G = (int)Math.round(0);
		B = (int)Math.round(0);

		if (this.isOcean) {
			R = 0;
			G = 0;
			B = 255;
		}
	}

	public void setRGBTempMode() {
		R = Math.min((int)Math.round(255 * temp / 40), 255);
		G = Math.min((int)Math.round(255 * temp / 40), 255);
		B = Math.min((int)Math.round(255 * temp / 40), 255);

		R = Math.max(0, R);
		G = Math.max(0, G);
		B = Math.max(0, B);
	}

	public void setRGBRainfallMode() {
		R = Math.min((int)Math.round(255 * rainfall), 255);
		G = Math.min((int)Math.round(255 * rainfall), 255);
		B = Math.min((int)Math.round(255 * rainfall), 255);

		if (rainfall == 0) {
			setRGBHeightMap(0, 1);
		}
		
	}

	public void setRGBHumidityMode() {
		R = Math.min((int)Math.round(255 * humidity), 255);
		G = Math.min((int)Math.round(255 * humidity), 255);
		B = Math.min((int)Math.round(255 * humidity), 255);

		R = Math.max(0, R);
		G = Math.max(0, G);
		B = Math.max(0, B);
	}

	public void setRGBSubTerrainMode() {
		setHumidity(humidity);
	}
	
	public void setHumidity(double humidity1) {
		this.humidity = humidity1;
		rainfall = 1000 * humidity1;
		if (this.temp > 40) { //Temps above this are barren
			subTerrain = subTerrainType.Desert;
			R = 255;
			G = 255;
			B = 0;
		}
		else if (this.temp > 20) { // very hot
			if (this.humidity > 0.8) {
				subTerrain = subTerrainType.RainForest;
				R = 32;
				G = 64;
				B = 32;
			} else if (this.humidity > 0.6) {
				subTerrain = subTerrainType.Tropical;
				R = 0;
				G = 128;
				B = 0;
			} else if (this.humidity > 0.4) {
				subTerrain = subTerrainType.Savanna;
				R = 255;
				G = 165;
				B = 0;
			} else {
				subTerrain = subTerrainType.Desert;
				R = 255;
				G = 255;
				B = 0;
			}
		} else if (this.temp > 10) { // hot
			if (this.humidity > 0.8) {
				subTerrain = subTerrainType.RainForest;
				R = 32;
				G = 64;
				B = 32;
			} else if (this.humidity > 0.6) {
				subTerrain = subTerrainType.Savanna;
				R = 0;
				G = 255;
				B = 135;
			} else if (this.humidity > 0.3) {
				subTerrain = subTerrainType.Plains;
				R = 0;
				G = 255;
				B = 0;
			} else {
				subTerrain = subTerrainType.Desert;
				R = 255;
				G = 255;
				B = 0;
			}
		} else if (this.temp > 0) { // moderate
			if (this.humidity > 0.7) {
				subTerrain = subTerrainType.Forest;
				R = 0;
				G = 255;
				B = 135;
			} else if (this.humidity > 0.4) {
				subTerrain = subTerrainType.Plains;
				R = 0;
				G = 255;
				B = 0;
			} else if (this.humidity > 0.2) {
				subTerrain = subTerrainType.Shrubland; // Transitional biome
				R = 139;
				G = 69;
				B = 19;
			} else {
				subTerrain = subTerrainType.Desert;
				R = 255;
				G = 255;
				B = 0;
			}
		} else if (this.temp > -10) { // cool
			if (this.humidity > 0.6) {
				subTerrain = subTerrainType.Boreal;
				R = 0;
				G = 0;
				B = 0;
			} else if (this.humidity > 0.4) {
				subTerrain = subTerrainType.Tundra;
				R = 181;
				G = 101;
				B = 29;
			} else if (this.humidity > 0.2) {
				subTerrain = subTerrainType.Taiga; // Transitional biome
				R = 128;
				G = 128;
				B = 128;
			} else {
				subTerrain = subTerrainType.Arctic;
				R = 211;
				G = 211;
				B = 211;
			}
		} else if (this.temp > -20) { // cold
			if (this.humidity > 0.8) {
				subTerrain = subTerrainType.Boreal;
				R = 0;
				G = 0;
				B = 0;
			} else if (this.humidity > 0.4) {
				subTerrain = subTerrainType.Tundra;
				R = 181;
				G = 101;
				B = 29;
			} else if (this.humidity > 0.2) {
				subTerrain = subTerrainType.Taiga; // Transitional biome
				R = 128;
				G = 128;
				B = 128;
			} else {
				subTerrain = subTerrainType.Arctic;
				R = 211;
				G = 211;
				B = 211;
			}
		}

		else {
			subTerrain = subTerrainType.IceSheet;
			R = 255;
			G = 255;
			B = 255;
		}

		if (this.isOcean) {

			if (this.temp < -20) {
				subTerrain = subTerrainType.IceSheet;
				R = 255;
				G = 255;
				B = 255;
			}

			else {
				subTerrain = subTerrainType.Ocean;
				R = 0;
				G = 0;
				B = 255;
			}

		}
		
		if (isRiver) {
			R = 0;
			G = 0;
			B = 255;
		}

		if (height > 0.8) {
			R = 255;
			G = 255;
			B = 255;
		}

	}
	public double getHeight() {
		return height;
	}

	public double getTemp() {
		return temp;
	}

	public double getHumidity() {
		return humidity;
	}
	public boolean isOcean() {
		return this.isOcean;
	}

	public double getRainfall() {
		return rainfall;
	}

	public void setRainfall(double rainfall) {
		this.rainfall = rainfall;
	}

	public void setCloudAlpha(double cloudRGB) {
		R = (int) Math.min(R + cloudRGB, 255);
		G = (int) Math.min(G + cloudRGB, 255);
		B = (int) Math.min(B + cloudRGB, 255);
		//System.out.println(R + " " + G + " " + B);
	}

	public void setRiver() {
        isRiver = true;
        R = 0;
        G = 0;
        B = 255; // Blue color for rivers
    }

    public boolean isRiver() {
        return isRiver;
    }

	public boolean isCoastal() {
		return isCoastal;
	}

	public void setCoastal() {
		isCoastal = true;
	}

	public int getX() {
		return whereAreWe[0];
	}

	public int getY() {
		return whereAreWe[1];
	}	

	public boolean isContinentBorder() {
		return isContinentBorder;
	}

	public void setContinentBorder(boolean isContinentBorder) {
		this.isContinentBorder = isContinentBorder;
	}
}
