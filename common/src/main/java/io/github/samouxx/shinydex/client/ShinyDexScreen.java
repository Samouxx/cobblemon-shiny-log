package io.github.samouxx.shinydex.client;

import com.cobblemon.mod.common.api.pokeball.PokeBalls;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.client.gui.PokemonGuiUtilsKt;
import com.cobblemon.mod.common.client.gui.ProfileTransformType;
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState;
import com.cobblemon.mod.common.entity.PoseType;
import com.cobblemon.mod.common.pokeball.PokeBall;
import com.cobblemon.mod.common.pokemon.RenderablePokemon;
import com.cobblemon.mod.common.pokemon.Species;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import io.github.samouxx.shinydex.DexPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.slf4j.Logger;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

public class ShinyDexScreen extends Screen {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int COLS = 6;
    private static final int ROWS = 2;
    private static final int CELL_W = 46;
    private static final int CELL_H = 62;
    private static final int MODEL_H = 40;
    private static final int WIDTH = COLS * CELL_W + 16;
    private static final int HEIGHT = 36 + ROWS * (CELL_H + 2) + 22;
    private static final int TEXT = 0xFF111827;
    private static final int LABEL = 0xFF6B7280;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private static final float DATE_SCALE = 0.6F;
    // The tilt of Cobblemon's own summary screen: 13 degrees down, 35 to the side
    private static final Quaternionf ROTATION = new Quaternionf().rotationXYZ((float) Math.toRadians(13), (float) Math.toRadians(35), 0);

    private final DexPayload dex;
    private final List<DexPayload.Entry> entries;
    private final int species;
    // One per visible cell, kept between frames so each model's animation keeps playing
    private final FloatingState[] states = new FloatingState[COLS * ROWS];
    private int page;
    private boolean modelsFailed;
    private Button previous;
    private Button next;

    public ShinyDexScreen(DexPayload dex) {
        super(Component.translatable("cobblemon_shiny_dex.title"));
        this.dex = dex;
        // Newest first; the ones owned before the mod was installed (no date) last
        this.entries = new ArrayList<>(dex.entries());
        this.entries.sort(Comparator.comparingLong(DexPayload.Entry::time).reversed());
        this.species = (int) dex.entries().stream().map(DexPayload.Entry::species).distinct().count();
        newStates();
    }

    private void newStates() {
        for (int i = 0; i < states.length; i++) {
            states[i] = new FloatingState();
        }
    }

    private int pages() {
        return Math.max(1, (entries.size() + states.length - 1) / states.length);
    }

    @Override
    protected void init() {
        int x = (width - WIDTH) / 2;
        int y = (height - HEIGHT) / 2 + HEIGHT - 20;
        previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> turn(-1)).bounds(x + 8, y, 20, 16).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), button -> turn(1)).bounds(x + WIDTH - 28, y, 20, 16).build());
    }

    private void turn(int delta) {
        page = Math.floorMod(page + delta, pages());
        newStates();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = (width - WIDTH) / 2;
        int y = (height - HEIGHT) / 2;
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, 0xFF1F2937);
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xFFF3F4F6);
        graphics.fill(x, y, x + WIDTH, y + 18, 0xFFB7791F);
        graphics.drawString(font, title, x + 8, y + 5, 0xFFFFFFFF);
        graphics.drawString(font, dex.name(), x + WIDTH - 8 - font.width(dex.name()), y + 5, 0xFFFFFFFF);
        Component summary = Component.translatable("cobblemon_shiny_dex.summary", entries.size(), species);
        graphics.drawString(font, summary, x + 8, y + 23, LABEL, false);

        if (entries.isEmpty()) {
            Component empty = Component.translatable("cobblemon_shiny_dex.empty");
            graphics.drawString(font, empty, x + (WIDTH - font.width(empty)) / 2, y + HEIGHT / 2, TEXT, false);
        }
        int first = page * states.length;
        DexPayload.Entry hovered = null;
        for (int i = 0; i < states.length && first + i < entries.size(); i++) {
            DexPayload.Entry entry = entries.get(first + i);
            int cellX = x + 8 + (i % COLS) * CELL_W;
            int cellY = y + 36 + (i / COLS) * (CELL_H + 2);
            graphics.fill(cellX + 1, cellY, cellX + CELL_W - 1, cellY + MODEL_H, 0xFFE5E7EB);
            Species dexSpecies = PokemonSpecies.INSTANCE.getByIdentifier(entry.species());
            drawPokemon(graphics, entry, dexSpecies, i, cellX + 1, cellY, CELL_W - 2, MODEL_H, partialTick);
            drawBall(graphics, entry, cellX + 2, cellY + 1);
            String name = font.plainSubstrByWidth(dexSpecies == null ? entry.species().getPath() : dexSpecies.getTranslatedName().getString(), CELL_W - 2);
            graphics.drawString(font, name, cellX + (CELL_W - font.width(name)) / 2, cellY + MODEL_H + 2, TEXT, false);
            String date = entry.time() == 0 ? "-" : DATE.format(Instant.ofEpochMilli(entry.time()));
            graphics.pose().pushPose();
            graphics.pose().scale(DATE_SCALE, DATE_SCALE, 1F);
            graphics.drawString(font, date, (int) ((cellX + (CELL_W - font.width(date) * DATE_SCALE) / 2) / DATE_SCALE), (int) ((cellY + MODEL_H + 12) / DATE_SCALE), LABEL, false);
            graphics.pose().popPose();
            if (mouseX >= cellX && mouseX < cellX + CELL_W && mouseY >= cellY && mouseY < cellY + CELL_H) {
                hovered = entry;
            }
        }

        previous.visible = next.visible = pages() > 1;
        Component pageText = Component.translatable("cobblemon_shiny_dex.page", page + 1, pages());
        if (pages() > 1) {
            graphics.drawString(font, pageText, x + (WIDTH - font.width(pageText)) / 2, y + HEIGHT - 16, LABEL, false);
        }
        // Not super.render: it would draw the buttons under our panel
        previous.render(graphics, mouseX, mouseY, partialTick);
        next.render(graphics, mouseX, mouseY, partialTick);
        if (hovered != null) {
            graphics.renderComponentTooltip(font, tooltip(hovered), mouseX, mouseY);
        }
    }

    /** Full name, ball and date-time of a shiny, shown on hover: the cell itself has room for little. */
    private static List<Component> tooltip(DexPayload.Entry entry) {
        Species dexSpecies = PokemonSpecies.INSTANCE.getByIdentifier(entry.species());
        PokeBall ball = PokeBalls.getPokeBall(entry.ball());
        List<Component> lines = new ArrayList<>();
        lines.add(dexSpecies == null ? Component.literal(entry.species().toString()) : dexSpecies.getTranslatedName());
        if (ball != null) {
            lines.add(ball.item().getDescription().copy().withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        lines.add(entry.time() == 0 ? Component.translatable("cobblemon_shiny_dex.no_date").withStyle(net.minecraft.ChatFormatting.GRAY)
                : Component.literal(DATE_TIME.format(Instant.ofEpochMilli(entry.time()))).withStyle(net.minecraft.ChatFormatting.GRAY));
        return lines;
    }

    private void drawBall(GuiGraphics graphics, DexPayload.Entry entry, int x, int y) {
        PokeBall ball = PokeBalls.getPokeBall(entry.ball());
        if (ball == null) {
            return;
        }
        PoseStack pose = graphics.pose();
        pose.pushPose();
        // Above the 3D model, at 3/4 of an item's usual size
        pose.translate(x, y, 300);
        pose.scale(0.625F, 0.625F, 1F);
        graphics.renderItem(new ItemStack(ball.item()), 0, 0);
        pose.popPose();
    }

    private void drawPokemon(GuiGraphics graphics, DexPayload.Entry entry, Species dexSpecies, int cell, int x, int y, int w, int h, float partialTick) {
        if (dexSpecies == null || modelsFailed) {
            return;
        }
        PoseStack pose = graphics.pose();
        graphics.enableScissor(x, y, x + w, y + h);
        pose.pushPose();
        try {
            pose.translate(x + w / 2.0, y + 2, 0);
            pose.scale(1.1F, 1.1F, 1.1F);
            PokemonGuiUtilsKt.drawProfilePokemon(new RenderablePokemon(dexSpecies, new HashSet<>(entry.aspects()), ItemStack.EMPTY),
                    pose, ROTATION, PoseType.PROFILE, states[cell], partialTick, 20F, ProfileTransformType.PROFILE, false,
                    1F, 1F, 1F, 1F, 0F, 0F, 13);
        } catch (RuntimeException | LinkageError e) {
            // A Cobblemon update changed its drawing code: show names only rather than crash the game
            modelsFailed = true;
            LOGGER.error("Cobblemon Shiny Dex could not draw a 3D Pokémon, showing names only", e);
        } finally {
            pose.popPose();
            graphics.disableScissor();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ShinyDexClient.KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // Keeps the models animated in singleplayer, where a pause screen would freeze them
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
