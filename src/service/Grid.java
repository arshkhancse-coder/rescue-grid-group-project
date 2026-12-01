package service;
import exception.InvalidLocationException;
import model.Location;
import java.util.*;
/** City map: blocked cells (buildings) and road traffic cost (1 normal, 2 moderate, 4 heavy). */
public class Grid {
    public static final int[] TRAFFIC_LEVELS = {1, 2, 4};
    private final int rows, cols;
    private final boolean[][] blocked;
    private final int[][] cost;
    public Grid(int rows, int cols) {
        this.rows = rows; this.cols = cols; blocked = new boolean[rows][cols]; cost = new int[rows][cols];
        for (int[] r : cost) Arrays.fill(r, 1);
    }
    public int getRows() { return rows; }
    public int getCols() { return cols; }
    public boolean inBounds(Location l) { return l.getRow() >= 0 && l.getRow() < rows && l.getCol() >= 0 && l.getCol() < cols; }
    public synchronized boolean isBlocked(int r, int c) { return blocked[r][c]; }
    public synchronized boolean isBlocked(Location l) { return blocked[l.getRow()][l.getCol()]; }
    public synchronized boolean isWalkable(Location l) { return inBounds(l) && !blocked[l.getRow()][l.getCol()]; }
    public synchronized void setBlocked(Location l, boolean b) { blocked[l.getRow()][l.getCol()] = b; if (b) cost[l.getRow()][l.getCol()] = 1; }
    public synchronized void block(int r1, int c1, int r2, int c2) { for (int r = r1; r <= r2; r++) for (int c = c1; c <= c2; c++) blocked[r][c] = true; }
    public synchronized int getCost(int r, int c) { return cost[r][c]; }
    public synchronized int getCost(Location l) { return cost[l.getRow()][l.getCol()]; }
    public synchronized void setTraffic(int r1, int c1, int r2, int c2, int level) {
        for (int r = r1; r <= r2; r++) for (int c = c1; c <= c2; c++) if (!blocked[r][c]) cost[r][c] = level;
    }
    /** Click-cycles a road cell: normal -> moderate -> heavy -> normal. */
    public synchronized void cycleTraffic(Location l) {
        int cur = cost[l.getRow()][l.getCol()];
        for (int i = 0; i < TRAFFIC_LEVELS.length; i++) if (TRAFFIC_LEVELS[i] == cur) { cost[l.getRow()][l.getCol()] = TRAFFIC_LEVELS[(i + 1) % TRAFFIC_LEVELS.length]; return; }
        cost[l.getRow()][l.getCol()] = 1;
    }
    public synchronized int pathCost(List<Location> path) { int s = 0; for (Location l : path) s += cost[l.getRow()][l.getCol()]; return s; }

    /** Dijkstra on road cost (4-directional). Returns the cells after 'from' up to and including 'to'. */
    public synchronized List<Location> shortestPath(Location from, Location to) throws InvalidLocationException {
        if (!isWalkable(from) || !isWalkable(to)) throw new InvalidLocationException("Location " + from + " or " + to + " is not on a road");
        int[][] dist = new int[rows][cols];
        for (int[] row : dist) Arrays.fill(row, Integer.MAX_VALUE);
        Location[][] prev = new Location[rows][cols];
        PriorityQueue<int[]> pq = new PriorityQueue<>((a, b) -> Integer.compare(a[0], b[0]));
        dist[from.getRow()][from.getCol()] = 0;
        pq.add(new int[]{0, from.getRow(), from.getCol()});
        int[] dr = {1, -1, 0, 0}, dc = {0, 0, 1, -1};
        while (!pq.isEmpty()) {
            int[] cur = pq.poll();
            if (cur[0] > dist[cur[1]][cur[2]]) continue;
            if (cur[1] == to.getRow() && cur[2] == to.getCol()) break;
            for (int k = 0; k < 4; k++) {
                int nr = cur[1] + dr[k], nc = cur[2] + dc[k];
                if (!isWalkable(new Location(nr, nc))) continue;
                int nd = cur[0] + cost[nr][nc];
                if (nd < dist[nr][nc]) { dist[nr][nc] = nd; prev[nr][nc] = new Location(cur[1], cur[2]); pq.add(new int[]{nd, nr, nc}); }
            }
        }
        if (dist[to.getRow()][to.getCol()] == Integer.MAX_VALUE) throw new InvalidLocationException("No route from " + from + " to " + to);
        LinkedList<Location> path = new LinkedList<>();
        Location c = to;
        while (!c.equals(from)) { path.addFirst(c); c = prev[c.getRow()][c.getCol()]; }
        return new ArrayList<>(path);
    }
}
