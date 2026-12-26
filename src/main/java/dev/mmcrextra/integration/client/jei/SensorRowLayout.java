package dev.mmcrextra.integration.client.jei;

/** Geometry shared by rendering and hit-testing for the five sensor families. */
public final class SensorRowLayout {
    public static final int COLUMNS = 4, ROW_HEIGHT = 10;

    private SensorRowLayout() {}

    public static int rows(int count) { return (count + COLUMNS - 1) / COLUMNS; }
    public static int height(int count) { return rows(count) * ROW_HEIGHT; }

    public static Cell cell(int index, int left, int top, int width) {
        return cell(index, index / COLUMNS * COLUMNS + COLUMNS, left, top, width);
    }

    public static Cell cell(int index, int count, int left, int top, int width) {
        if (index < 0 || index >= count) throw new IndexOutOfBoundsException(index);
        int row = index / COLUMNS;
        int columns = Math.min(count - row * COLUMNS, COLUMNS);
        int col = index % COLUMNS;
        int x = left + width * col / columns;
        int right = left + width * (col + 1) / columns;
        return new Cell(x, top + row * ROW_HEIGHT, right - x, ROW_HEIGHT);
    }

    public record Cell(int x, int y, int width, int height) {
        public boolean contains(double px, double py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }
}
