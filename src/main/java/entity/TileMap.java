package entity;

/** An immutable rectangular grid of TileType implementations with tile and pixel lookups. */
public final class TileMap {
    /**
     * How close, as a fraction of a line's length, two boundary crossings must be to count as
     * the same point: a tile corner. Rounding can separate crossings that are really equal.
     */
    private static final double CORNER_TOLERANCE = 1e-9;

    private final TileType[][] tiles;
    private final int tileSize;

    /**
     * Copies a terrain grid so that changes to the supplied arrays cannot change this map.
     * Terrain objects are shared and must obey TileType's immutability contract.
     *
     * @param tiles terrain arranged as rows, then columns
     * @param tileSize width and height of each square tile in pixels
     * @throws IllegalArgumentException if tileSize is not positive, the grid is null, empty,
     *                                  uneven or contains nulls, or pixel dimensions exceed an int
     */
    public TileMap(TileType[][] tiles, int tileSize) {
        if (tileSize <= 0) {
            throw new IllegalArgumentException("Tile size must be positive.");
        }
        if (tiles == null || tiles.length == 0) {
            throw new IllegalArgumentException("A tile map must contain at least one row.");
        }
        if (tiles[0] == null || tiles[0].length == 0) {
            throw new IllegalArgumentException("A tile map must contain at least one column.");
        }

        int columns = tiles[0].length;
        if ((long) columns * tileSize > Integer.MAX_VALUE
                || (long) tiles.length * tileSize > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Map pixel dimensions exceed the supported range.");
        }

        this.tileSize = tileSize;
        this.tiles = new TileType[tiles.length][columns];
        for (int row = 0; row < tiles.length; row++) {
            if (tiles[row] == null || tiles[row].length != columns) {
                throw new IllegalArgumentException(
                        "Row " + row + " must contain " + columns + " tiles.");
            }
            for (int col = 0; col < columns; col++) {
                if (tiles[row][col] == null) {
                    throw new IllegalArgumentException(
                            "Tile at column " + col + ", row " + row + " is null.");
                }
                this.tiles[row][col] = tiles[row][col];
            }
        }
    }

    /** Returns the number of columns in the grid. */
    public int getColumnCount() {
        return tiles[0].length;
    }

    /** Returns the number of rows in the grid. */
    public int getRowCount() {
        return tiles.length;
    }

    /** Returns the width and height of a tile in pixels. */
    public int getTileSize() {
        return tileSize;
    }

    /** Returns the map width in pixels. */
    public int getWidthInPixels() {
        return getColumnCount() * tileSize;
    }

    /** Returns the map height in pixels. */
    public int getHeightInPixels() {
        return getRowCount() * tileSize;
    }

    /**
     * Gets a tile using zero-based column and row indices.
     *
     * @param col column index, increasing to the right
     * @param row row index, increasing downward
     * @return the terrain at that grid position
     * @throws IndexOutOfBoundsException if either index is outside the grid
     */
    public TileType getTile(int col, int row) {
        if (col < 0 || col >= getColumnCount() || row < 0 || row >= getRowCount()) {
            throw new IndexOutOfBoundsException(
                    "Tile coordinates out of bounds: (" + col + ", " + row + ")");
        }
        return tiles[row][col];
    }

    /**
     * Finds the tile containing a pixel position measured from the map's top-left corner.
     * A tile includes its top and left edges, but excludes its bottom and right edges.
     *
     * @param x horizontal position in pixels
     * @param y vertical position in pixels
     * @return the terrain containing the position
     * @throws IndexOutOfBoundsException if the position is outside the map or is not finite
     */
    public TileType tileAtPixel(double x, double y) {
        if (!containsPixel(x, y)) {
            throw new IndexOutOfBoundsException(
                    "Pixel coordinates out of bounds: (" + x + ", " + y + ")");
        }
        return getTile((int) (x / tileSize), (int) (y / tileSize));
    }

    /**
     * Checks terrain walkability at a pixel position; this does not move any entity.
     *
     * @param x horizontal position in pixels
     * @param y vertical position in pixels
     * @return the terrain's walking rule, or false for positions outside the map
     *         and non-finite coordinates
     */
    public boolean isWalkable(double x, double y) {
        return containsPixel(x, y) && tileAtPixel(x, y).isWalkable();
    }

    /**
     * Checks whether a straight line between two pixel positions crosses only walkable tiles,
     * the terrain mobs and the player can stand on. Walls and water block the line; the
     * positions themselves are checked too.
     *
     * <p>Every tile the line passes through is checked, tile by tile from the start. Where the
     * line passes exactly through a tile corner, both tiles beside that corner must be
     * walkable, so a line never slips diagonally between two touching walls. This is a query
     * only; it does not move any entity.
     *
     * @param fromX horizontal start position in pixels
     * @param fromY vertical start position in pixels
     * @param toX   horizontal end position in pixels
     * @param toY   vertical end position in pixels
     * @return true if every tile on the line is walkable; false if any is not, or if either
     *         position is outside the map or not finite
     */
    public boolean isLineWalkable(double fromX, double fromY, double toX, double toY) {
        if (!isWalkable(fromX, fromY) || !isWalkable(toX, toY)) {
            return false;
        }
        int column = (int) (fromX / tileSize);
        int row = (int) (fromY / tileSize);
        final int endColumn = (int) (toX / tileSize);
        final int endRow = (int) (toY / tileSize);
        final int columnStep = stepToward(column, endColumn);
        final int rowStep = stepToward(row, endRow);

        // How far along the line (0 at the start, 1 at the end) the next column and row
        // boundaries are crossed, and how much further each later boundary is.
        double nextColumnCrossing = firstCrossing(fromX, toX, column, columnStep);
        double nextRowCrossing = firstCrossing(fromY, toY, row, rowStep);
        final double columnGap = crossingGap(fromX, toX);
        final double rowGap = crossingGap(fromY, toY);

        while (column != endColumn || row != endRow) {
            // Once one axis has reached its end tile, only the other one may still change.
            boolean crossesColumn;
            boolean crossesRow;
            if (column == endColumn) {
                crossesColumn = false;
                crossesRow = true;
            } else if (row == endRow) {
                crossesColumn = true;
                crossesRow = false;
            } else if (Math.abs(nextColumnCrossing - nextRowCrossing) <= CORNER_TOLERANCE) {
                // Both boundaries are crossed at once: the line passes through a corner.
                crossesColumn = true;
                crossesRow = true;
            } else {
                crossesColumn = nextColumnCrossing < nextRowCrossing;
                crossesRow = !crossesColumn;
            }

            if (crossesColumn && crossesRow
                    && (!getTile(column + columnStep, row).isWalkable()
                    || !getTile(column, row + rowStep).isWalkable())) {
                return false;
            }
            if (crossesColumn) {
                column += columnStep;
                nextColumnCrossing += columnGap;
            }
            if (crossesRow) {
                row += rowStep;
                nextRowCrossing += rowGap;
            }
            if (!getTile(column, row).isWalkable()) {
                return false;
            }
        }
        return true;
    }

    private static int stepToward(int index, int endIndex) {
        if (endIndex > index) {
            return 1;
        }
        if (endIndex < index) {
            return -1;
        }
        return 0;
    }

    /** Returns the line fraction at which it first leaves its starting tile along one axis. */
    private double firstCrossing(double from, double to, int index, int step) {
        if (step > 0) {
            return ((index + 1.0) * tileSize - from) / (to - from);
        }
        if (step < 0) {
            return (index * (double) tileSize - from) / (to - from);
        }
        return Double.POSITIVE_INFINITY;
    }

    /** Returns the line fraction between two tile boundaries along one axis. */
    private double crossingGap(double from, double to) {
        if (from == to) {
            return Double.POSITIVE_INFINITY;
        }
        return tileSize / Math.abs(to - from);
    }

    private boolean containsPixel(double x, double y) {
        return x >= 0 && x < getWidthInPixels() && y >= 0 && y < getHeightInPixels();
    }
}
