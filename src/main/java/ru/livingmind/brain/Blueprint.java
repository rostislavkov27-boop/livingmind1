package ru.livingmind.brain;

import java.util.*;

/**
 * Проект постройки: каменное основание, стены с угловыми столбами, симметричные окна, крыша из ступеней
 * со свесом и обставленная комната. Фасад смотрит на сторону z=0.
 */
public final class Blueprint {
    /** Порядок значений = порядок строительства. */
    public enum Role {
        FLOOR, BASE, FRAME, WALL, ROOF, ROOF_FILL, DOOR, WINDOW, BED, CHEST, TABLE, FURNACE, TORCH;
        public boolean structural() { return ordinal() <= ROOF_FILL.ordinal(); }
        public boolean optional() { return this == FLOOR || this == BED || this == TABLE || this == FURNACE || this == TORCH; }
    }

    /** face — куда поднимается ступенька: N, S, W, E; пусто для остальных блоков. */
    public record Part(int x, int y, int z, Role role, String face) {}

    public final int width, depth, height;
    public final List<Part> parts = new ArrayList<>();
    private final Set<String> used = new HashSet<>();

    private void add(int x, int y, int z, Role role) { add(x, y, z, role, ""); }

    private void add(int x, int y, int z, Role role, String face) {
        if (used.add(x + ":" + y + ":" + z)) parts.add(new Part(x, y, z, role, face));
    }

    public Blueprint(BuildSpec s) {
        width = s.width() | 1; // нечётные стороны: дверь ровно посередине, всё симметрично
        depth = s.depth() | 1;
        height = s.height();
        int cx = width / 2, cz = depth / 2;
        boolean modern = s.style() == BuildSpec.Style.MODERN;
        boolean posts = s.style() == BuildSpec.Style.MEDIEVAL || s.style() == BuildSpec.Style.NORDIC;
        for (int x = 1; x < width - 1; x++)
            for (int z = 1; z < depth - 1; z++) add(x, -1, z, Role.FLOOR);
        add(cx, 0, 0, Role.DOOR);
        used.add(cx + ":1:0"); // верхняя половина двери
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                for (int z = 0; z < depth; z++) {
                    boolean onX = x == 0 || x == width - 1, onZ = z == 0 || z == depth - 1;
                    if (!onX && !onZ) continue;
                    int off = Math.abs((onZ ? x - cx : z - cz)); // расстояние от середины стены
                    int half = onZ ? cx : cz;
                    if (onX && onZ || posts && off > 0 && off % 4 == 0 && off < half && !(z == 0 && off < 2)) {
                        add(x, y, z, y == 0 && !(onX && onZ) ? Role.BASE : Role.FRAME);
                        continue;
                    }
                    boolean row = y == 1 || height >= 5 && y == 3 || (modern || s.bigWindows()) && y == 2 && height > 3;
                    boolean column = off < half - 0 && off > 0 && (s.bigWindows() || modern ? true : off % 2 == 0);
                    if (half <= 2) column = off == 0 || s.bigWindows() && off == 1;
                    if (z == 0 && off < 2) column = false; // по бокам от двери глухая стена
                    add(x, y, z, y == 0 ? Role.BASE : row && column ? Role.WINDOW : Role.WALL);
                }
        roof(s);
        furnish(s);
        // Строим по слоям и по кругу, а не в случайном порядке
        parts.sort(Comparator.<Part>comparingInt(p -> p.role().ordinal() <= Role.WALL.ordinal() && p.role() != Role.FLOOR ? 1 : p.role().ordinal() == 0 ? 0 : p.role().ordinal())
                .thenComparingInt(Part::y)
                .thenComparingDouble(p -> Math.atan2(p.z() - (depth - 1) / 2.0, p.x() - (width - 1) / 2.0)));
    }

    private void roof(BuildSpec s) {
        int top = height;
        if (s.roof() == BuildSpec.Roof.FLAT) {
            for (int x = 0; x < width; x++)
                for (int z = 0; z < depth; z++) add(x, top, z, Role.ROOF_FILL);
            for (int x = 0; x < width; x++)
                for (int z = 0; z < depth; z++) {
                    boolean edge = x == 0 || z == 0 || x == width - 1 || z == depth - 1;
                    if (edge && (!s.tower() || (x + z) % 2 == 0)) add(x, top + 1, z, Role.BASE);
                }
            return;
        }
        boolean pyramid = s.roof() == BuildSpec.Roof.PYRAMID;
        // свес на один блок за стены
        int x0 = -1, x1 = width, z0 = -1, z1 = depth;
        for (int y = top; z0 <= z1 && (!pyramid || x0 <= x1); y++, z0++, z1--) {
            if (z0 == z1 || pyramid && x0 == x1) { // конёк
                for (int x = x0; x <= x1; x++)
                    for (int z = z0; z <= z1; z++) add(x, y, z, Role.ROOF_FILL);
                break;
            }
            for (int x = x0; x <= x1; x++) {
                add(x, y, z0, Role.ROOF, "S");
                add(x, y, z1, Role.ROOF, "N");
            }
            if (pyramid) {
                for (int z = z0 + 1; z < z1; z++) {
                    add(x0, y, z, Role.ROOF, "E");
                    add(x1, y, z, Role.ROOF, "W");
                }
                x0++;
                x1--;
            } else {
                // треугольные фронтоны с маленьким окошком посередине
                for (int z = z0 + 1; z < z1; z++) {
                    Role role = y == top + 1 && z == depth / 2 ? Role.WINDOW : Role.WALL;
                    add(0, y, z, role);
                    add(width - 1, y, z, role);
                }
            }
        }
    }

    private void furnish(BuildSpec s) {
        int back = depth - 2;
        if (!s.tower() && depth >= 5 && width >= 5) add(1, 0, back - 1, Role.BED, "S"); // изголовье у задней стены
        add(width - 2, 0, back, Role.CHEST);
        add(width - 2, 0, back - 1, Role.TABLE);
        add(width - 2, 0, back - 2 > 0 ? back - 2 : back, Role.FURNACE);
        add(1, 0, 1, Role.TORCH);
        add(width - 2, 0, 1, Role.TORCH);
        add(width / 2 - 1, 0, -1, Role.TORCH); // пара огней у входа
        add(width / 2 + 1, 0, -1, Role.TORCH);
    }

    public long count(Role role) { return parts.stream().filter(p -> p.role() == role).count(); }

    /** Всего блоков корпуса. */
    public int blocks() { return (int) parts.stream().filter(p -> p.role().structural() && !p.role().optional()).count(); }
}
