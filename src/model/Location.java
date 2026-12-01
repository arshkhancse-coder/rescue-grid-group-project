package model;
public class Location {
    private final int row, col;
    public Location(int row, int col) { this.row = row; this.col = col; }
    public int getRow() { return row; }
    public int getCol() { return col; }
    public int distanceTo(Location o) { return Math.abs(row - o.row) + Math.abs(col - o.col); }
    @Override public boolean equals(Object o) { return o instanceof Location && ((Location) o).row == row && ((Location) o).col == col; }
    @Override public int hashCode() { return 31 * row + col; }
    @Override public String toString() { return "(" + row + "," + col + ")"; }
}
