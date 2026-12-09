package interface_adapter.map;

/** An immutable map display snapshot containing only tile IDs, dimensions and error text. */
public final class MapState {
    private final int[][] tileIds;
    private final int tileSize;
    private final String errorMessage;

    /** Creates the initial state, with no map and no loading error. */
    public MapState() {
        this(new int[0][0], 0, "");
    }

    /**
     * Copies a validated map snapshot, or an empty grid with tileSize 0 before the first load.
     * The error message is empty when there is no loading error.
     *
     * @param tileIds non-null, rectangular grid of terrain IDs, or an empty initial grid
     * @param tileSize positive tile width and height, or zero for the empty initial grid
     * @param errorMessage error text to display, or an empty string when there is no error
     */
    public MapState(int[][] tileIds, int tileSize, String errorMessage) {
        this.tileIds = copyGrid(tileIds);
        this.tileSize = tileSize;
        this.errorMessage = errorMessage;
    }

    /**
     * Reports whether this snapshot contains terrain.
     *
     * @return true when at least one tile row is present
     */
    public boolean hasMap() {
        return tileIds.length > 0;
    }

    /**
     * Returns a fresh copy so callers cannot change this snapshot.
     *
     * @return a copy of the terrain IDs, arranged as rows then columns
     */
    public int[][] getTileIds() {
        return copyGrid(tileIds);
    }

    /**
     * Returns a terrain ID at a valid, zero-based column and row.
     *
     * @param col zero-based column
     * @param row zero-based row
     * @return the terrain ID at that cell
     */
    public int getTileId(int col, int row) {
        return tileIds[row][col];
    }

    /**
     * Returns the number of tile columns in this snapshot.
     *
     * @return the grid width, or zero for the empty initial state
     */
    public int getColumnCount() {
        if (!hasMap()) {
            return 0;
        }
        return tileIds[0].length;
    }

    /**
     * Returns the number of tile rows.
     *
     * @return the grid height, or zero for the empty initial state
     */
    public int getRowCount() {
        return tileIds.length;
    }

    /**
     * Returns the tile size.
     *
     * @return the tile width and height in pixels, or zero for the empty initial state
     */
    public int getTileSize() {
        return tileSize;
    }

    /**
     * Returns the map width.
     *
     * @return the map width in pixels, or zero for the empty initial state
     */
    public int getWidthInPixels() {
        return getColumnCount() * tileSize;
    }

    /**
     * Returns the map height.
     *
     * @return the map height in pixels, or zero for the empty initial state
     */
    public int getHeightInPixels() {
        return getRowCount() * tileSize;
    }

    /**
     * Returns the loading error.
     *
     * @return the error text, or an empty string when there is no error
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    private int[][] copyGrid(int[][] source) {
        int[][] copy = new int[source.length][];
        for (int row = 0; row < source.length; row++) {
            copy[row] = source[row].clone();
        }
        return copy;
    }
}
