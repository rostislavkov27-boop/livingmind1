package ru.livingmind.brain;

/*
 * Выбор видимой грани блока перенесён на Java из mineflayer (lib/plugins/digging.js, режим 'raycast'),
 * (c) PrismarineJS contributors, лицензия MIT — см. CREDITS.md. Обход клеток луча — алгоритм Amanatides–Woo.
 */
public final class Sight {
    public interface Solid { boolean blocksSight(int x, int y, int z); }

    /** visible — по блоку можно ударить; obstacle — что мешает (null, если просто далеко). */
    public record Result(boolean visible, PathFinder.Pos obstacle) {}

    public static Result look(Solid world, double ex, double ey, double ez, PathFinder.Pos target, double reach) {
        double[] eye = {ex, ey, ez};
        double[] center = {target.x() + 0.5, target.y() + 0.5, target.z() + 0.5};
        PathFinder.Pos obstacle = null;
        double nearest = Double.MAX_VALUE;
        boolean anyFace = false;
        for (int axis = 0; axis < 3; axis++) {
            double delta = eye[axis] - center[axis];
            if (Math.abs(delta) <= 0.5) continue; // эту пару граней отсюда не видно
            anyFace = true;
            double[] point = center.clone();
            point[axis] += Math.signum(delta) * 0.49;
            double distance = Math.sqrt(sq(point[0] - ex) + sq(point[1] - ey) + sq(point[2] - ez));
            if (distance > reach) continue;
            PathFinder.Pos hit = firstHit(world, eye, point, target);
            if (hit == null) return new Result(true, null);
            if (distance < nearest) {
                nearest = distance;
                obstacle = hit;
            }
        }
        if (!anyFace) return new Result(true, null); // глаза внутри блока
        return new Result(false, obstacle);
    }

    private static double sq(double v) { return v * v; }

    /** Первый непрозрачный блок на отрезке до точки, не считая самой цели. */
    private static PathFinder.Pos firstHit(Solid world, double[] from, double[] to, PathFinder.Pos target) {
        int[] cell = new int[3], step = new int[3];
        double[] next = new double[3], delta = new double[3];
        for (int i = 0; i < 3; i++) {
            double d = to[i] - from[i];
            cell[i] = (int) Math.floor(from[i]);
            step[i] = d > 0 ? 1 : -1;
            delta[i] = d == 0 ? Double.MAX_VALUE : Math.abs(1 / d);
            next[i] = d == 0 ? Double.MAX_VALUE : (d > 0 ? cell[i] + 1 - from[i] : from[i] - cell[i]) * delta[i];
        }
        for (int guard = 0; guard < 64; guard++) {
            if (cell[0] == target.x() && cell[1] == target.y() && cell[2] == target.z()) return null;
            int axis = next[0] < next[1] ? (next[0] < next[2] ? 0 : 2) : (next[1] < next[2] ? 1 : 2);
            if (next[axis] > 1) return null;
            cell[axis] += step[axis];
            next[axis] += delta[axis];
            if (!(cell[0] == target.x() && cell[1] == target.y() && cell[2] == target.z())
                    && world.blocksSight(cell[0], cell[1], cell[2]))
                return new PathFinder.Pos(cell[0], cell[1], cell[2]);
        }
        return null;
    }
}
