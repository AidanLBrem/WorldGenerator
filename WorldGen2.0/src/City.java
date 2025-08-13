public class City {
    private int x;
    private int y;
    private Nation nation;

    public City(int x, int y, Nation nation) {
        this.x = x;
        this.y = y;
        this.nation = nation;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public Nation getNation() {
        return nation;
    }
}