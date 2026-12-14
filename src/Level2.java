import java.util.ArrayList;
import java.util.List;

/**
 * Level2 class
 * Builds the "Blue Solar System" maze for Level 2 and emits the ordered list
 * of sprites that GamePanel should paint. Compared with Level 1 this maze is
 * intentionally more complex: it uses a larger logical grid and is "braided"
 * after generation, which knocks down walls around dead ends to open loops.
 * The result is a tangled maze with many branching corridors that all look
 * like viable routes toward the exit, making the correct path non-obvious.
 * Kaneya starts at the top-left; distant corridors are darkened by distance
 * from the start to reinforce the "not obvious where to go" shadowing.
 *
 * This class currently only produces the static maze layout and the player so
 * the grid can be approved. Tokens, the exit marker, the timer and the chasing
 * black hole are added in later tasks; the grid positions are exposed via
 * getters for that purpose.
 *
 * @author Vihitha Kumar
 * @version December 12, 2026
 */
class Level2 {

    // On-screen size of one maze tile in pixels. Slightly smaller than Level 1
    // so a larger, more complex maze still fits inside the 800x600 play-field.
    static final int TILE = 16;

    // Fixed play-field size (matches the 800x600 background art).
    static final int SCREEN_W = 800;
    static final int SCREEN_H = 600;

    // Logical maze size. 23x15 -> 47x31 tiles (752x496 px at 16px), noticeably
    // bigger and more winding than Level 1's 19x13 grid.
    private static final int CELLS_W = 23;
    private static final int CELLS_H = 15;

    // Asset paths: bare file names only (resolved against the run directory,
    // the project root). Never use a machine-specific absolute path.
    private static final String BG = "Level2_BG.png";
    private static final String WALL = "Level2_MazeTile.png";
    private static final String FLOOR = "Level2_FloorTile.png";
    // Reuse the Level 1 exit door + token art for now (Level 2 has no
    // dedicated PNGs for these yet).
    private static final String EXIT_IMG = "Level1_Exit.png";
    private static final String TOKEN_IMG = "Level1_Token.png";

    // Token-placement tuning. Tokens are deliberately placed FAR from the
    // solution path (deep inside dead-end branches) so they never hint at the
    // correct route; the player must commit to exploring wrong corridors.
    // detourMin/detourMax bound how far (in tiles) off the path a token sits;
    // minSep keeps the three tokens spread across the maze. The values stay
    // within a distance that still lets a skilled run finish under 60s.
    private static final int DETOUR_MIN = 20;
    private static final int DETOUR_MAX = 42;
    private static final int MIN_SEP = 24;
    // Fractional anchor points along the start->exit path where we look for an
    // off-path token. Spread across the route so each token pulls the player
    // through a different region, keeping a 60s clear realistically doable.
    private static final double[] TOKEN_ANCHORS = {0.28, 0.55, 0.80};

    // Fixed seed keeps the layout stable between runs while we build/verify it.
    private static final long SEED = 88421L;

    // Second seed that drives the braid (loop) pass, plus the chance of opening
    // each dead end. A high probability yields lots of deceptive false paths.
    private static final long BRAID_SEED = 4117L;
    // Kept moderate so plenty of dead ends survive as deceptive false paths.
    private static final double BRAID_PROBABILITY = 0.45;

    // Number of extra cul-de-sac branches carved into the maze after braiding,
    // to further pad the layout with tempting wrong paths.
    private static final int EXTRA_DEAD_ENDS = 16;
    private static final long BRANCH_SEED = 90210L;

    private final Maze maze;
    // Grid coords of the 3 tokens (chosen just after the layout is finalised).
    private final List<int[]> tokenCells;
    // Pixel offset used to center the maze grid inside the panel.
    private final int offsetX;
    private final int offsetY;
    private final int panelW;
    private final int panelH;

    public Level2() {
        maze = new Maze(CELLS_W, CELLS_H, SEED);

        // Start at the top-left cell, exit at the bottom-right cell.
        maze.setStart(0, 0);
        maze.setExit(CELLS_W - 1, CELLS_H - 1);

        // Braid the maze: a moderate pass opens *some* dead ends into loops
        // (so branches look like valid routes) while leaving many cul-de-sacs
        // intact as deceptive false paths.
        maze.braid(BRAID_PROBABILITY, BRAID_SEED);

        // Pad the layout with extra dead-end branches so there are more tempting
        // wrong turns that lead nowhere.
        maze.growDeadEnds(EXTRA_DEAD_ENDS, 4, 11, BRANCH_SEED);

        // Recompute distances AFTER the final layout is fixed.
        maze.computeDistances();

        // Choose three token cells that sit a short detour off the solution
        // path (near enough to grab within 60s, far enough to not give it away).
        tokenCells = chooseTokenCells();

        // Center the maze inside the fixed 800x600 play-field.
        panelW = SCREEN_W;
        panelH = SCREEN_H;
        offsetX = (SCREEN_W - maze.gridW * TILE) / 2;
        offsetY = (SCREEN_H - maze.gridH * TILE) / 2;
    }

    /**
     * Picks three token cells that are a bounded walking detour (DETOUR_MIN ..
     * DETOUR_MAX tiles) away from anchor points along the BFS solution path,
     * never on the path itself, and spread apart from one another. Keeping them
     * close-but-off the route means the player still has to make a choice at
     * junctions, yet collecting all three and reaching the exit stays feasible
     * inside the 60-second time limit.
     */
    private List<int[]> chooseTokenCells() {
        List<int[]> path = maze.solve();
        List<int[]> chosen = new ArrayList<>();
        if (path.isEmpty()) {
            return chosen; // Defensive: should never happen in a connected maze.
        }

        // For every floor cell, the walking distance to the NEAREST cell on the
        // solution path. A token is only "off the route" if this value is
        // several tiles, since the winding corridor may pass near it elsewhere.
        int[][] toPath = nearestPathDistance(path);

        // Walking distance from the start, to keep the total route feasible in 60s.
        int[][] fromStart = maze.distancesFrom(maze.getStart()[0], maze.getStart()[1]);

        for (double anchor : TOKEN_ANCHORS) {
            int idx = (int) Math.round(anchor * (path.size() - 1));
            idx = Math.max(0, Math.min(path.size() - 1, idx));
            int[] node = path.get(idx);
            // Distance from the anchor to each cell (pulls tokens to this region).
            int[][] fromNode = maze.distancesFrom(node[0], node[1]);

            int[] best = null;
            int bestKey = Integer.MAX_VALUE;
            for (int r = 1; r < maze.gridH - 1; r++) {
                for (int c = 1; c < maze.gridW - 1; c++) {
                    int off = toPath[r][c];
                    if (off < DETOUR_MIN || off > DETOUR_MAX) {
                        continue; // too close (gives the path away) or too far
                    }
                    if (fromStart[r][c] < 0) {
                        continue; // unreachable
                    }
                    if (tooCloseToChosen(r, c, chosen)) {
                        continue; // keep tokens spread across the maze
                    }
                    int reach = fromNode[r][c];
                    if (reach < 0) {
                        continue;
                    }
                    // Strongly prefer dead-end tips (1 open neighbour) and cells
                    // as far off the route as possible, so tokens sit deep inside
                    // wrong branches. A small weight on region-distance keeps the
                    // three tokens in different areas of the maze.
                    int openNeighbors = countOpenNeighbors(r, c);
                    int deadEndBonus = (openNeighbors == 1) ? 0 : 40;
                    int key = reach / 3
                            + (DETOUR_MAX - off) * 6   // reward being far from path
                            + deadEndBonus;
                    if (key < bestKey) {
                        bestKey = key;
                        best = new int[]{r, c};
                    }
                }
            }
            if (best != null) {
                chosen.add(best);
            }
        }
        return chosen;
    }

    // Number of orthogonally adjacent floor tiles for a given cell.
    private int countOpenNeighbors(int r, int c) {
        int n = 0;
        if (maze.isFloor(r - 1, c)) {
            n++;
        }
        if (maze.isFloor(r + 1, c)) {
            n++;
        }
        if (maze.isFloor(r, c - 1)) {
            n++;
        }
        if (maze.isFloor(r, c + 1)) {
            n++;
        }
        return n;
    }

    // Multi-source BFS returning, for every floor cell, its walking distance to
    // the closest cell in the given path (0 for path cells themselves).
    private int[][] nearestPathDistance(List<int[]> path) {
        int[][] d = new int[maze.gridH][maze.gridW];
        for (int[] row : d) {
            java.util.Arrays.fill(row, -1);
        }
        java.util.Deque<int[]> q = new java.util.ArrayDeque<>();
        for (int[] p : path) {
            d[p[0]][p[1]] = 0;
            q.add(p);
        }
        int[] dr = {-1, 1, 0, 0};
        int[] dc = {0, 0, -1, 1};
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            for (int k = 0; k < 4; k++) {
                int nr = cur[0] + dr[k];
                int nc = cur[1] + dc[k];
                if (nr >= 0 && nc >= 0 && nr < maze.gridH && nc < maze.gridW
                        && d[nr][nc] == -1 && maze.isFloor(nr, nc)) {
                    d[nr][nc] = d[cur[0]][cur[1]] + 1;
                    q.add(new int[]{nr, nc});
                }
            }
        }
        return d;
    }

    // True if (r,c) is within MIN_SEP tiles of an already-chosen token.
    private boolean tooCloseToChosen(int r, int c, List<int[]> chosen) {
        for (int[] t : chosen) {
            if (Math.abs(t[0] - r) + Math.abs(t[1] - c) < MIN_SEP) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the sprites that make up the static Level 2 scene, in paint
     * order: background first, then every tile (no shadow/fog), then the exit
     * door and the three tokens on top. The black hole is intentionally not
     * drawn yet.
     */
    public ArrayList<Sprite> buildSprites() {
        ArrayList<Sprite> sprites = new ArrayList<>();
        sprites.add(new BackgroundSprite(BG));

        for (int r = 0; r < maze.gridH; r++) {
            for (int c = 0; c < maze.gridW; c++) {
                int px = offsetX + c * TILE;
                int py = offsetY + r * TILE;
                boolean wall = maze.isWall(r, c);
                String img = wall ? WALL : FLOOR;
                sprites.add(new Tile(img, px, py, TILE, 0));
            }
        }

        // Exit door drawn on top of its floor tile.
        int[] ex = maze.getExit();
        sprites.add(new Tile(EXIT_IMG, offsetX + ex[1] * TILE, offsetY + ex[0] * TILE, TILE, 0));

        // Tokens drawn on top of everything, on their detour cells.
        for (int[] cell : tokenCells) {
            sprites.add(new Token(TOKEN_IMG, offsetX + cell[1] * TILE, offsetY + cell[0] * TILE, TILE));
        }

        return sprites;
    }

    /**
     * Returns a copy of the grid coordinates of the three tokens, for later
     * tasks (pickup collision, restart, HUD).
     */
    public List<int[]> getTokenCells() {
        List<int[]> copy = new ArrayList<>();
        for (int[] t : tokenCells) {
            copy.add(t.clone());
        }
        return copy;
    }

    /**
     * Builds the player sprite (Kaneya) positioned at the maze start and bound
     * to this level's grid geometry for smooth, wall-aware movement. Returned
     * sprite is added to the GamePanel and stepped every animation tick.
     */
    public Player createPlayer() {
        int[] s = maze.getStart();
        return new Player(maze, TILE, offsetX, offsetY, s[0], s[1]);
    }

    public int getOffsetX() {
        return offsetX;
    }

    public int getOffsetY() {
        return offsetY;
    }

    public Maze getMaze() {
        return maze;
    }

    public int[] getStartCell() {
        return maze.getStart();
    }

    public int[] getExitCell() {
        return maze.getExit();
    }

    public int getPanelWidth() {
        return panelW;
    }

    public int getPanelHeight() {
        return panelH;
    }
}
