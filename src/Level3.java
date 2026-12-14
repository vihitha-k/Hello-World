import java.util.ArrayList;
import java.util.List;

/**
 * Level3 class
 * Builds the "Green Solar System" maze for Level 3 and emits the ordered list
 * of sprites that GamePanel should paint. This maze is the most complex of the
 * three: it uses a larger logical grid than Level 2 and is braided (walls
 * around some dead ends are knocked down to open deceptive loops) and then
 * padded with extra cul-de-sac branches. The net effect is a tangled layout
 * with many branching corridors that all look like viable routes toward the
 * exit, making the correct path non-obvious while staying only slightly harder
 * than Level 2. Kaneya starts at the top-left; the exit door (reusing the
 * Level 1 art) sits at the bottom-right.
 *
 * This class currently only produces the static maze layout, the exit door and
 * the player so the grid can be approved. Tokens, the countdown timer and the
 * chasing black hole are intentionally NOT rendered yet; they are added in
 * later tasks once the layout is signed off. The grid positions are exposed via
 * getters for that purpose.
 *
 * @author Vihitha Kumar
 * @version December 12, 2026
 */
class Level3 {

    // On-screen size of one maze tile in pixels. Same as Level 2; the grid is
    // grown just enough to fit the larger, more complex maze inside 800x600.
    static final int TILE = 16;

    // Fixed play-field size (matches the 800x600 background art).
    static final int SCREEN_W = 800;
    static final int SCREEN_H = 600;

    // Logical maze size. 21x14 -> 43x29 tiles (688x464 px at 16px), a slightly
    // SMALLER overall footprint than Level 2's 23x15 grid, yet the heavier
    // braiding and extra dead-end branches below make it read as the most
    // complex maze of the three despite its more compact size.
    private static final int CELLS_W = 21;
    private static final int CELLS_H = 14;

    // Asset paths: bare file names only (resolved against the run directory,
    // the project root). Never use a machine-specific absolute path.
    private static final String BG = "Level3_BG.png";
    private static final String WALL = "Level3_MazeTile (1).png";
    private static final String FLOOR = "Level3_FloorTile.png";
    // Reuse the Level 1 exit door + token art (Level 3 has no dedicated PNGs).
    private static final String EXIT_IMG = "Level1_Exit.png";
    private static final String TOKEN_IMG = "Level1_Token.png";

    // Fixed seed chosen (via a search over many seeds) to MAXIMIZE the length of
    // the winding start-to-exit route while keeping only a light braid pass. A
    // long, single, serpentine solution is far harder to eyeball than a heavily
    // looped maze -- loops hand the player shortcuts to the exit -- which is why
    // complexity here comes from a long path plus many tempting dead-end
    // branches rather than from heavy braiding.
    private static final long SEED = 10007L;

    // Light braid: open only a small fraction of dead ends so a few false loops
    // appear (deceptive junctions) without meaningfully shortening the real
    // route. The braid and branch seeds are derived from SEED so this exact
    // layout is reproducible between runs.
    private static final long BRAID_SEED = SEED ^ 0x9E3779B9L;
    private static final double BRAID_PROBABILITY = 0.18;

    // Many extra short cul-de-sac branches so there are plenty of tempting wrong
    // turns that lead nowhere, padding the compact grid with false paths.
    private static final int EXTRA_DEAD_ENDS = 26;
    private static final long BRANCH_SEED = SEED ^ 0x51ED270BL;
    private static final int BRANCH_MIN_LEN = 3;
    private static final int BRANCH_MAX_LEN = 8;

    // Token-placement tuning. Because Level 3's solution is one long winding
    // route, "not along the path" means placing tokens on the side-branch
    // dead-ends that growDeadEnds carved off the main corridor. We keep tokens
    // genuinely off the route (at least OFF_PATH_MIN tiles away from any path
    // cell), prefer the deep tips of branches, and spread them across the maze
    // by choosing one per horizontal third so they look sporadic, not clustered.
    private static final int OFF_PATH_MIN = 2;
    // Minimum Manhattan distance kept between two chosen tokens so they stay
    // spread out rather than crowding into the same corner of a region.
    private static final int MIN_SEP = 12;
    private static final int TOKEN_COUNT = 3;

    private final Maze maze;
    // Grid coords of the 3 tokens (chosen just after the layout is finalised).
    private final List<int[]> tokenCells;
    // Pixel offset used to center the maze grid inside the panel.
    private final int offsetX;
    private final int offsetY;
    private final int panelW;
    private final int panelH;

    public Level3() {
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
        maze.growDeadEnds(EXTRA_DEAD_ENDS, BRANCH_MIN_LEN, BRANCH_MAX_LEN, BRANCH_SEED);

        // Recompute distances AFTER the final layout is fixed.
        maze.computeDistances();

        // Choose three token cells that sit off the solution route (on side-
        // branch dead-ends) and are spread across the maze so they are not
        // simply handed to the player on the way to the exit.
        tokenCells = chooseTokenCells();

        // Center the maze inside the fixed 800x600 play-field.
        panelW = SCREEN_W;
        panelH = SCREEN_H;
        offsetX = (SCREEN_W - maze.gridW * TILE) / 2;
        offsetY = (SCREEN_H - maze.gridH * TILE) / 2;
    }

    /**
     * Returns the sprites that make up the static Level 3 scene, in paint
     * order: background first, then every tile, then the exit door on top.
     * The three tokens, the countdown timer and the chasing black hole are
     * intentionally NOT drawn yet; they are added once this layout is approved.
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

        // Exit door drawn on top of its floor tile (reused from Level 1).
        int[] ex = maze.getExit();
        sprites.add(new Tile(EXIT_IMG, offsetX + ex[1] * TILE, offsetY + ex[0] * TILE, TILE, 0));

        // Tokens drawn on top of everything, on their off-path side-branch cells.
        for (int[] cell : tokenCells) {
            sprites.add(new Token(TOKEN_IMG, offsetX + cell[1] * TILE, offsetY + cell[0] * TILE, TILE));
        }

        return sprites;
    }

    /**
     * Picks three token cells that sit OFF the solution route -- specifically on
     * the deep tips of the side-branch dead ends -- and spreads them across the
     * maze (one per horizontal third) so they appear sporadic rather than
     * clustered or handed to the player on the way to the exit. A candidate must
     * be at least OFF_PATH_MIN tiles from any path cell; dead-end tips (a single
     * open neighbour) are strongly preferred, with the farthest-from-path tip in
     * each region winning.
     */
    private List<int[]> chooseTokenCells() {
        List<int[]> path = maze.solve();
        List<int[]> chosen = new ArrayList<>();
        if (path.isEmpty()) {
            return chosen; // Defensive: should never happen in a connected maze.
        }

        // For every floor cell, the walking distance to the NEAREST cell on the
        // solution path (0 for path cells). Tokens must sit meaningfully off it.
        int[][] toPath = nearestPathDistance(path);

        // Split the maze into horizontal regions and take the best off-path dead
        // end in each, so the three tokens are spread sporadically.
        int[] regionLo = new int[TOKEN_COUNT];
        int[] regionHi = new int[TOKEN_COUNT];
        for (int i = 0; i < TOKEN_COUNT; i++) {
            regionLo[i] = i * maze.gridW / TOKEN_COUNT;
            regionHi[i] = (i + 1) * maze.gridW / TOKEN_COUNT;
        }

        for (int i = 0; i < TOKEN_COUNT; i++) {
            int[] best = null;
            int bestKey = Integer.MAX_VALUE;
            for (int r = 1; r < maze.gridH - 1; r++) {
                for (int c = regionLo[i]; c < regionHi[i]; c++) {
                    if (!maze.isFloor(r, c)) {
                        continue;
                    }
                    int off = toPath[r][c];
                    if (off < OFF_PATH_MIN) {
                        continue; // on / too close to the solution route
                    }
                    if (tooCloseToChosen(r, c, chosen)) {
                        continue; // keep tokens spread apart
                    }
                    // Prefer dead-end tips (1 open neighbour); among equal-quality
                    // cells reward the one farthest from the path.
                    int openNeighbors = countOpenNeighbors(r, c);
                    int deadEndBonus = (openNeighbors == 1) ? 0 : 60;
                    int key = deadEndBonus + (Integer.MAX_VALUE / 4 - off);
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
    // the closest cell on the given solution path (0 for path cells themselves).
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

    /**
     * Builds the chasing black hole and places it in the lower-left region of
     * the maze, as far from Kaneya's top-left start as possible so the player
     * gets a moment before the chase begins. The chosen cell is the floor tile
     * in the lower-left that is reachable from the start and has the greatest
     * BFS distance from it.
     */
    public BlackHole createBlackHole() {
        int[] s = maze.getStart();
        int[][] fromStart = maze.distancesFrom(s[0], s[1]);
        int bestR = s[0];
        int bestC = s[1];
        int bestD = -1;
        // Restrict candidates to the lower-left quadrant-ish region: rows in the
        // bottom half, columns in the left half.
        int rowCut = maze.gridH / 2;
        int colCut = maze.gridW / 2;
        for (int r = rowCut; r < maze.gridH - 1; r++) {
            for (int c = 1; c < colCut; c++) {
                if (maze.isFloor(r, c) && fromStart[r][c] > bestD) {
                    bestD = fromStart[r][c];
                    bestR = r;
                    bestC = c;
                }
            }
        }
        return new BlackHole(maze, TILE, offsetX, offsetY, bestR, bestC);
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
