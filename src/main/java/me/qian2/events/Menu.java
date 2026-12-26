package me.qian2.events;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** 測試箱子裡的內容：每種事件，點了就在附近發生。 */
final class Menu {
    /** 挑過的圖示。新加的事件不用寫在這裡，會自己從造型裡挑；想指定就在事件裡寫 icon。 */
    private static final Map<String, String> ICONS = Chest.table("""
            new_year=firework_rocket lantern_festival=lantern sleigh=red_wool winter_smoke=campfire
            wind_forest=oak_leaves wind_plains=short_grass wind_petals=pink_petals wind_sea=nautilus_shell sandstorm=sand snowstorm=snow_block aurora=amethyst_cluster glowing_sea=glow_ink_sac sun_motes=glowstone_dust
            diamond_dust=diamond forest_fog=cobweb sunshower=sunflower far_thunder=lightning_rod
            lamp_walker=torch moving_house=chest shepherd=wheat llama_man=lead postman=paper woodcutter=oak_log fisher_home=fishing_rod ladder_men=ladder children=cookie ducks=lily_pad fox_road=sweet_berries kite_child=string
            band=jukebox king=golden_helmet scarecrow_home=hay_block snowman_walk=carved_pumpkin snail=turtle_scute door_man=oak_door chair_owner=oak_stairs door_seeker=birch_door
            meteors=fire_charge whale=light_blue_concrete cranes=feather rays=phantom_membrane turtle=turtle_egg dragon=dragon_head airship=oak_boat balloons=orange_wool sky_lanterns=candle rain_fish=tropical_fish
            jellyfish=pink_stained_glass geese=arrow lost_kite=red_banner flying_things=red_bed
            sparrows=wheat_seeds bluebirds=blue_wool crows=black_wool gulls=white_wool heron=bone duck_pond=lily_of_the_valley owl=clock squirrel=spruce_sapling hedgehog=sweet_berries mice=beetroot_seeds crabs=red_sand
            tiny_frogs=slime_ball butterflies=azure_bluet dragonflies=blue_orchid moths=soul_lantern fireflies=glow_berries
            piano=note_block flute=bamboo music_box=music_disc_cat bells=bell woodcutting=iron_axe smithy=anvil dogs=bone rooster=egg campfire_laughs=campfire woodpecker=birch_log crickets=grass_block wolves=rabbit_hide
            sneeze=snowball knock=dark_oak_door cave_drip=pointed_dripstone cave_pebbles=cobblestone cave_miner=iron_pickaxe cave_cart=minecart cave_song=music_disc_11
            meteorite=magma_block fallen_crane=map chair_landed=spruce_stairs lost_shoe=leather_boots picnic_left=cake warm_fire=charcoal washing_line=white_carpet fishing_spot=bucket wrong_signs=oak_sign
            snowman_still=snowball lone_door=spruce_door
            gust=dead_bush washing_away=leather_chestplate washing_chase=leather_leggings rainbow=yellow_stained_glass drip_after=water_bucket frog_chorus=ochre_froglight mist=white_stained_glass ghost_ship=pale_oak_boat
            snow_swirl=snow dust_devil=sandstone mirage=glass chimney_smoke=brick petals=cherry_leaves autumn=leaf_litter
            lava_serpent=lava_bucket lava_ferry=warped_fungus_on_a_stick ash_walkers=soul_lantern gold_sneak=raw_gold_block shroom_family=crimson_fungus burnt_camp=soul_campfire giant_ribs=bone_block ice_stand=packed_ice
            cinder_birds=gunpowder ember_moths=shroomlight basalt_crabs=polished_basalt lava_fish=magma_cream bone_drum=crimson_stem bone_horn=goat_horn ash_fall=light_gray_concrete_powder hot_wind=blaze_powder soul_drift=soul_sand spore_night=warped_fungus
            void_ship=purpur_stairs void_angler=end_stone light_fish=pearlescent_froglight surveyor=spyglass chorus_walkers=chorus_flower luggage=bundle stone_mites=end_stone_bricks chorus_moths=chorus_fruit float_stones=popped_chorus_fruit
            stargazer=music_disc_stal wind_chime=amethyst_shard star_dust=end_rod void_wind=ender_pearl veil=purple_stained_glass
            """);

    private final EventsPlugin plugin;
    private final Chest.Owner owner;

    Menu(EventsPlugin plugin) {
        this.plugin = plugin;
        owner = new Chest.Owner(plugin, "event.admin", Text::say);
    }

    void open(Player p) {
        List<Chest.Slot> l = new ArrayList<>();
        l.add(Chest.act(owner, () -> Chest.icon(Material.ENDER_EYE, Text.say("menu-random")), () -> plugin.come(p, new String[]{"come"}), null));
        for (String size : EventsPlugin.SIZES) {
            List<Kind> all = plugin.library.kinds.values().stream().filter(k -> k.size.equals(size)).toList();
            if (all.isEmpty()) continue;
            Material m = face(size);
            String name = Text.say("size-" + size);
            l.add(Chest.door(owner, () -> Chest.icon(m, name, Text.say("menu-count", all.size())), x -> list(x, name, new ArrayList<>(all.stream().map(k -> kind(x, k)).toList()), how(), this::open)));
        }
        list(p, "", l, List.of(Text.say("menu-pick"), Text.say("menu-search")), null);
    }

    void search(Player p, String what) {
        String w = what.toLowerCase(Locale.ROOT);
        List<Chest.Slot> l = new ArrayList<>();
        for (Kind k : plugin.library.kinds.values()) if (k.id.contains(w) || Text.pick(k.name).toLowerCase(Locale.ROOT).contains(w)) l.add(kind(p, k));
        if (l.isEmpty()) Text.send(p, "menu-none", what);
        else list(p, what, l, how(), this::open);
    }

    private static List<String> how() { return List.of(Text.say("menu-left"), Text.say("menu-right")); }

    private void list(Player p, String name, List<Chest.Slot> l, List<String> how, Consumer<Player> back) {
        Chest.open(owner, p, Text.say("menu-title") + (name.isEmpty() ? "" : " - " + name), l, how, back);
    }

    private static Material face(String size) {
        return switch (size) {
            case "big" -> Material.FIREWORK_ROCKET;
            case "road" -> Material.LEATHER_BOOTS;
            case "small" -> Material.FEATHER;
            case "sound" -> Material.NOTE_BLOCK;
            case "weather" -> Material.WATER_BUCKET;
            default -> Material.STRING;
        };
    }

    /** 事件自己寫的，再來是挑過的，再來是造型裡最大的那塊方塊，都沒有就跟分類一樣。 */
    private Material face(Kind k) {
        if (k.icon != null && k.icon.isItem()) return k.icon;
        String most = null;
        if (!ICONS.containsKey(k.id)) {
            List<String> units = k.pick(k.variants().isEmpty() ? null : k.variants().iterator().next(), plugin.rng).list("units");
            Model m = units.isEmpty() ? null : plugin.library.models.get(units.get(0).trim().split("\\s+")[0]);
            double size = 0;
            if (m != null) for (Model.Piece x : m.pieces) {
                double v = (double) x.size().x * x.size().y * x.size().z;
                if (v <= size) continue;
                size = v;
                most = x.block().startsWith("$") ? m.colors.get(x.block().substring(1)).get(0) : x.block();
            }
        }
        return Chest.material(face(k.size), ICONS.get(k.id), most);
    }

    private ItemStack look(Kind k, String name, String... lore) {
        ItemStack i = Chest.icon(face(k), (k.absurd ? "§d" : "") + name, lore);
        if (k.absurd) {
            ItemMeta m = i.getItemMeta();
            m.setEnchantmentGlintOverride(true);
            i.setItemMeta(m);
        }
        return i;
    }

    /** 左鍵馬上發生，有好幾種變化的可以右鍵挑。 */
    private Chest.Slot kind(Player p, Kind k) {
        List<String> all = List.copyOf(k.variants());
        return Chest.act(owner, () -> look(k, Text.pick(k.name), k.absurd ? Text.say("menu-absurd") : "", k.needs("nether") ? Text.say("menu-nether") : k.needs("end") ? Text.say("menu-end") : "", all.size() > 1 ? Text.say("menu-variants", all.size()) : "", "§8" + k.id), () -> plugin.come(p, new String[]{"come", k.id}),
                all.size() < 2 ? null : x -> {
                    List<Chest.Slot> l = new ArrayList<>();
                    for (String v : all) l.add(Chest.act(owner, () -> look(k, v, "§8" + k.id + " " + v), () -> plugin.come(x, new String[]{"come", k.id, v}), null));
                    list(x, Text.pick(k.name), l, List.of(Text.say("menu-left")), this::open);
                });
    }
}
