package com.dalict.entitylist.hud;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.hud.*;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.entity.EntityUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.*;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class EntityListHud extends HudElement {
    public static final HudElementInfo<EntityListHud> INFO = new HudElementInfo<>(
        Hud.GROUP,
        "entity-list",
        "Displays players, then dropped items and loaded entities with Meteor category colors.",
        EntityListHud::new
    );

    private static final Color HEALTH_HIGH = new Color(85, 255, 85);
    private static final Color HEALTH_MEDIUM = new Color(255, 170, 0);
    private static final Color HEALTH_LOW = new Color(255, 85, 85);
    private static final Color BRACKET_COLOR = new Color(170, 170, 170);
    private static final Color COUNT_COLOR = new Color(255, 255, 255);
    private static final Color DISTANCE_COLOR = new Color(170, 170, 170);
    private static final Color PLACEHOLDER_COLOR = new Color(170, 170, 170);

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgColors = settings.createGroup("Colors");
    private final SettingGroup sgPlayers = settings.createGroup("Players");
    private final SettingGroup sgItems = settings.createGroup("Items");
    private final SettingGroup sgEntities = settings.createGroup("Entities");
    private final SettingGroup sgAnimation = settings.createGroup("Animation");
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

    private final Setting<Integer> maxLines = sgGeneral.add(new IntSetting.Builder()
        .name("max-lines")
        .description("The max number of lines in the combined drops/entities section.")
        .defaultValue(30)
        .min(1)
        .sliderRange(1, 100)
        .visible(() -> showItems.get() || showEntities.get())
        .build()
    );

    private final Setting<Boolean> shadow = sgGeneral.add(new BoolSetting.Builder()
        .name("shadow")
        .description("Renders shadow behind text.")
        .defaultValue(true)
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

    // Colors

    private final Setting<Boolean> colorCoded = sgColors.add(new BoolSetting.Builder()
        .name("color-coded")
        .description("Colors lines by Meteor's entity category. When off, all text is white.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> monsterColor = sgColors.add(new ColorSetting.Builder()
        .name("monster-color")
        .description("Color for monster-category entities.")
        .defaultValue(new SettingColor(255, 85, 85))
        .visible(colorCoded::get)
        .build()
    );

    private final Setting<SettingColor> animalColor = sgColors.add(new ColorSetting.Builder()
        .name("animal-color")
        .description("Color for animal-category entities.")
        .defaultValue(new SettingColor(85, 255, 85))
        .visible(colorCoded::get)
        .build()
    );

    private final Setting<SettingColor> waterAnimalColor = sgColors.add(new ColorSetting.Builder()
        .name("water-animal-color")
        .description("Color for water-animal-category entities.")
        .defaultValue(new SettingColor(85, 255, 255))
        .visible(colorCoded::get)
        .build()
    );

    private final Setting<SettingColor> ambientColor = sgColors.add(new ColorSetting.Builder()
        .name("ambient-color")
        .description("Color for ambient-category entities.")
        .defaultValue(new SettingColor(85, 255, 85))
        .visible(colorCoded::get)
        .build()
    );

    private final Setting<SettingColor> miscColor = sgColors.add(new ColorSetting.Builder()
        .name("misc-color")
        .description("Color for misc-category entities.")
        .defaultValue(new SettingColor(170, 170, 170))
        .visible(colorCoded::get)
        .build()
    );

    private final Setting<SettingColor> dropsColor = sgColors.add(new ColorSetting.Builder()
        .name("drops-color")
        .description("Color for dropped item lines.")
        .defaultValue(new SettingColor(255, 255, 85))
        .visible(colorCoded::get)
        .build()
    );

    private final Setting<SettingColor> playerColor = sgColors.add(new ColorSetting.Builder()
        .name("player-color")
        .description("Color for player names.")
        .defaultValue(new SettingColor(255, 255, 255))
        .visible(colorCoded::get)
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

    private final Setting<Boolean> itemDistance = sgItems.add(new BoolSetting.Builder()
        .name("item-distance")
        .description("Shows distance to the nearest dropped item of each type.")
        .defaultValue(false)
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
            && !Registries.ENTITY_TYPE.getId(type).toString().equals("minecraft:player")
            && !Registries.ENTITY_TYPE.getId(type).toString().equals("minecraft:item"))
        .visible(showEntities::get)
        .build()
    );

    // Animation

    private final Setting<Boolean> animate = sgAnimation.add(new BoolSetting.Builder()
        .name("animate")
        .description("Slides and fades lines when they appear or disappear.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> animationDuration = sgAnimation.add(new IntSetting.Builder()
        .name("animation-duration")
        .description("Animation duration in milliseconds.")
        .defaultValue(250)
        .min(50)
        .sliderRange(50, 1000)
        .visible(animate::get)
        .build()
    );

    private final Setting<Double> slideDistance = sgAnimation.add(new DoubleSetting.Builder()
        .name("slide-distance")
        .description("Horizontal slide distance at 1x text scale.")
        .defaultValue(16)
        .min(0)
        .sliderRange(0, 64)
        .visible(animate::get)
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

    private final List<Line> playerLines = new ArrayList<>();
    private final List<Line> sectionTwoLines = new ArrayList<>();
    private final List<Line> renderLines = new ArrayList<>();
    private final Map<Object, AnimState> animations = new HashMap<>();
    private boolean placeholder;
    private boolean animationBaseline = true;
    private ClientWorld lastLevel;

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

        playerLines.clear();
        sectionTwoLines.clear();
        renderLines.clear();
        placeholder = false;

        if (!Utils.canUpdate()) {
            animations.clear();
            lastLevel = mc.world;
            animationBaseline = true;
            showPlaceholder(renderer, scale, shadow, textHeight);
            return;
        }

        if (mc.world != lastLevel) {
            lastLevel = mc.world;
            animations.clear();
            animationBaseline = true;
        }

        if (!animate.get()) {
            animations.clear();
            animationBaseline = true;
        }

        long now = System.currentTimeMillis();
        Set<Object> presentKeys = new HashSet<>();
        Map<ItemKey, ItemCount> itemCounts = new HashMap<>();
        Map<EntityType<?>, TypeCount> entityCounts = new HashMap<>();

        for (Entity entity : mc.world.getEntities()) {
            if (entity == null || entity.isRemoved()) continue;

            if (entity instanceof ItemEntity itemEntity) {
                ItemStack stack = itemEntity.getStack();
                if (stack.isEmpty()) continue;

                ItemKey key = new ItemKey(stack.getItem(), stack.getName().getString());
                presentKeys.add(key);

                if (showItems.get() && isItemVisible(key.item())) {
                    ItemCount count = itemCounts.computeIfAbsent(key, k -> new ItemCount(key.name(), k));
                    count.count += stack.getCount();
                    count.nearestDistance = Math.min(count.nearestDistance, PlayerUtils.distanceToCamera(itemEntity));
                }
            } else if (!(entity instanceof PlayerEntity)) {
                EntityType<?> type = entity.getType();
                presentKeys.add(type);

                if (showEntities.get() && isTypeVisible(type)) {
                    TypeCount count = entityCounts.computeIfAbsent(type, t -> new TypeCount(EntityUtils.getName(entity), t));
                    count.count++;
                }
            }
        }

        if (showPlayers.get()) {
            List<AbstractClientPlayerEntity> players = new ArrayList<>(mc.world.getPlayers());
            players.removeIf(player -> player == null || player == mc.player || player.isRemoved());
            players.sort(Comparator
                .comparingDouble((AbstractClientPlayerEntity player) -> PlayerUtils.distanceToCamera(player))
                .thenComparing(player -> player.getName().getString(), String.CASE_INSENSITIVE_ORDER)
            );

            int shown = 0;

            for (AbstractClientPlayerEntity player : players) {
                if (shown >= maxPlayers.get()) break;

                String name = player.getName().getString();
                String health = formatHealth(player.getHealth());
                String distance = formatDistance(PlayerUtils.distanceToCamera(player));

                double nameWidth = renderer.textWidth(name, shadow, scale);
                double width = nameWidth;
                if (showHealth.get()) width += renderer.textWidth(" " + health, shadow, scale);
                if (showDistance.get()) width += renderer.textWidth(" " + distance, shadow, scale);

                playerLines.add(new PlayerLine(
                    name,
                    health,
                    player.getHealth() / Math.max(1f, player.getMaxHealth()),
                    distance,
                    playerColor.get(),
                    nameWidth,
                    width
                ));

                shown++;
            }
        }

        for (ItemCount count : itemCounts.values()) {
            String distanceText = itemDistance.get() ? formatDistance(count.nearestDistance) : null;
            double nameWidth = renderer.textWidth(count.name, shadow, scale);
            double width = nameWidth + countWidth(renderer, shadow, scale, count.count);
            if (distanceText != null) width += renderer.textWidth(" " + distanceText, shadow, scale);

            sectionTwoLines.add(new ItemLine(
                count.name,
                count.count,
                distanceText,
                count.key,
                dropsColor.get(),
                nameWidth,
                width
            ));
        }

        for (TypeCount count : entityCounts.values()) {
            double nameWidth = renderer.textWidth(count.name, shadow, scale);
            double width = nameWidth + countWidth(renderer, shadow, scale, count.count);

            sectionTwoLines.add(new EntityLine(
                count.name,
                count.count,
                count.type,
                categoryColor(count.type),
                nameWidth,
                width
            ));
        }

        sectionTwoLines.sort(Comparator
            .comparingDouble((Line line) -> line.nameWidth).reversed()
            .thenComparing(line -> line.name, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(line -> line.sortId)
        );

        if (sectionTwoLines.size() > maxLines.get()) {
            sectionTwoLines.subList(maxLines.get(), sectionTwoLines.size()).clear();
        }

        if (animate.get()) {
            updateAnimations(sectionTwoLines, presentKeys, renderer, shadow, scale, now);
        }

        renderLines.addAll(playerLines);

        List<Line> sectionRender = new ArrayList<>(sectionTwoLines);
        if (animate.get()) {
            List<AnimState> ghosts = new ArrayList<>();

            for (AnimState state : animations.values()) {
                if (state.leaving) ghosts.add(state);
            }

            ghosts.sort(Comparator
                .comparingInt((AnimState state) -> state.lastIndex)
                .thenComparingLong(state -> state.leftAt)
            );

            for (AnimState ghost : ghosts) {
                sectionRender.add(Math.min(ghost.lastIndex, sectionRender.size()), ghost.line);
            }
        }

        renderLines.addAll(sectionRender);

        if (renderLines.isEmpty()) {
            if (isInEditor()) showPlaceholder(renderer, scale, shadow, textHeight);
            else setSize(0, 0);

            return;
        }

        double maxWidth = 0;
        for (Line line : renderLines) maxWidth = Math.max(maxWidth, line.width);

        setSize(maxWidth, renderLines.size() * lineHeight - 2);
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
            double width = renderer.textWidth("Entity List", shadow, scale);
            renderer.text(
                "Entity List",
                this.x + border.get() + alignX(width, alignment.get()),
                y,
                textColor(PLACEHOLDER_COLOR, 1),
                shadow,
                scale
            );
            return;
        }

        long now = System.currentTimeMillis();
        int duration = Math.max(1, animationDuration.get());
        boolean animateLines = animate.get();

        for (Line line : renderLines) {
            AnimState state = line.key == null ? null : animations.get(line.key);
            double alpha = 1;
            double offset = 0;

            if (animateLines && state != null) {
                if (state.leaving) {
                    double t = clamp((now - state.leftAt) / (double) duration);
                    double eased = easeInCubic(t);
                    alpha = 1 - eased;
                    offset = slideOffset(eased, scale);
                } else {
                    double t = clamp((now - state.enteredAt) / (double) duration);
                    double eased = easeOutCubic(t);
                    alpha = eased;
                    offset = slideOffset(1 - eased, scale);
                }
            }

            double x = this.x + border.get() + alignX(line.width, alignment.get()) + offset;

            if (line instanceof PlayerLine playerLine) {
                x = renderer.text(playerLine.name, x, y, textColor(playerLine.nameColor, alpha), shadow, scale);
                if (showHealth.get()) {
                    x = renderer.text(" " + playerLine.health, x, y, textColor(healthColor(playerLine.healthRatio), alpha), shadow, scale);
                }
                if (showDistance.get()) {
                    renderer.text(" " + playerLine.distance, x, y, textColor(DISTANCE_COLOR, alpha), shadow, scale);
                }
            } else if (line instanceof ItemLine itemLine) {
                x = renderer.text(itemLine.name, x, y, textColor(itemLine.itemColor, alpha), shadow, scale);
                x = renderer.text(" [", x, y, textColor(BRACKET_COLOR, alpha), shadow, scale);
                x = renderer.text("x" + itemLine.count, x, y, textColor(COUNT_COLOR, alpha), shadow, scale);
                x = renderer.text("]", x, y, textColor(BRACKET_COLOR, alpha), shadow, scale);

                if (itemLine.distanceText != null) {
                    renderer.text(" " + itemLine.distanceText, x, y, textColor(DISTANCE_COLOR, alpha), shadow, scale);
                }
            } else if (line instanceof EntityLine entityLine) {
                x = renderer.text(entityLine.name, x, y, textColor(entityLine.nameColor, alpha), shadow, scale);
                x = renderer.text(" [", x, y, textColor(BRACKET_COLOR, alpha), shadow, scale);
                x = renderer.text("x" + entityLine.count, x, y, textColor(COUNT_COLOR, alpha), shadow, scale);
                renderer.text("]", x, y, textColor(BRACKET_COLOR, alpha), shadow, scale);
            }

            y += renderer.textHeight(shadow, scale) + 2;
        }
    }

    private void updateAnimations(List<Line> active, Set<Object> presentKeys, HudRenderer renderer, boolean shadow, double scale, long now) {
        int duration = Math.max(1, animationDuration.get());
        Set<Object> activeKeys = new HashSet<>();

        for (int i = 0; i < active.size(); i++) {
            Line line = active.get(i);
            activeKeys.add(line.key);

            AnimState state = animations.get(line.key);
            if (state == null) {
                state = new AnimState(line.key, line, now, i);
                animations.put(line.key, state);
            } else {
                if (state.leaving) {
                    state.leaving = false;
                    state.enteredAt = now;
                }

                state.line = line;
                state.lastIndex = i;
            }
        }

        if (animationBaseline) {
            for (AnimState state : animations.values()) {
                state.enteredAt = now - duration;
                state.leaving = false;
            }

            animationBaseline = false;
        }

        List<Object> remove = new ArrayList<>();

        for (AnimState state : animations.values()) {
            if (activeKeys.contains(state.key)) continue;

            if (state.leaving) {
                if (now - state.leftAt >= duration) remove.add(state.key);
            } else if (presentKeys.contains(state.key)) {
                // Still exists, but is hidden by a filter or the line limit.
                // Do not play an exit animation or show [x0] in this case.
                remove.add(state.key);
            } else {
                state.line = toExitLine(state.line, renderer, shadow, scale);
                state.leaving = true;
                state.leftAt = now;
            }
        }

        for (Object key : remove) animations.remove(key);
    }

    private Line toExitLine(Line line, HudRenderer renderer, boolean shadow, double scale) {
        if (line instanceof ItemLine itemLine) {
            double nameWidth = renderer.textWidth(itemLine.name, shadow, scale);
            double width = nameWidth + countWidth(renderer, shadow, scale, 0);

            return new ItemLine(
                itemLine.name,
                0,
                null,
                itemLine.itemKey,
                itemLine.itemColor,
                nameWidth,
                width
            );
        }

        if (line instanceof EntityLine entityLine) {
            double nameWidth = renderer.textWidth(entityLine.name, shadow, scale);
            double width = nameWidth + countWidth(renderer, shadow, scale, 0);

            return new EntityLine(
                entityLine.name,
                0,
                entityLine.type,
                entityLine.nameColor,
                nameWidth,
                width
            );
        }

        return line;
    }

    private Color categoryColor(EntityType<?> type) {
        return switch (type.getSpawnGroup()) {
            case MONSTER -> monsterColor.get();
            case CREATURE -> animalColor.get();
            case WATER_AMBIENT, WATER_CREATURE, UNDERGROUND_WATER_CREATURE, AXOLOTLS -> waterAnimalColor.get();
            case AMBIENT -> ambientColor.get();
            default -> miscColor.get();
        };
    }

    private Color textColor(Color base, double alpha) {
        return withAlpha(colorCoded.get() ? base : Color.WHITE, alpha);
    }

    private static Color withAlpha(Color base, double alpha) {
        if (alpha >= 0.999) return base;

        Color color = new Color(base);
        color.a = (int) Math.max(0, Math.min(255, Math.round(base.a * alpha)));

        return color;
    }

    private double slideOffset(double amount, double scale) {
        Alignment effective = effectiveAlignment();
        if (effective == Alignment.Center) return 0;

        double distance = slideDistance.get() * scale;
        return (effective == Alignment.Left ? -distance : distance) * amount;
    }

    private Alignment effectiveAlignment() {
        Alignment current = alignment.get();
        if (current != Alignment.Auto) return current;

        return switch (box.xAnchor) {
            case Left -> Alignment.Left;
            case Center -> Alignment.Center;
            case Right -> Alignment.Right;
        };
    }

    private static double countWidth(HudRenderer renderer, boolean shadow, double scale, int count) {
        return renderer.textWidth(" [", shadow, scale)
            + renderer.textWidth("x" + count, shadow, scale)
            + renderer.textWidth("]", shadow, scale);
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    private static double easeOutCubic(double value) {
        return 1 - Math.pow(1 - value, 3);
    }

    private static double easeInCubic(double value) {
        return value * value * value;
    }

    private void showPlaceholder(HudRenderer renderer, double scale, boolean shadow, double textHeight) {
        placeholder = true;
        setSize(renderer.textWidth("Entity List", shadow, scale), textHeight);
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

    private abstract static class Line {
        final String name;
        final double nameWidth;
        final double width;
        final Object key;
        final String sortId;

        private Line(String name, double nameWidth, double width, Object key, String sortId) {
            this.name = name;
            this.nameWidth = nameWidth;
            this.width = width;
            this.key = key;
            this.sortId = sortId;
        }
    }

    private static final class PlayerLine extends Line {
        final String health;
        final double healthRatio;
        final String distance;
        final Color nameColor;

        private PlayerLine(String name, String health, double healthRatio, String distance, Color nameColor, double nameWidth, double width) {
            super(name, nameWidth, width, null, "player:" + name);
            this.health = health;
            this.healthRatio = healthRatio;
            this.distance = distance;
            this.nameColor = nameColor;
        }
    }

    private static final class EntityLine extends Line {
        final int count;
        final EntityType<?> type;
        final Color nameColor;

        private EntityLine(String name, int count, EntityType<?> type, Color nameColor, double nameWidth, double width) {
            super(name, nameWidth, width, type, "entity:" + Registries.ENTITY_TYPE.getId(type));
            this.count = count;
            this.type = type;
            this.nameColor = nameColor;
        }
    }

    private static final class ItemLine extends Line {
        final int count;
        final String distanceText;
        final ItemKey itemKey;
        final Color itemColor;

        private ItemLine(String name, int count, String distanceText, ItemKey itemKey, Color itemColor, double nameWidth, double width) {
            super(name, nameWidth, width, itemKey, "item:" + Registries.ITEM.getId(itemKey.item()) + "|" + name);
            this.count = count;
            this.distanceText = distanceText;
            this.itemKey = itemKey;
            this.itemColor = itemColor;
        }
    }

    private static final class AnimState {
        final Object key;
        Line line;
        long enteredAt;
        long leftAt;
        boolean leaving;
        int lastIndex;

        private AnimState(Object key, Line line, long now, int lastIndex) {
            this.key = key;
            this.line = line;
            this.enteredAt = now;
            this.lastIndex = lastIndex;
        }
    }

    private static final class TypeCount {
        final String name;
        final EntityType<?> type;
        int count;

        private TypeCount(String name, EntityType<?> type) {
            this.name = name;
            this.type = type;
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
    }
}
