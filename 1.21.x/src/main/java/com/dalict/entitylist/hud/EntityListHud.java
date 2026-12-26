package com.dalict.entitylist.hud;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.hud.*;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.render.Freecam;
import net.fabricmc.loader.api.FabricLoader;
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
import net.minecraft.world.GameMode;

import java.lang.reflect.Method;
import java.util.*;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class EntityListHud extends HudElement {
    public static final HudElementInfo<EntityListHud> INFO = new HudElementInfo<>(
        Hud.GROUP,
        "entity-list",
        "Displays players, then dropped items and loaded entities with Meteor category colors.",
        EntityListHud::new
    );

    // Nametags health colors
    private static final Color HEALTH_LOW = new Color(255, 25, 25);
    private static final Color HEALTH_MEDIUM = new Color(255, 105, 25);
    private static final Color HEALTH_HIGH = new Color(25, 252, 25);
    private static final Color DISTANCE_COLOR = new Color(170, 170, 170);
    private static final Color PLACEHOLDER_COLOR = new Color(170, 170, 170);
    private static final double ANIMATION_OUTSIDE_GAP = 2;
    private static final boolean HAS_DISPLAY_PREFIX = supportsDisplayPrefix();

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
        .description("Displays other players with the configured nametag info.")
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

    private final Setting<SortMode> sortMode = sgGeneral.add(new EnumSetting.Builder<SortMode>()
        .name("sort-mode")
        .description("Default shows players on top and longest names first. Reverse puts longest names and players at the bottom.")
        .defaultValue(SortMode.Default)
        .build()
    );

    private final Setting<Boolean> culling = sgGeneral.add(new BoolSetting.Builder()
        .name("culling")
        .description("Only render a certain number of nametags at a certain distance.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Double> maxCullRange = sgGeneral.add(new DoubleSetting.Builder()
        .name("culling-range")
        .description("Only render nametags within this distance of your player.")
        .defaultValue(20)
        .min(0)
        .sliderMax(200)
        .visible(culling::get)
        .build()
    );

    private final Setting<Integer> maxCullCount = sgGeneral.add(new IntSetting.Builder()
        .name("culling-count")
        .description("Only render this many nametags.")
        .defaultValue(50)
        .min(1)
        .sliderRange(1, 100)
        .visible(culling::get)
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

    // Colors (entity / drop category colors)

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

    private final Setting<SettingColor> countColor = sgColors.add(new ColorSetting.Builder()
        .name("count-color")
        .description("Color for item and entity counts.")
        .defaultValue(new SettingColor(255, 255, 255))
        .visible(colorCoded::get)
        .build()
    );

    // Players (copied from Meteor Nametags)

    private final Setting<Boolean> ignoreSelf = sgPlayers.add(new BoolSetting.Builder()
        .name("ignore-self")
        .description("Ignore yourself when in third person or freecam.")
        .defaultValue(true)
        .visible(showPlayers::get)
        .build()
    );

    private final Setting<Boolean> ignoreFriends = sgPlayers.add(new BoolSetting.Builder()
        .name("ignore-friends")
        .description("Ignore rendering nametags for friends.")
        .defaultValue(false)
        .visible(showPlayers::get)
        .build()
    );

    private final Setting<Boolean> ignoreBots = sgPlayers.add(new BoolSetting.Builder()
        .name("ignore-bots")
        .description("Only render non-bot nametags.")
        .defaultValue(true)
        .visible(showPlayers::get)
        .build()
    );

    private final Setting<Boolean> displayHealth = sgPlayers.add(new BoolSetting.Builder()
        .name("health")
        .description("Shows the player's health.")
        .defaultValue(true)
        .visible(showPlayers::get)
        .build()
    );

    private final Setting<Boolean> displayPrefix = HAS_DISPLAY_PREFIX
        ? sgPlayers.add(new BoolSetting.Builder()
            .name("use-display-name")
            .description("Uses the players server display name instead of their account name.")
            .defaultValue(false)
            .visible(showPlayers::get)
            .build()
        )
        : null;

    private final Setting<Boolean> displayGameMode = sgPlayers.add(new BoolSetting.Builder()
        .name("gamemode")
        .description("Shows the player's GameMode.")
        .defaultValue(false)
        .visible(showPlayers::get)
        .build()
    );

    private final Setting<Boolean> displayDistance = sgPlayers.add(new BoolSetting.Builder()
        .name("distance")
        .description("Shows the distance between you and the player.")
        .defaultValue(true)
        .visible(showPlayers::get)
        .build()
    );

    private final Setting<Boolean> displayPing = sgPlayers.add(new BoolSetting.Builder()
        .name("ping")
        .description("Shows the player's ping.")
        .defaultValue(true)
        .visible(showPlayers::get)
        .build()
    );

    // PlayerEntity nametag colors (copied from Meteor Nametags)

    private final Setting<SettingColor> nameColor = sgColors.add(new ColorSetting.Builder()
        .name("name-color")
        .description("The color of the nametag names.")
        .defaultValue(new SettingColor())
        .build()
    );

    private final Setting<SettingColor> pingColor = sgColors.add(new ColorSetting.Builder()
        .name("ping-color")
        .description("The color of the nametag ping.")
        .defaultValue(new SettingColor(20, 170, 170))
        .visible(displayPing::get)
        .build()
    );

    private final Setting<SettingColor> gamemodeColor = sgColors.add(new ColorSetting.Builder()
        .name("gamemode-color")
        .description("The color of the nametag gamemode.")
        .defaultValue(new SettingColor(232, 185, 35))
        .visible(displayGameMode::get)
        .build()
    );

    private final Setting<DistanceColorMode> distanceColorMode = sgColors.add(new EnumSetting.Builder<DistanceColorMode>()
        .name("distance-color-mode")
        .description("The mode to color the nametag distance with.")
        .defaultValue(DistanceColorMode.Gradient)
        .visible(displayDistance::get)
        .build()
    );

    private final Setting<SettingColor> distanceColor = sgColors.add(new ColorSetting.Builder()
        .name("distance-color")
        .description("The color of the nametag distance.")
        .defaultValue(new SettingColor(150, 150, 150))
        .visible(() -> displayDistance.get() && distanceColorMode.get() == DistanceColorMode.Flat)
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
        .description("Slides lines outside the HUD when they appear or disappear.")
        .defaultValue(true)
        .visible(() -> effectiveAlignment() != Alignment.Center)
        .build()
    );

    private final Setting<Integer> animationDuration = sgAnimation.add(new IntSetting.Builder()
        .name("animation-duration")
        .description("Animation duration in milliseconds.")
        .defaultValue(500)
        .min(50)
        .sliderRange(50, 1000)
        .visible(() -> animate.get() && effectiveAlignment() != Alignment.Center)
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

    private record Seg(String text, Color color) {
    }

    private static final class Line {
        final Object key;
        final List<Seg> segs;
        final double width;
        final double slotWidth;
        final double nameWidth;
        final String sortName;
        final String sortId;
        final double playerDistance;
        final double cullDistanceSq;
        final boolean player;
        final boolean countLine;
        final boolean exiting;

        private Line(Object key, List<Seg> segs, double width, double slotWidth, double nameWidth,
                     String sortName, String sortId, double playerDistance, double cullDistanceSq,
                     boolean player, boolean countLine, boolean exiting) {
            this.key = key;
            this.segs = segs;
            this.width = width;
            this.slotWidth = slotWidth;
            this.nameWidth = nameWidth;
            this.sortName = sortName;
            this.sortId = sortId;
            this.playerDistance = playerDistance;
            this.cullDistanceSq = cullDistanceSq;
            this.player = player;
            this.countLine = countLine;
            this.exiting = exiting;
        }
    }

    private static final class Anim {
        Line line;
        float hidden = 1f;
        long updatedAt;
        boolean leaving;
    }

    private final List<Line> playerLines = new ArrayList<>();
    private final List<Line> sectionLines = new ArrayList<>();
    private final List<Line> renderLines = new ArrayList<>();
    private final Map<Object, Anim> animations = new HashMap<>();
    private final Set<Object> presentBefore = new HashSet<>();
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
        sectionLines.clear();
        renderLines.clear();
        placeholder = false;

        if (!Utils.canUpdate()) {
            clearAnimations();
            lastLevel = mc.world;
            showPlaceholder(renderer, scale, shadow, textHeight);
            return;
        }

        if (mc.world != lastLevel) {
            lastLevel = mc.world;
            clearAnimations();
        }

        long now = System.currentTimeMillis();
        int duration = Math.max(1, animationDuration.get());
        Set<Object> presentKeys = new HashSet<>();
        Map<ItemKey, ItemCount> itemCounts = new HashMap<>();
        Map<EntityType<?>, TypeCount> entityCounts = new HashMap<>();

        boolean cull = culling.get();
        double cullRangeSq = maxCullRange.get() * maxCullRange.get();
        boolean freecamNotActive = !Modules.get().isActive(Freecam.class);
        boolean firstPerson = mc.options.getPerspective().isFirstPerson();

        for (Entity entity : mc.world.getEntities()) {
            if (entity == null || entity.isRemoved()) continue;

            if (entity instanceof ItemEntity itemEntity) {
                ItemStack stack = itemEntity.getStack();
                if (stack.isEmpty()) continue;

                ItemKey key = new ItemKey(stack.getItem(), stack.getName().getString());
                presentKeys.add(key);

                if (showItems.get() && isItemVisible(key.item()) && (!cull || isWithinCullRange(itemEntity, cullRangeSq))) {
                    ItemCount count = itemCounts.computeIfAbsent(key, k -> new ItemCount(key.name(), k));
                    count.count += stack.getCount();
                    if (itemDistance.get()) {
                        count.nearestDistance = Math.min(count.nearestDistance, PlayerUtils.distanceToCamera(itemEntity));
                    }
                    if (cull) {
                        count.nearestCullDistanceSq = Math.min(count.nearestCullDistanceSq, cullDistanceSq(itemEntity));
                    }
                }
            } else if (!(entity instanceof PlayerEntity)) {
                EntityType<?> type = entity.getType();
                presentKeys.add(type);

                if (showEntities.get() && isTypeVisible(type) && (!cull || isWithinCullRange(entity, cullRangeSq))) {
                    TypeCount count = entityCounts.computeIfAbsent(type, t -> new TypeCount(EntityUtils.getName(entity), t));
                    count.count++;
                    if (cull) {
                        count.nearestCullDistanceSq = Math.min(count.nearestCullDistanceSq, cullDistanceSq(entity));
                    }
                }
            }
        }

        if (mc.world != null) {
            List<AbstractClientPlayerEntity> players = new ArrayList<>(mc.world.getPlayers());

            for (AbstractClientPlayerEntity player : players) {
                if (player == null || player.isRemoved()) continue;

                String key = "player:" + player.getUuid();
                presentKeys.add(key);

                if (!showPlayers.get()) continue;
                if ((ignoreSelf.get() || (freecamNotActive && firstPerson)) && player == mc.player) continue;
                if (ignoreBots.get() && EntityUtils.getGameMode(player) == null) continue;
                if (ignoreFriends.get() && Friends.get().isFriend(player)) continue;
                if (cull && !isWithinCullRange(player, cullRangeSq)) continue;

                playerLines.add(buildPlayerLine(player, key, renderer, shadow, scale));
            }
        }

        for (ItemCount count : itemCounts.values()) {
            String distanceText = itemDistance.get() ? formatDistance(count.nearestDistance) : null;
            String itemId = Registries.ITEM.getId(count.key.item()).toString();

            List<Seg> segs = new ArrayList<>(4);
            segs.add(new Seg(count.name, copyColor(dropsColor.get())));
            segs.add(new Seg(" x" + count.count, copyColor(countColor.get())));
            if (distanceText != null) {
                segs.add(new Seg(" " + distanceText, copyColor(DISTANCE_COLOR)));
            }

            double nameWidth = renderer.textWidth(count.name, shadow, scale);
            double width = textWidth(renderer, segs, shadow, scale);
            sectionLines.add(new Line(count.key, segs, width, width, nameWidth, count.name,
                "item:" + itemId + "|" + count.name, 0, cull ? count.nearestCullDistanceSq : 0,
                false, true, false));
        }

        for (TypeCount count : entityCounts.values()) {
            String entityId = Registries.ENTITY_TYPE.getId(count.type).toString();

            List<Seg> segs = new ArrayList<>(4);
            segs.add(new Seg(count.name, copyColor(categoryColor(count.type))));
            segs.add(new Seg(" x" + count.count, copyColor(countColor.get())));

            double nameWidth = renderer.textWidth(count.name, shadow, scale);
            double width = textWidth(renderer, segs, shadow, scale);
            sectionLines.add(new Line(count.type, segs, width, width, nameWidth, count.name,
                "entity:" + entityId, 0, cull ? count.nearestCullDistanceSq : 0,
                false, true, false));
        }

        if (cull) {
            int maxCount = Math.max(0, maxCullCount.get());
            List<Line> candidates = new ArrayList<>(playerLines.size() + sectionLines.size());
            candidates.addAll(playerLines);
            candidates.addAll(sectionLines);

            if (candidates.size() > maxCount) {
                candidates.sort(Comparator
                    .comparingDouble((Line line) -> line.cullDistanceSq)
                    .thenComparing(line -> String.valueOf(line.key)));

                Set<Object> kept = new HashSet<>();
                for (int i = 0; i < maxCount; i++) kept.add(candidates.get(i).key);

                playerLines.removeIf(line -> !kept.contains(line.key));
                sectionLines.removeIf(line -> !kept.contains(line.key));
            }
        }

        sectionLines.sort(sectionOrder());

        boolean animationsEnabled = animationsEnabled();
        if (!animationsEnabled) {
            clearAnimations();
        } else {
            Set<Object> activeKeys = new HashSet<>();
            for (Line line : playerLines) activate(line, activeKeys, now, duration);
            for (Line line : sectionLines) activate(line, activeKeys, now, duration);

            presentBefore.clear();
            presentBefore.addAll(presentKeys);

            if (animationBaseline) {
                for (Anim anim : animations.values()) {
                    anim.hidden = 0f;
                    anim.leaving = false;
                    anim.updatedAt = now;
                }
                animationBaseline = false;
            }

            List<Object> remove = new ArrayList<>();
            for (Map.Entry<Object, Anim> entry : animations.entrySet()) {
                Object key = entry.getKey();
                Anim anim = entry.getValue();

                if (activeKeys.contains(key)) continue;

                // A row that disappeared before it ever became visible must not reserve a ghost slot.
                if (anim.hidden >= 1f && !anim.leaving) {
                    remove.add(key);
                    continue;
                }

                // Still in the world, but hidden by a switch or filter: no exit animation.
                if (presentKeys.contains(key)) {
                    remove.add(key);
                    continue;
                }

                if (!anim.leaving) {
                    anim.hidden = (float) currentHidden(anim, now, duration);
                    anim.leaving = true;
                    anim.updatedAt = now;
                    if (anim.line != null && !anim.line.player) {
                        anim.line = toExitLine(anim.line, renderer, shadow, scale);
                    }
                }
            }

            for (Object key : remove) animations.remove(key);

            for (Anim anim : animations.values()) {
                anim.hidden = (float) currentHidden(anim, now, duration);
                anim.updatedAt = now;
            }

            animations.entrySet().removeIf(entry -> entry.getValue().leaving && entry.getValue().hidden >= 1f);
        }

        List<Line> playerRender = new ArrayList<>(playerLines);
        List<Line> sectionRender = new ArrayList<>(sectionLines);

        if (animationsEnabled) {
            for (Anim anim : animations.values()) {
                if (!anim.leaving || anim.line == null) continue;
                if (anim.line.player) playerRender.add(anim.line);
                else sectionRender.add(anim.line);
            }
        }

        playerRender.sort(playerOrder());
        sectionRender.sort(sectionOrder());

        if (sortMode.get() == SortMode.Reverse) {
            renderLines.addAll(sectionRender);
            renderLines.addAll(playerRender);
        } else {
            renderLines.addAll(playerRender);
            renderLines.addAll(sectionRender);
        }

        if (renderLines.isEmpty()) {
            animations.clear();
            if (isInEditor()) showPlaceholder(renderer, scale, shadow, textHeight);
            else setSize(0, 0);
            return;
        }

        double maxWidth = 0;
        for (Line line : renderLines) maxWidth = Math.max(maxWidth, line.slotWidth);

        setSize(maxWidth, renderLines.size() * lineHeight - 2);
    }

    private void activate(Line line, Set<Object> activeKeys, long now, int duration) {
        activeKeys.add(line.key);

        Anim anim = animations.get(line.key);
        if (anim == null) {
            anim = new Anim();
            anim.hidden = presentBefore.contains(line.key) ? 0f : 1f;
            anim.updatedAt = now;
            animations.put(line.key, anim);
        } else if (anim.leaving) {
            // Reverse from the current fade/slide progress instead of restarting at zero.
            anim.hidden = (float) currentHidden(anim, now, duration);
            anim.leaving = false;
            anim.updatedAt = now;
        }

        anim.line = line;
    }

    private Line buildPlayerLine(AbstractClientPlayerEntity player, String key, HudRenderer renderer, boolean shadow, double scale) {
        List<Seg> segs = new ArrayList<>(5);

        GameMode gm = EntityUtils.getGameMode(player);
        String gmText = "BOT";
        if (gm != null) {
            gmText = switch (gm) {
                case SPECTATOR -> "Sp";
                case SURVIVAL -> "S";
                case CREATIVE -> "C";
                case ADVENTURE -> "A";
            };
        }
        gmText = "[" + gmText + "] ";

        if (displayGameMode.get()) {
            segs.add(new Seg(gmText, copyColor(gamemodeColor.get())));
        }

        String accountName = player.getName().getString();
        String name;
        if (player == mc.player) {
            name = applyNameProtect(accountName);
        } else if (displayPrefix != null && displayPrefix.get()) {
            name = player.getDisplayName().getString();
        } else {
            name = accountName;
        }

        Color nameColorValue = PlayerUtils.getPlayerColor(player, nameColor.get());
        segs.add(new Seg(name, copyColor(nameColorValue)));

        if (displayHealth.get()) {
            float absorption = player.getAbsorptionAmount();
            int health = Math.round(player.getHealth() + absorption);
            double healthPercentage = health / (player.getMaxHealth() + absorption);
            segs.add(new Seg(" " + health, copyColor(healthColor(healthPercentage))));
        }

        if (displayPing.get()) {
            int ping = EntityUtils.getPing(player);
            segs.add(new Seg(" [" + ping + "ms]", copyColor(pingColor.get())));
        }

        double distance = PlayerUtils.distanceToCamera(player);
        boolean renderDistance = displayDistance.get()
            && (player != mc.getCameraEntity() || Modules.get().isActive(Freecam.class));
        if (renderDistance) {
            double dist = Math.round(distance * 10.0) / 10.0;
            Color distColor = distanceColorMode.get() == DistanceColorMode.Flat
                ? distanceColor.get()
                : EntityUtils.getColorFromDistance(player);
            segs.add(new Seg(" " + dist + "m", copyColor(distColor)));
        }

        double width = textWidth(renderer, segs, shadow, scale);
        double nameWidth = renderer.textWidth(accountName, shadow, scale);
        double cullDistanceSq = cullDistanceSq(player);
        return new Line(key, segs, width, width, nameWidth, accountName, accountName, distance, cullDistanceSq,
            true, false, false);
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
        boolean animationsEnabled = animationsEnabled();
        Alignment align = effectiveAlignment();
        double lineHeight = renderer.textHeight(shadow, scale) + 2;

        for (Line line : renderLines) {
            double offset = 0;

            if (animationsEnabled) {
                Anim anim = line.key == null ? null : animations.get(line.key);
                if (anim != null) {
                    double hidden = currentHidden(anim, now, duration);
                    double eased = easeInCubic(hidden);
                    offset = slideOffset(eased, line);
                }
            }

            double slotX = this.x + border.get() + alignX(line.slotWidth, align) + offset;

            if (align == Alignment.Right && line.countLine && line.exiting && line.segs.size() >= 2) {
                Seg nameSeg = line.segs.get(0);
                renderer.text(nameSeg.text(), slotX, y, textColor(nameSeg.color(), 1), shadow, scale);

                double countWidth = 0;
                for (int i = 1; i < line.segs.size(); i++) {
                    countWidth += renderer.textWidth(line.segs.get(i).text(), shadow, scale);
                }

                double countX = slotX + line.slotWidth - countWidth;
                for (int i = 1; i < line.segs.size(); i++) {
                    Seg seg = line.segs.get(i);
                    countX = renderer.text(seg.text(), countX, y, textColor(seg.color(), 1), shadow, scale);
                }
            } else {
                double cursor = slotX;
                for (Seg seg : line.segs) {
                    cursor = renderer.text(seg.text(), cursor, y, textColor(seg.color(), 1), shadow, scale);
                }
            }

            y += lineHeight;
        }
    }

    private Line toExitLine(Line line, HudRenderer renderer, boolean shadow, double scale) {
        if (!line.countLine || line.segs.size() < 2) return line;

        List<Seg> segs = new ArrayList<>(2);
        segs.add(line.segs.get(0));
        segs.add(new Seg(" x0", copyColor(countColor.get())));

        double width = textWidth(renderer, segs, shadow, scale);
        return new Line(line.key, segs, width, line.slotWidth, line.nameWidth, line.sortName, line.sortId,
            0, line.cullDistanceSq, false, true, true);
    }

    private boolean animationsEnabled() {
        return animate.get() && effectiveAlignment() != Alignment.Center;
    }

    private void clearAnimations() {
        animations.clear();
        presentBefore.clear();
        animationBaseline = true;
    }

    private static double currentHidden(Anim anim, long now, int duration) {
        long elapsed = Math.max(0, now - anim.updatedAt);
        double value = anim.hidden + (anim.leaving ? 1 : -1) * (elapsed / (double) duration);
        return clamp(value);
    }

    private static double textWidth(HudRenderer renderer, List<Seg> segs, boolean shadow, double scale) {
        double width = 0;
        for (Seg seg : segs) width += renderer.textWidth(seg.text(), shadow, scale);
        return width;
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

    private static Color copyColor(Color base) {
        return new Color(base);
    }

    private static Color withAlpha(Color base, double alpha) {
        if (alpha >= 0.999) return base;

        Color color = new Color(base);
        color.a = (int) Math.max(0, Math.min(255, Math.round(base.a * alpha)));

        return color;
    }

    private double slideOffset(double amount, Line line) {
        Alignment effective = effectiveAlignment();
        if (effective == Alignment.Center) return 0;

        double distance = border.get() + line.slotWidth + ANIMATION_OUTSIDE_GAP;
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

    private static Comparator<Line> playerOrder() {
        return Comparator
            .comparingDouble((Line line) -> line.playerDistance)
            .thenComparing(line -> line.sortName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(line -> line.sortId)
            .thenComparing(line -> String.valueOf(line.key));
    }

    private Comparator<Line> sectionOrder() {
        Comparator<Line> byWidth = Comparator.comparingDouble((Line line) -> line.nameWidth);
        if (sortMode.get() != SortMode.Reverse) byWidth = byWidth.reversed();

        return byWidth
            .thenComparing(line -> line.sortName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(line -> line.sortId);
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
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

    private static boolean supportsDisplayPrefix() {
        String version = FabricLoader.getInstance().getModContainer("minecraft")
            .map(container -> container.getMetadata().getVersion().getFriendlyString())
            .orElse("");
        return version.startsWith("1.21.11") || version.startsWith("26.");
    }

    private static Method nameProtectGetName;
    private static boolean nameProtectMethodChecked;

    private static String applyNameProtect(String name) {
        Module module = Modules.get().get("name-protect");
        if (module == null) return name;

        if (!nameProtectMethodChecked) {
            nameProtectMethodChecked = true;
            try {
                nameProtectGetName = module.getClass().getMethod("getName", String.class);
            } catch (NoSuchMethodException ignored) {
                nameProtectGetName = null;
            }
        }
        if (nameProtectGetName == null) return name;

        try {
            Object result = nameProtectGetName.invoke(module, name);
            return result instanceof String ? (String) result : name;
        } catch (ReflectiveOperationException e) {
            return name;
        }
    }

    private static double cullDistanceSq(Entity entity) {
        return PlayerUtils.squaredDistanceToCamera(entity.getX(), entity.getY(), entity.getZ());
    }

    private static boolean isWithinCullRange(Entity entity, double rangeSq) {
        return cullDistanceSq(entity) <= rangeSq;
    }

    private static Color healthColor(double percentage) {
        if (percentage <= 0.333) return HEALTH_LOW;
        if (percentage <= 0.666) return HEALTH_MEDIUM;
        return HEALTH_HIGH;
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
        Default,
        Reverse
    }

    public enum DistanceColorMode {
        Gradient,
        Flat
    }

    private static final class TypeCount {
        final String name;
        final EntityType<?> type;
        int count;
        double nearestCullDistanceSq = Double.MAX_VALUE;

        private TypeCount(String name, EntityType<?> type) {
            this.name = name;
            this.type = type;
        }
    }

    private record ItemKey(Item item, String name) {
    }

    private static final class ItemCount {
        final String name;
        final ItemKey key;
        int count;
        double nearestDistance = Double.MAX_VALUE;
        double nearestCullDistanceSq = Double.MAX_VALUE;

        private ItemCount(String name, ItemKey key) {
            this.name = name;
            this.key = key;
        }
    }
}
