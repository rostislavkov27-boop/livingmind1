package ru.livingmind.brain;

import java.util.*;

/** Материалы постройки выбираются один раз на весь дом, чтобы он не получался пёстрым. */
public final class Palette {
    private static final String[] WOOD = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry"};

    private final Map<Blueprint.Role, String> items = new EnumMap<>(Blueprint.Role.class);

    public String get(Blueprint.Role role) { return items.get(role); }
    public void set(Blueprint.Role role, String item) { items.put(role, item); }

    /** Каким предметом планировщика добывается материал; null — только из выданного. */
    public static String plannerId(String item) {
        if (item.endsWith("_planks")) return "planks";
        if (item.equals("cobblestone")) return "cobble";
        if (item.equals("cobblestone_stairs")) return "sstairs";
        for (String w : WOOD) if (item.equals(w + "_stairs")) return "wstairs";
        if (item.endsWith("_log")) return "log";
        return null;
    }

    /** Порода дерева, которой у него больше всего (досками считая бревно за четыре). */
    private static String wood(Map<String, Integer> have) {
        String best = "oak";
        int most = 0;
        for (String w : WOOD) {
            int n = have.getOrDefault(w + "_planks", 0) + 4 * have.getOrDefault(w + "_log", 0);
            if (n > most) { best = w; most = n; }
        }
        return best;
    }

    public static Palette choose(BuildSpec.Style style, String wish, Blueprint plan, Map<String, Integer> have) {
        String wood = wood(have);
        Palette p = new Palette();
        Map<String, Integer> left = new HashMap<>(have);
        boolean stone = wish.equals("stone") || style == BuildSpec.Style.COTTAGE;
        // Для каждой роли: выданное берётся, только если его хватит на всю роль, иначе то, что можно добыть
        pick(p, left, plan, Blueprint.Role.WALL, stone ? "cobblestone" : wood + "_planks", switch (style) {
            case COTTAGE -> new String[]{"stone_bricks", "mossy_stone_bricks", "stone", "bricks", "cobblestone"};
            case DESERT -> new String[]{"smooth_sandstone", "sandstone", "cut_sandstone"};
            case MODERN -> new String[]{"white_concrete", "quartz_block", "smooth_stone", "birch_planks"};
            case MEDIEVAL -> new String[]{"white_wool", "stripped_birch_log", "birch_planks", wood + "_planks"};
            default -> wish.equals("brick") ? new String[]{"bricks", "stone_bricks"}
                    : wish.equals("stone") ? new String[]{"stone_bricks", "stone", "cobblestone"}
                    : new String[]{wood + "_planks"};
        });
        pick(p, left, plan, Blueprint.Role.BASE, "cobblestone",
                new String[]{"stone_bricks", "cobblestone", "cobbled_deepslate", "bricks", "sandstone"});
        pick(p, left, plan, Blueprint.Role.FRAME, wood + "_log", new String[]{wood + "_log", "stripped_" + wood + "_log"});
        boolean stoneRoof = style == BuildSpec.Style.NORDIC || style == BuildSpec.Style.COTTAGE && wood.equals("oak");
        boolean sand = style == BuildSpec.Style.DESERT;
        pick(p, left, plan, Blueprint.Role.ROOF, stoneRoof ? "cobblestone_stairs" : wood + "_stairs",
                sand ? new String[]{"sandstone_stairs"} : new String[]{"dark_oak_stairs", "spruce_stairs", "brick_stairs", "stone_brick_stairs"});
        pick(p, left, plan, Blueprint.Role.ROOF_FILL, stoneRoof ? "cobblestone" : wood + "_planks",
                sand ? new String[]{"smooth_sandstone", "sandstone"} : new String[]{"dark_oak_planks", "spruce_planks"});
        pick(p, left, plan, Blueprint.Role.FLOOR, wood + "_planks",
                stone ? new String[]{"spruce_planks", "oak_planks"} : new String[]{wood + "_planks"});
        return p;
    }

    private static void pick(Palette p, Map<String, Integer> left, Blueprint plan, Blueprint.Role role, String fallback,
                             String[] wanted) {
        int need = (int) plan.count(role);
        String chosen = fallback;
        for (String item : wanted)
            if (need > 0 && left.getOrDefault(item, 0) >= need) { chosen = item; break; }
        left.merge(chosen, -need, Integer::sum);
        p.set(role, chosen);
    }

    public String encode() {
        StringJoiner s = new StringJoiner(";");
        items.forEach((role, item) -> s.add(role + "=" + item));
        return s.toString();
    }

    public static Palette decode(String text) {
        Palette p = new Palette();
        for (String pair : text.split(";")) {
            String[] kv = pair.split("=");
            if (kv.length == 2) p.set(Blueprint.Role.valueOf(kv[0]), kv[1]);
        }
        return p;
    }

    public String describe() {
        return "стены — " + name(get(Blueprint.Role.WALL)) + ", основание — " + name(get(Blueprint.Role.BASE))
                + ", крыша — " + name(get(Blueprint.Role.ROOF));
    }

    public static String name(String item) {
        if (item == null) return "?";
        String wood = "";
        for (String[] w : new String[][]{{"dark_oak", "тёмный дуб"}, {"oak", "дуб"}, {"spruce", "ель"}, {"birch", "берёза"},
                {"jungle", "тропическое дерево"}, {"acacia", "акация"}, {"mangrove", "мангр"}, {"cherry", "вишня"}})
            if (item.startsWith(w[0]) || item.startsWith("stripped_" + w[0])) { wood = w[1]; break; }
        if (!wood.isEmpty())
            return (item.endsWith("_planks") ? "доски" : item.endsWith("_stairs") ? "ступени" : "брёвна") + " (" + wood + ")";
        return switch (item) {
            case "cobblestone" -> "булыжник"; case "cobblestone_stairs" -> "булыжные ступени"; case "stone" -> "камень";
            case "stone_bricks" -> "каменные кирпичи"; case "bricks" -> "кирпич"; case "sandstone", "smooth_sandstone" -> "песчаник";
            default -> item.replace('_', ' ');
        };
    }
}
