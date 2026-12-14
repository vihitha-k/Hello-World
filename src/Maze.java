import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Maze class
 * Generates a connected "perfect" maze on an odd-sized grid using an
 * iterative randomized depth-first search (recursive backtracker). Because
 * every open cell is carved from a starting cell, the result is fully
 * connected by construction. On top of the generated maze it can carve a
 * rectangular "plaza" (a central room), and it exposes helpers for BFS
 * shortest-path finding and BFS distance fields, which Level1 uses to place
 * the exit, the coins (always on the solution path) and the shadow gradient.
 *
 * @author Vihitha Kumar
 * @version December 8, 2026
 */
class Maze {

    // Number of logical maze cells across / down.
    final int cellsW;
    final int cellsH;
    // Grid dimensions: a wall line sits between every pair of cells, so the
    // grid is always an odd number of tiles in both directions.
    final int gridW;
    final int gridH;

    // grid[r][c]: 1 == wall (solid), 0 == floor (open).
    private final int[][] grid;
    // BFS distance (in tiles) from the start for every floor cell, -1 for walls.
    private int[][] dist;

    // Start and exit live at grid coordinates {row, col}.
    private int[] start;
    private int[] exit;
    // Inclusive grid-coordinate bounds of the central plaza room.
    private int[] plazaBounds; // {r0, c0, r1, c1}

    /**
     * Builds and carves a maze with the given number of logical cells and a
     * fixed seed (deterministic). A random seed is used if seed is null.
     */
    public Maze(int cellsW, int cellsH, Long seed) {
        this.cellsW = cellsW;
        this.cellsH = cellsH;
        this.gridW = 2 * cellsW + 1;
        this.gridH = 2 * cellsH + 1;
        this.grid = new int[gridH][gridW];
        Random rng = (seed == null) ? new Random() : new Random(seed);
        carve(rng);
    }

    // Fill everything solid, then dig out passages from the top-left cell.
    private void carve(Random rng) {
        for (int[] row : grid) {
            Arrays.fill(row, 1);
        }
        // A "cell" index (ci, cj) maps to grid coord (r = 2*cj+1, c = 2*ci+1).
        boolean[][] visited = new boolean[cellsW][cellsH];
        Deque<int[]> stack = new ArrayDeque<>();

        int c0 = 0;
        int r0 = 0;
        visited[c0][r0] = true;
        openCell(c0, r0);
        stack.push(new int[]{c0, r0});

        // Neighbor offsets in cell-space: each is 2 grid-tiles away.
        int[] dx = {1, -1, 0, 0};
        int[] dy = {0, 0, 1, -1};

        while (!stack.isEmpty()) {
            int[] cur = stack.peek();
            List<int[]> unvisited = new ArrayList<>();
            for (int k = 0; k < 4; k++) {
                int nx = cur[0] + dx[k];
                int ny = cur[1] + dy[k];
                if (nx >= 0 && ny >= 0 && nx < cellsW && ny < cellsH && !visited[nx][ny]) {
                    unvisited.add(new int[]{nx, ny, dx[k], dy[k]});
                }
            }
            if (unvisited.isEmpty()) {
                stack.pop();
                continue;
            }
            int[] nxt = unvisited.get(rng.nextInt(unvisited.size()));
            visited[nxt[0]][nxt[1]] = true;
            openCell(nxt[0], nxt[1]);
            // Knock down the wall between current and next.
            int midC = 2 * cur[0] + 1 + nxt[2];
            int midR = 2 * cur[1] + 1 + nxt[3];
            grid[midR][midC] = 0;
            stack.push(new int[]{nxt[0], nxt[1]});
        }
    }

    private void openCell(int ci, int cj) {
        grid[2 * cj + 1][2 * ci + 1] = 0;
    }

    /**
     * Clears a solid rectangular room whose cell-space corners are
     * (ci0,cj0)..(ci1,cj1), inclusive. The returned array is the inclusive
     * grid-coordinate bounds {r0, c0, r1, c1} of the room.
     */
    public int[] carvePlaza(int ci0, int cj0, int ci1, int cj1) {
        int gTop = 2 * cj0;
        int gBottom = 2 * cj1 + 2;
        int gLeft = 2 * ci0;
        int gRight = 2 * ci1 + 2;
        for (int r = gTop; r <= gBottom; r++) {
            for (int c = gLeft; c <= gRight; c++) {
                // Keep the outer border solid so the maze never leaks off-grid.
                if (r > 0 && c > 0 && r < gridH - 1 && c < gridW - 1) {
                    grid[r][c] = 0;
                }
            }
        }
        this.plazaBounds = new int[]{gTop, gLeft, gBottom, gRight};
        return this.plazaBounds;
    }

    /**
     * Braids the perfect maze by removing a fraction of its dead ends. For every
     * dead-end tile (a floor tile with exactly one open neighbour) the algorithm
     * knocks down a wall on a second side, opening a loop. The result is a maze
     * with many redundant, branching corridors that all look like viable routes
     * toward the exit -- the "multiple paths that look correct" requirement for
     * the later levels. {@code probability} (0.0..1.0) is the share of dead ends
     * that get opened; a higher value yields a more tangled, less linear maze.
     *
     * @param probability chance of removing each individual dead end
     * @param seed        deterministic seed so the layout is reproducible
     */
    public void braid(double probability, long seed) {
        Random rng = new Random(seed);
        int[] dr = {-1, 1, 0, 0};
        int[] dc = {0, 0, -1, 1};
        // Sweep every interior tile; collect dead ends first so opening one
        // passage does not stop another tile from being considered.
        for (int r = 1; r < gridH - 1; r++) {
            for (int c = 1; c < gridW - 1; c++) {
                if (grid[r][c] != 0) {
                    continue; // not a floor tile
                }
                int openNeighbors = 0;
                for (int k = 0; k < 4; k++) {
                    if (isFloor(r + dr[k], c + dc[k])) {
                        openNeighbors++;
                    }
                }
                if (openNeighbors != 1) {
                    continue; // not a dead end
                }
                if (rng.nextDouble() > probability) {
                    continue; // keep this dead end closed
                }
                // Find wall neighbours whose far side is an open floor cell.
                List<int[]> candidates = new ArrayList<>();
                for (int k = 0; k < 4; k++) {
                    int wr = r + dr[k];
                    int wc = c + dc[k];
                    int fr = r + 2 * dr[k];
                    int fc = c + 2 * dc[k];
                    if (inGrid(wr, wc) && inGrid(fr, fc)
                            && grid[wr][wc] == 1 && grid[fr][fc] == 0
                            && wr > 0 && wc > 0 && wr < gridH - 1 && wc < gridW - 1) {
                        candidates.add(new int[]{wr, wc});
                    }
                }
                if (!candidates.isEmpty()) {
                    int[] wall = candidates.get(rng.nextInt(candidates.size()));
                    grid[wall[0]][wall[1]] = 0; // open the loop
                }
            }
        }
    }

    /**
     * Grows {@code count} extra cul-de-sac branches into the maze to pad it with
     * tempting dead-end false paths. Each branch starts at a random interior
     * floor cell and walks a short, straight-ish dig into surrounding walls,
     * opening a corridor that terminates in a dead end (or joins existing floor
     * incidentally). Because branches start and end on the grid, connectivity of
     * the real solution path is preserved.
     *
     * @param count number of branches to attempt
     * @param minLen minimum / maximum branch length (in tiles)
     * @param seed   deterministic seed so the layout is reproducible
     */
    public void growDeadEnds(int count, int minLen, int maxLen, long seed) {
        Random rng = new Random(seed);
        int[] dr = {-1, 1, 0, 0};
        int[] dc = {0, 0, -1, 1};
        int attempts = 0;
        int grown = 0;
        while (grown < count && attempts < count * 12) {
            attempts++;
            // Pick a random interior floor cell to branch from.
            int r = 1 + rng.nextInt(gridH - 2);
            int c = 1 + rng.nextInt(gridW - 2);
            if (grid[r][c] != 0) {
                continue;
            }
            int dir = rng.nextInt(4);
            int len = minLen + rng.nextInt(Math.max(1, maxLen - minLen + 1));
            int cr = r;
            int cc = c;
            boolean ok = true;
            for (int step = 0; step < len; step++) {
                int nr = cr + dr[dir];
                int nc = cc + dc[dir];
                // Stay one tile inside the outer border.
                if (nr < 1 || nc < 1 || nr > gridH - 2 || nc > gridW - 2) {
                    ok = false;
                    break;
                }
                // Only carve through walls; stop if we hit existing floor so the
                // branch keeps a dead-end character rather than looping through.
                if (grid[nr][nc] == 0) {
                    break;
                }
                grid[nr][nc] = 0;
                cr = nr;
                cc = nc;
            }
            if (ok && (cr != r || cc != c)) {
                grown++;
            }
        }
    }

    public void setStart(int ci, int cj) {
        int r = 2 * cj + 1;
        int c = 2 * ci + 1;
        grid[r][c] = 0;
        this.start = new int[]{r, c};
    }

    public void setExit(int ci, int cj) {
        int r = 2 * cj + 1;
        int c = 2 * ci + 1;
        grid[r][c] = 0;
        this.exit = new int[]{r, c};
    }

    /**
     * Computes the BFS distance field from the start. Must be called after
     * start is set. Distance is measured in tiles (Manhattan steps on floor).
     */
    public void computeDistances() {
        dist = new int[gridH][gridW];
        for (int[] row : dist) {
            Arrays.fill(row, -1);
        }
        Deque<int[]> q = new ArrayDeque<>();
        dist[start[0]][start[1]] = 0;
        q.add(start);
        int[] dr = {-1, 1, 0, 0};
        int[] dc = {0, 0, -1, 1};
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            for (int k = 0; k < 4; k++) {
                int nr = cur[0] + dr[k];
                int nc = cur[1] + dc[k];
                if (inGrid(nr, nc) && grid[nr][nc] == 0 && dist[nr][nc] == -1) {
                    dist[nr][nc] = dist[cur[0]][cur[1]] + 1;
                    q.add(new int[]{nr, nc});
                }
            }
        }
    }

    /**
     * Returns the BFS shortest path from start to exit as a list of grid
     * coordinates. Requires computeDistances() to have been called. The path
     * is reconstructed by walking back from the exit to a neighbor with the
     * next-smallest distance value.
     */
    public List<int[]> solve() {
        List<int[]> path = new ArrayList<>();
        if (dist == null || dist[exit[0]][exit[1]] < 0) {
            return path; // No path (should never happen in a perfect maze).
        }
        int[] cur = exit.clone();
        path.add(cur.clone());
        int[] dr = {-1, 1, 0, 0};
        int[] dc = {0, 0, -1, 1};
        while (!(cur[0] == start[0] && cur[1] == start[1])) {
            int bestR = cur[0];
            int bestC = cur[1];
            int bestD = dist[cur[0]][cur[1]];
            for (int k = 0; k < 4; k++) {
                int nr = cur[0] + dr[k];
                int nc = cur[1] + dc[k];
                if (inGrid(nr, nc) && dist[nr][nc] >= 0 && dist[nr][nc] < bestD) {
                    bestD = dist[nr][nc];
                    bestR = nr;
                    bestC = nc;
                }
            }
            cur = new int[]{bestR, bestC};
            path.add(cur.clone());
        }
        java.util.Collections.reverse(path);
        return path;
    }

    /**
     * Returns a BFS distance field (in tiles) from an arbitrary floor cell to
     * every reachable floor cell. Walls and unreachable cells are -1. Used to
     * place items a bounded detour away from the solution path.
     */
    public int[][] distancesFrom(int sr, int sc) {
        int[][] d = new int[gridH][gridW];
        for (int[] row : d) {
            Arrays.fill(row, -1);
        }
        if (!isFloor(sr, sc)) {
            return d;
        }
        Deque<int[]> q = new ArrayDeque<>();
        d[sr][sc] = 0;
        q.add(new int[]{sr, sc});
        int[] dr = {-1, 1, 0, 0};
        int[] dc = {0, 0, -1, 1};
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            for (int k = 0; k < 4; k++) {
                int nr = cur[0] + dr[k];
                int nc = cur[1] + dc[k];
                if (inGrid(nr, nc) && grid[nr][nc] == 0 && d[nr][nc] == -1) {
                    d[nr][nc] = d[cur[0]][cur[1]] + 1;
                    q.add(new int[]{nr, nc});
                }
            }
        }
        return d;
    }

    public boolean isWall(int r, int c) {
        return grid[r][c] == 1;
    }

    public boolean isFloor(int r, int c) {
        return inGrid(r, c) && grid[r][c] == 0;
    }

    public int distFromStart(int r, int c) {
        return dist == null ? -1 : dist[r][c];
    }

    // True if the grid coordinate falls inside the carved plaza rectangle.
    public boolean inPlaza(int r, int c) {
        if (plazaBounds == null) {
            return false;
        }
        return r >= plazaBounds[0] && r <= plazaBounds[2]
                && c >= plazaBounds[1] && c <= plazaBounds[3];
    }

    public int[] getStart() {
        return start == null ? null : start.clone();
    }

    public int[] getExit() {
        return exit == null ? null : exit.clone();
    }

    public int[] getPlazaBounds() {
        return plazaBounds == null ? null : plazaBounds.clone();
    }

    private boolean inGrid(int r, int c) {
        return r >= 0 && c >= 0 && r < gridH && c < gridW;
    }
}
