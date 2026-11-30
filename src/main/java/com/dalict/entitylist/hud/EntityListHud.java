package com.dalict.entitylist.hud;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.hud.*;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.entity.EntityUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class EntityListHud extends HudElement {
    public static final HudElementInfo<EntityListHud> INFO = new HudElementInfo<>(
        Hud.GROUP,
        "entity-list",
        "Displays dropped items with total counts, players with health and distance, and loaded entities grouped by type.",
        EntityListHud::new
    );

    private static final Color HEALTH_HIGH = new Color(60, 255, 60);
    private static final Color HEALTH_MEDIUM = new Color(255, 215, 0);
    private static final Color HEALTH_LOW = new Color(255, 60, 60);

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgPlayers = settings.createGroup("Players");
    private final SettingGroup sgItems = settings.createGroup("Items");
    private final SettingGroup sgEntities = settings.createGroup("Entities");
    private final SettingGroup sgScale = settings.createGroup("Scale");
    private final SettingGroup sgBackground = settings.createGroup("Background");

    // General

    private final Setting<Boolean> showPlayers = sgGeneral.add(new BoolSetting.Builder()
        .name("show-players")
        .description("Displays other players with health and distance.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showItems = sgGeneral.add(new BoolSetting.Builder()
        .name("show-items")
        .description("Displays dropped items grouped by item with total counts.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showEntities = sgGeneral.add(new BoolSetting.Builder()
        .name("show-entities")
        .description("Displays loaded entities grouped by type.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> highlightNew = sgGeneral.add(new BoolSetting.Builder()
        .name("highlight-new")
        .description("Highlights item and entity lines that just appeared.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> highlightColor = sgGeneral.add(new ColorSetting.Builder()
        .name("highlight-color")
        .description("Color used for newly appeared lines.")
        .visible(highlightNew::get)
        .defaultValue(new SettingColor(255, 255, 0))
        .build()
    );

    private final Setting<Boolean> shadow = sgGeneral.add(new BoolSetting.Builder()
        .name("shadow")
        .description("Renders shadow behind text.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> primaryColor = sgGeneral.add(new ColorSetting.Builder()
        .name("primary-color")
        .description("Color of player and entity names.")
        .defaultValue(new SettingColor())
        .build()
    );

    private final Setting<SettingColor> secondaryColor = sgGeneral.add(new ColorSetting.Builder()
        .name("secondary-color")
        .description("Color of counts and distances.")
        .defaultValue(new SettingColor(175, 175, 175))
        .build()
    );

    private final Setting<Alignment> alignment = sgGeneral.add(new EnumSetting.Builder<Alignment>()
        .name("alignment")
        .description("Horizontal alignment.")
        .defaultValue(Alignment.Auto)
        .build()
    );

    private final Setting<Integer> border = sgGeneral.add(new IntSetting.Builder()
        .name("border")
        .description("How much space to add around the element.")
        .defaultValue(0)
        .build()
    );

    // Players

    private final Setting<Boolean> showHealth = sgPlayers.add(new BoolSetting.Builder()
        .name("health")
        .description("Shows player health.")
        .defaultValue(true)
        .visible(showPlayers::get)
        .build()
    );

    private final Setting<Boolean> showDistance = sgPlayers.add(new BoolSetting.Builder()
        .name("distance")
        .description("Shows distance to the player.")
        .defaultValue(true)
        .visible(showPlayers::get)
        .build()
    );

    private final Setting<Integer> maxPlayers = sgPlayers.add(new IntSetting.Builder()
        .name("max-players")
        .description("The max number of players to show.")
        .defaultValue(10)
        .min(1)
        .sliderRange(1, 30)
        .visible(showPlayers::get)
        .build()
    );

    // Items

    private final Setting<FilterMode> itemFilterMode = sgItems.add(new EnumSetting.Builder<FilterMode>()
        .name("item-filter-mode")
        .description("Blacklist hides selected items, whitelist shows only selected items.")
        .defaultValue(FilterMode.Blacklist)
        .visible(showItems::get)
        .build()
    );

    private final Setting<List<Item>> items = sgItems.add(new ItemListSetting.Builder()
        .name("items")
        .description("Dropped items to hide (blacklist) or show (whitelist).")
        .visible(showItems::get)
        .build()
    );

    private final Setting<SortMode> itemSort = sgItems.add(new EnumSetting.Builder<SortMode>()
        .name("item-sort")
        .description("How item lines are sorted.")
        .defaultValue(SortMode.Count)
        .visible(showItems::get)
        .build()
    );

    private final Setting<Boolean> itemDistance = sgItems.add(new BoolSetting.Builder()
        .name("item-distance")
        .description("Shows distance to the nearest dropped item of each type.")
        .defaultValue(false)
        .visible(showItems::get)
        .build()
    );

    private final Setting<Integer> maxItems = sgItems.add(new IntSetting.Builder()
        .name("max-items")
        .description("The max number of regular item lines. Newly appeared types can temporarily add more lines.")
        .defaultValue(15)
        .min(1)
        .sliderRange(1, 50)
        .visible(showItems::get)
        .build()
    );

    // Entities

    private final Setting<FilterMode> filterMode = sgEntities.add(new EnumSetting.Builder<FilterMode>()
        .name("filter-mode")
        .description("Blacklist hides selected types, whitelist shows only selected types.")
        .defaultValue(FilterMode.Blacklist)
        .visible(showEntities::get)
        .build()
    );

    private final Setting<Set<EntityType<?>>> entityTypes = sgEntities.add(new EntityTypeListSetting.Builder()
        .name("entities")
        .description("Entity types to hide (blacklist) or show (whitelist).")
        .defaultValue(Set.of())
        .filter(type -> type != null
            && !BuiltInRegistries.ENTITY_TYPE.getKey(type).toString().equals("minecraft:player")
            && !BuiltInRegistries.ENTITY_TYPE.getKey(type).toString().equals("minecraft:item"))
        .visible(showEntities::get)
        .build()
    );

    private final Setting<SortMode> entitySort = sgEntities.add(new EnumSetting.Builder<SortMode>()
        .name("sort")
        .description("How entity lines are sorted.")
        .defaultValue(SortMode.Count)
        .visible(showEntities::get)
        .build()
    );

    private final Setting<Integer> maxEntities = sgEntities.add(new IntSetting.Builder()
        .name("max-entities")
        .description("The max number of regular entity lines. Newly appeared types can temporarily add more lines.")
        .defaultValue(15)
        .min(1)
        .sliderRange(1, 50)
        .visible(showEntities::get)
        .build()
    );

    // Scale

    private final Setting<Boolean> customScale = sgScale.add(new BoolSetting.Builder()
        .name("custom-scale")
        .description("Applies a custom scale to this hud element.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Double> scale = sgScale.add(new DoubleSetting.Builder()
        .name("scale")
        .description("Custom scale.")
        .visible(customScale::get)
        .defaultValue(1)
        .min(0.5)
        .sliderRange(0.5, 3)
        .build()
    );

    // Background

    private final Setting<Boolean> background = sgBackground.add(new BoolSetting.Builder()
        .name("background")
        .description("Displays background.")
        .defaultValue(false)
        .build()
    );

    private final Setting<SettingColor> backgroundColor = sgBackground.add(new ColorSetting.Builder()
        .name("background-color")
        .description("Color used for the background.")
        .visible(background::get)
        .defaultValue(new SettingColor(25, 25, 25, 50))
        .build()
    );

    private final List<Line> lines = new ArrayList<>();
    private boolean placeholder;

    private final Set<ItemKey> knownItemKeys = new HashSet<>();
    private final Set<EntityType<?>> knownEntityTypes = new HashSet<>();
    private final Set<ItemKey> highlightedItemKeys = new HashSet<>();
    private final Set<EntityType<?>> highlightedEntityTypes = new HashSet<>();
    private boolean newTrackingBaseline = true;
    private ClientLevel lastLevel;

    public EntityListHud() {
        super(INFO);
    }

    @Override
    public void setSize(double width, double height) {
        super.setSize(width + border.get() * 2, height + border.get() * 2);
    }

    @Override
    protected double alignX(double width, Alignment alignment) {
        return box.alignX(getWidth() - border.get() * 2, width, alignment);
    }

    @Override
    public void tick(HudRenderer renderer) {
        double scale = getScale();
        boolean shadow = this.shadow.get();
        double textHeight = renderer.textHeight(shadow, scale);
        double lineHeight = textHeight + 2;

        lines.clear();
        placeholder = false;

        if (!Utils.canUpdate()) {
            showPlaceholder(renderer, scale, shadow, textHeight);
            return;
        }

        updateNewTracking();

        double maxWidth = 0;

        if (showPlayers.get()) {
            List<AbstractClientPlayer> players = new ArrayList<>(mc.level.players());
            players.removeIf(player -> player == null || player == mc.player || player.isRemoved());
            players.sort(Comparator.comparingDouble(PlayerUtils::distanceToCamera));

            int shown = 0;

            for (AbstractClientPlayer player : players) {
                if (shown >= maxPlayers.get()) break;

                String name = player.getName().getString();
                String health = formatHealth(player.getHealth());
                String distance = formatDistance(PlayerUtils.distanceToCamera(player));

                double width = renderer.textWidth(name, shadow, scale);
                if (showHealth.get()) width += renderer.textWidth(" " + health, shadow, scale);
                if (showDistance.get()) width += renderer.textWidth(" " + distance, shadow, scale);

                lines.add(new PlayerLine(name, health, player.getHealth() / Math.max(1f, player.getMaxHealth()), distance, width));
                maxWidth = Math.max(maxWidth, width);
                shown++;
            }
        }

        if (showItems.get()) {
            Map<ItemKey, ItemCount> counts = new HashMap<>();

            for (Entity entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof ItemEntity itemEntity) || itemEntity.isRemoved()) continue;

                ItemStack stack = itemEntity.getItem();
                if (stack.isEmpty()) continue;

                Item item = stack.getItem();
                if (!isItemVisible(item)) continue;

                String name = stack.getHoverName().getString();
                ItemKey key = new ItemKey(item, name);
                ItemCount count = counts.computeIfAbsent(key, _ -> new ItemCount(name, key));
                count.count += stack.getCount();
                count.nearestDistance = Math.min(count.nearestDistance, PlayerUtils.distanceToCamera(itemEntity));
            }

            List<ItemCount> sorted = new ArrayList<>(counts.values());
            sorted.sort(switch (itemSort.get()) {
                case Count -> Comparator.comparingInt(ItemCount::getCount).reversed()
                    .thenComparing(count -> count.name, String.CASE_INSENSITIVE_ORDER);
                case Distance -> Comparator.comparingDouble(count -> count.nearestDistance);
                case Name -> Comparator.comparing(count -> count.name, String.CASE_INSENSITIVE_ORDER);
            });

            List<ItemCount> display = new ArrayList<>();
            int shown = 0;

            for (ItemCount count : sorted) {
                if (shown >= maxItems.get()) break;
                display.add(count);
                shown++;
            }

            // Newly appeared types are guaranteed to be visible even when they
            // fall outside the normal line limit. They are appended at the end
            // so the regular sort order stays intact.
            if (highlightNew.get()) {
                for (int i = shown; i < sorted.size(); i++) {
                    ItemCount count = sorted.get(i);
                    if (highlightedItemKeys.contains(count.key)) display.add(count);
                }
            }

            for (ItemCount count : display) {
                String countText = " x" + count.count;
                String distanceText = itemDistance.get() ? " " + formatDistance(count.nearestDistance) : null;

                double width = renderer.textWidth(count.name, shadow, scale) + renderer.textWidth(countText, shadow, scale);
                if (distanceText != null) width += renderer.textWidth(distanceText, shadow, scale);

                lines.add(new ItemLine(count.name, countText, distanceText, count.key, width));
                maxWidth = Math.max(maxWidth, width);
            }
        }

        if (showEntities.get()) {
            Map<EntityType<?>, TypeCount> counts = new HashMap<>();

            for (Entity entity : mc.level.entitiesForRendering()) {
                if (entity == null || entity instanceof Player || entity instanceof ItemEntity || entity.isRemoved()) continue;

                EntityType<?> type = entity.getType();
                if (!isTypeVisible(type)) continue;

                TypeCount count = counts.computeIfAbsent(type, _ -> new TypeCount(EntityUtils.getName(entity), type));
                count.count++;
                count.nearestDistance = Math.min(count.nearestDistance, PlayerUtils.distanceToCamera(entity));
            }

            List<TypeCount> sorted = new ArrayList<>(counts.values());
            sorted.sort(switch (entitySort.get()) {
                case Count -> Comparator.comparingInt(TypeCount::getCount).reversed()
                    .thenComparing(count -> count.name, String.CASE_INSENSITIVE_ORDER);
                case Distance -> Comparator.comparingDouble(count -> count.nearestDistance);
                case Name -> Comparator.comparing(count -> count.name, String.CASE_INSENSITIVE_ORDER);
            });

            List<TypeCount> display = new ArrayList<>();
            int shown = 0;

            for (TypeCount count : sorted) {
                if (shown >= maxEntities.get()) break;
                display.add(count);
                shown++;
            }

            if (highlightNew.get()) {
                for (int i = shown; i < sorted.size(); i++) {
                    TypeCount count = sorted.get(i);
                    if (highlightedEntityTypes.contains(count.type)) display.add(count);
                }
            }

            for (TypeCount count : display) {
                String countText = " x" + count.count;
                double width = renderer.textWidth(count.name, shadow, scale) + renderer.textWidth(countText, shadow, scale);

                lines.add(new EntityLine(count.name, countText, count.type, width));
                maxWidth = Math.max(maxWidth, width);
            }
        }

        if (lines.isEmpty()) {
            if (isInEditor()) showPlaceholder(renderer, scale, shadow, textHeight);
            else setSize(0, 0);

            return;
        }

        setSize(maxWidth, lines.size() * lineHeight - 2);
    }

    @Override
    public void render(HudRenderer renderer) {
        double scale = getScale();
        boolean shadow = this.shadow.get();

        if (background.get()) {
            renderer.quad(this.x, this.y, getWidth(), getHeight(), backgroundColor.get());
        }

        double y = this.y + border.get();

        if (placeholder) {
            renderer.text("Entity List", this.x + border.get() + alignX(renderer.textWidth("Entity List", shadow, scale), alignment.get()), y, secondaryColor.get(), shadow, scale);
            return;
        }

        boolean highlightEnabled = highlightNew.get();
        Color highlight = highlightColor.get();

        for (Line line : lines) {
            double x = this.x + border.get() + alignX(line.width, alignment.get());

            if (line instanceof PlayerLine playerLine) {
                x = renderer.text(playerLine.name, x, y, primaryColor.get(), shadow, scale);
                if (showHealth.get()) x = renderer.text(" " + playerLine.health, x, y, healthColor(playerLine.healthRatio), shadow, scale);
                if (showDistance.get()) renderer.text(" " + playerLine.distance, x, y, secondaryColor.get(), shadow, scale);
            } else if (line instanceof ItemLine itemLine) {
                boolean highlighted = highlightEnabled && highlightedItemKeys.contains(itemLine.key);
                Color nameColor = highlighted ? highlight : primaryColor.get();
                Color valueColor = highlighted ? highlight : secondaryColor.get();

                x = renderer.text(itemLine.name, x, y, nameColor, shadow, scale);
                x = renderer.text(itemLine.countText, x, y, valueColor, shadow, scale);
                if (itemLine.distanceText != null) renderer.text(itemLine.distanceText, x, y, valueColor, shadow, scale);
            } else if (line instanceof EntityLine entityLine) {
                boolean highlighted = highlightEnabled && highlightedEntityTypes.contains(entityLine.type);
                Color nameColor = highlighted ? highlight : primaryColor.get();
                Color valueColor = highlighted ? highlight : secondaryColor.get();

                x = renderer.text(entityLine.name, x, y, nameColor, shadow, scale);
                renderer.text(entityLine.countText, x, y, valueColor, shadow, scale);
            }

            y += renderer.textHeight(shadow, scale) + 2;
        }
    }

    private void showPlaceholder(HudRenderer renderer, double scale, boolean shadow, double textHeight) {
        placeholder = true;
        setSize(renderer.textWidth("Entity List", shadow, scale), textHeight);
    }

    /**
     * Detects new item keys / entity types in the loaded range.
     * A new type line highlights; count changes of an already present key do not.
     * The first tick after a world change seeds the known sets without highlighting.
     * Players are intentionally not tracked.
     */
    private void updateNewTracking() {
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            knownItemKeys.clear();
            knownEntityTypes.clear();
            highlightedItemKeys.clear();
            highlightedEntityTypes.clear();
            newTrackingBaseline = true;
        }

        Set<ItemKey> currentItemKeys = new HashSet<>();
        Set<EntityType<?>> currentEntityTypes = new HashSet<>();

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == null || entity instanceof Player || entity.isRemoved()) continue;

            if (entity instanceof ItemEntity itemEntity) {
                ItemStack stack = itemEntity.getItem();
                if (stack.isEmpty()) continue;

                currentItemKeys.add(new ItemKey(stack.getItem(), stack.getHoverName().getString()));
            } else {
                currentEntityTypes.add(entity.getType());
            }
        }

        if (newTrackingBaseline) {
            knownItemKeys.clear();
            knownItemKeys.addAll(currentItemKeys);
            knownEntityTypes.clear();
            knownEntityTypes.addAll(currentEntityTypes);
            newTrackingBaseline = false;
            return;
        }

        Set<ItemKey> newItemKeys = new HashSet<>();
        for (ItemKey key : currentItemKeys) {
            if (!knownItemKeys.contains(key) && showItems.get() && isItemVisible(key.item())) {
                newItemKeys.add(key);
            }
        }

        Set<EntityType<?>> newEntityTypes = new HashSet<>();
        for (EntityType<?> type : currentEntityTypes) {
            if (!knownEntityTypes.contains(type) && showEntities.get() && isTypeVisible(type)) {
                newEntityTypes.add(type);
            }
        }

        if (!newItemKeys.isEmpty() || !newEntityTypes.isEmpty()) {
            highlightedItemKeys.clear();
            highlightedItemKeys.addAll(newItemKeys);
            highlightedEntityTypes.clear();
            highlightedEntityTypes.addAll(newEntityTypes);
        }

        knownItemKeys.clear();
        knownItemKeys.addAll(currentItemKeys);
        knownEntityTypes.clear();
        knownEntityTypes.addAll(currentEntityTypes);
    }

    private boolean isTypeVisible(EntityType<?> type) {
        boolean selected = entityTypes.get().contains(type);
        return filterMode.get() == FilterMode.Whitelist ? selected : !selected;
    }

    private boolean isItemVisible(Item item) {
        boolean selected = items.get().contains(item);
        return itemFilterMode.get() == FilterMode.Whitelist ? selected : !selected;
    }

    private Color healthColor(double ratio) {
        if (ratio > 0.66) return HEALTH_HIGH;
        if (ratio > 0.33) return HEALTH_MEDIUM;
        return HEALTH_LOW;
    }

    private static String formatHealth(float health) {
        return String.format(Locale.ROOT, "%.1f", health);
    }

    private static String formatDistance(double distance) {
        return Math.round(distance) + "m";
    }

    private double getScale() {
        return customScale.get() ? scale.get() : Hud.get().getTextScale();
    }

    public enum FilterMode {
        Blacklist,
        Whitelist
    }

    public enum SortMode {
        Count,
        Distance,
        Name
    }

    private abstract static class Line {
        final double width;

        private Line(double width) {
            this.width = width;
        }
    }

    private static final class PlayerLine extends Line {
        final String name;
        final String health;
        final double healthRatio;
        final String distance;

        private PlayerLine(String name, String health, double healthRatio, String distance, double width) {
            super(width);
            this.name = name;
            this.health = health;
            this.healthRatio = healthRatio;
            this.distance = distance;
        }
    }

    private static final class EntityLine extends Line {
        final String name;
        final String countText;
        final EntityType<?> type;

        private EntityLine(String name, String countText, EntityType<?> type, double width) {
            super(width);
            this.name = name;
            this.countText = countText;
            this.type = type;
        }
    }

    private static final class ItemLine extends Line {
        final String name;
        final String countText;
        final String distanceText;
        final ItemKey key;

        private ItemLine(String name, String countText, String distanceText, ItemKey key, double width) {
            super(width);
            this.name = name;
            this.countText = countText;
            this.distanceText = distanceText;
            this.key = key;
        }
    }

    private static final class TypeCount {
        final String name;
        final EntityType<?> type;
        int count;
        double nearestDistance = Double.MAX_VALUE;

        private TypeCount(String name, EntityType<?> type) {
            this.name = name;
            this.type = type;
        }

        private int getCount() {
            return count;
        }
    }

    private record ItemKey(Item item, String name) {}

    private static final class ItemCount {
        final String name;
        final ItemKey key;
        int count;
        double nearestDistance = Double.MAX_VALUE;

        private ItemCount(String name, ItemKey key) {
            this.name = name;
            this.key = key;
        }

        private int getCount() {
            return count;
        }
    }
}
