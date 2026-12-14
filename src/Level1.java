import java.util.ArrayList;
import java.util.List;

/**
 * Level1 class
 * Builds the "Purple Solar System" maze for Level 1 and emits the ordered list
 * of sprites that GamePanel should paint. The maze is generated (seeded, so it
 * is reproducible) as a perfect maze that is then opened up into a central
 * plaza the player must cut straight through. Kaneya starts top-left, the exit
 * is bottom-right, and three map-fragment tokens are placed on the shortest
 * start-to-exit path (one of them inside the plaza), so collecting all three is
 * always possible on the way to the exit. Distant corridors are darkened by
 * distance from the start to create the "not obvious where to go" shadowing.
 *
 * This class is only responsible for the static layout (task: maze layout).
 * Player movement, collision, guard patrol and the win/replay logic are added
 * in later tasks; the grid positions are exposed via getters for that purpose.
 *
 * @author Purdue CS
 * @version December 8, 2026
 */
class Level1 {

    // On-screen size of one maze tile in pixels.
    static final int TILE = 18;

    // Fixed play-field size (matches the 800x600 background art).
    static final int SCREEN_W = 800;
    static final int SCREEN_H = 600;

    // Logical maze size (odd grid is produced automatically from these).
    // 19x13 -> 39x27 tiles (702x486 px at 18px), a winding maze with a long
    // start-to-exit route but sized appropriately for a first level.
    private static final int CELLS_W = 19;
    private static final int CELLS_H = 13;

    // Asset paths: bare file names only (resolved against the run directory,
    // the project root). Never use a machine-specific absolute path.
    private static final String BG = "Level1_BG.png";
    private static final String WALL = "Level1_MazeTile.png";
    private static final String FLOOR = "Level1_FloorTile.png";
    private static final String EXIT_IMG = "Level1_Exit.png";
    private static final String TOKEN_IMG = "Level1_Token.png";

    // Fixed seed keeps the layout stable between runs while we build/verify it.
    // This particular seed was chosen because it maximizes the shortest
    // start-to-exit path (a long, winding route) for the 19x13 maze.
    private static final long SEED = 235557L;

    private final Maze maze;
    // Pixel offset used to center the maze grid inside the panel.
    private final int offsetX;
    private final int offsetY;
    private final List<int[]> tokenCells; // grid coords of the 3 tokens
    private final int panelW;
    private final int panelH;

    public Level1() {
        maze = new Maze(CELLS_W, CELLS_H, SEED);

        // Start at the top-left cell, exit at the bottom-right cell.
        maze.setStart(0, 0);
        maze.setExit(CELLS_W - 1, CELLS_H - 1);

        // Carve an open central plaza (in cell coordinates) that the route must
        // cut through; this also guarantees a wide middle room for a token.
        int ci0 = CELLS_W / 2 - 2;
        int cj0 = CELLS_H / 2 - 1;
        int ci1 = CELLS_W / 2 + 2;
        int cj1 = CELLS_H / 2 + 1;
        maze.carvePlaza(ci0, cj0, ci1, cj1);

        // Recompute distances AFTER the final layout (incl. plaza) is fixed.
        maze.computeDistances();

        // Place the 3 tokens on the shortest start->exit path: two flanking
        // positions plus one guaranteed inside the plaza.
        tokenCells = chooseTokenCells();

        // Center the maze inside the fixed 800x600 play-field.
        panelW = SCREEN_W;
        panelH = SCREEN_H;
        offsetX = (SCREEN_W - maze.gridW * TILE) / 2;
        offsetY = (SCREEN_H - maze.gridH * TILE) / 2;
    }

    // Picks three token grid coordinates along the solution path.
    private List<int[]> chooseTokenCells() {
        List<int[]> path = maze.solve();
        List<int[]> chosen = new ArrayList<>();
        if (path.size() < 5) {
            // Degenerate guard; use whatever nodes exist.
            return path;
        }
        // One at ~35% along the path.
        chosen.add(path.get((int) (path.size() * 0.35)).clone());

        // One at the middle-top of the plaza: grid row = plazaTop, col = plazaMidCol.
        // This places the token in the "3 blocks surrounded by walls" area at
        // the top-center of the central square, as specified.
        int[] pb = maze.getPlazaBounds(); // {r0, c0, r1, c1}
        int plazaTopRow = pb[0];           // topmost grid row of the plaza
        int plazaMidCol = (pb[1] + pb[3]) / 2; // middle grid column
        // Token sits at the top-center of the plaza, nudge up 1 & left 1 tile.
        chosen.add(new int[]{plazaTopRow - 1, plazaMidCol - 1});

        // One at ~78% along the path.
        int[] late = path.get((int) (path.size() * 0.78)).clone();
        // Avoid duplicating an earlier pick.
        for (int[] c : chosen) {
            if (c[0] == late[0] && c[1] == late[1]) {
                late = path.get(path.size() - 3).clone();
                break;
            }
        }
        chosen.add(late);
        return chosen;
    }

    /**
     * Returns the sprites that make up the static Level 1 scene, in paint order:
     * background first, then every tile (with distance-based shadow), then the
     * exit marker and the three tokens on top.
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

        // Exit tile drawn on top of its floor.
        int[] ex = maze.getExit();
        sprites.add(new Tile(EXIT_IMG, offsetX + ex[1] * TILE, offsetY + ex[0] * TILE, TILE, 0));

        // Tokens on top of everything.
        for (int[] cell : tokenCells) {
            sprites.add(new Token(TOKEN_IMG, offsetX + cell[1] * TILE, offsetY + cell[0] * TILE, TILE));
        }

        return sprites;
    }

    // --- Accessors for later tasks (player, collision, guard, HUD) ---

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
     * Builds the guard asteroid that patrols the row of floor tiles directly
     * below the plaza token (the "3 blocks surrounded by walls" area). It
     * sweeps back and forth across the full width of the central plaza.
     */
    public Asteroid createAsteroid() {
        int[] pb = maze.getPlazaBounds(); // {r0, c0, r1, c1}
        int patrolRow   = pb[0];          // row just below the token (moved up 1)
        int colLeft     = pb[1];          // left edge of plaza
        int colRight    = pb[3];          // right edge of plaza
        return new Asteroid(TILE, offsetX, offsetY,
                            patrolRow, colLeft, colRight);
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

    public List<int[]> getTokenCells() {
        List<int[]> copy = new ArrayList<>();
        for (int[] t : tokenCells) {
            copy.add(t.clone());
        }
        return copy;
    }

    public int getPanelWidth() {
        return panelW;
    }

    public int getPanelHeight() {
        return panelH;
    }
}
