package com.kittytalentscompat.client;

import com.kittytalentscompat.integration.apotheosis.ApothecatData;
import com.kittytalentscompat.network.CompatNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Map;

/**
 * Custom Apotheosis Forging & Cat Ascension Menu made specifically for Kitty Talents cats.
 * Opened via Sneak + Right-Click on an owned cat with any Apotheosis rarity material (e.g. Godforged Pearl).
 *
 * <p>Allows ascending/rerolling the cat itself, reforging any individual piece (Weapon, Tool, Armor),
 * or reforging the cat's ENTIRE equipped gear set in one click using the required stack of rarity materials.</p>
 */
@OnlyIn(Dist.CLIENT)
public class ApothecatForgeScreen extends Screen {
    private static final String[] SLOT_NAMES = {"Weapon", "Tool", "Helmet", "Chestplate", "Leggings", "Boots"};
    private static final int PANEL_W = 310;
    private static final int PANEL_H = 248;

    private CompatNetwork.OpenForgePacket data;
    private int left, top;

    public ApothecatForgeScreen(CompatNetwork.OpenForgePacket data) {
        super(Component.literal("Apothecat Forge"));
        this.data = data;
    }

    public static void openOrRefresh(CompatNetwork.OpenForgePacket pkt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ApothecatForgeScreen open && open.data.catId == pkt.catId) {
            open.data = pkt;
            open.rebuildWidgets();
        } else {
            mc.setScreen(new ApothecatForgeScreen(pkt));
        }
    }

    @Override
    protected void init() {
        this.left = (this.width - PANEL_W) / 2;
        this.top = (this.height - PANEL_H) / 2;
        buildButtons();
    }

    private void buildButtons() {
        clearWidgets();
        int available = data.creative ? 999 : data.materialCount;

        // 1. Ascend / Reroll Cat button (top right of cat card)
        boolean hasProfile = !data.apothecatTag.isEmpty();
        Component catBtnLabel = Component.literal((hasProfile ? "Reroll Cat" : "Ascend Cat") + " (1)")
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(data.materialRarityRgb)));
        Button catBtn = Button.builder(catBtnLabel, b -> send(CompatNetwork.ForgeActionPacket.ACTION_ASCEND_CAT, -1))
                .bounds(left + PANEL_W - 104, top + 28, 94, 20)
                .build();
        catBtn.active = available >= 1;
        addRenderableWidget(catBtn);

        // 2. Individual Reforge buttons for all 6 gear slots
        int affixableTotal = 0;
        int gridTop = top + 106;
        for (int i = 0; i < 6; i++) {
            final int slot = i;
            if (data.gearAffixable[i]) affixableTotal++;
            int col = i % 2;
            int row = i / 2;
            int bx = left + 10 + col * 148 + 94;
            int by = gridTop + row * 34 + 6;
            Button slotBtn = Button.builder(Component.literal("Roll"), b -> send(CompatNetwork.ForgeActionPacket.ACTION_REFORGE_SLOT, slot))
                    .bounds(bx, by, 44, 18)
                    .build();
            slotBtn.active = data.gearAffixable[i] && available >= 1;
            addRenderableWidget(slotBtn);
        }

        // 3. Reforge ALL Equipped Gear batch button (consumes up to affixableTotal materials at once!)
        int batchCount = Math.min(affixableTotal, available);
        String allLabel = affixableTotal == 0
                ? "No Affixable Gear Equipped"
                : "Reforge All Gear (" + batchCount + " / " + affixableTotal + " " + data.materialRarityName + ")";
        Button allBtn = Button.builder(Component.literal(allLabel)
                        .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(affixableTotal > 0 && available > 0 ? data.materialRarityRgb : 0x888888)).withBold(true)),
                b -> send(CompatNetwork.ForgeActionPacket.ACTION_REFORGE_ALL, -1))
                .bounds(left + 10, top + PANEL_H - 32, PANEL_W - 76, 22)
                .build();
        allBtn.active = affixableTotal > 0 && available >= 1;
        addRenderableWidget(allBtn);

        // 4. Close button
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(left + PANEL_W - 60, top + PANEL_H - 32, 50, 22)
                .build());
    }

    private void send(int action, int slot) {
        CompatNetwork.sendToServer(new CompatNetwork.ForgeActionPacket(data.catId, action, slot, data.materialStack.copy()));
    }

    /** Drawn first in {@link #render}; 1.21 would draw it again, over the panel, from super.render. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(g);

        // Outer dark-amethyst Apothic frame + rarity-tinted accent border
        int accent = 0xFF000000 | data.materialRarityRgb;
        g.fill(left - 2, top - 2, left + PANEL_W + 2, top + PANEL_H + 2, accent);
        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xF015111D);

        // Header bar
        g.fill(left, top, left + PANEL_W, top + 22, 0xFF241B35);
        g.drawString(this.font, Component.literal("✦ Apothecat Forge — " + data.catName)
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(data.materialRarityRgb)).withBold(true)), left + 8, top + 7, 0xFFFFFF);

        // Material indicator in header right
        String matText = data.creative ? "∞" : ("×" + data.materialCount);
        int matW = this.font.width(matText);
        g.renderItem(data.materialStack, left + PANEL_W - 22 - matW - 4, top + 3);
        g.drawString(this.font, matText, left + PANEL_W - 8 - matW, top + 7, data.materialCount > 0 || data.creative ? 0xFFE6A8 : 0xFF6666);

        // Cat Ascension Card
        g.fill(left + 8, top + 26, left + PANEL_W - 8, top + 92, 0xCC1E172C);
        ApothecatData.Profile profile = ApothecatData.Profile.fromTag(data.apothecatTag);
        if (profile != null) {
            g.drawString(this.font, profile.headerComponent(data.breedName), left + 14, top + 31, 0xFFFFFF);
            int ay = top + 44;
            int idx = 0;
            for (Map.Entry<ApothecatData.Affix, Float> e : profile.affixes().entrySet()) {
                int ax = left + 14 + (idx % 2) * 96;
                int rowY = ay + (idx / 2) * 11;
                g.drawString(this.font, Component.literal("• " + e.getKey().format(e.getValue())).withStyle(ChatFormatting.AQUA), ax, rowY, 0xFFFFFF);
                idx++;
            }
            if (profile.isMythic()) {
                g.drawString(this.font, Component.literal("✦ " + profile.archetype().mythicTraitDesc).withStyle(ChatFormatting.GOLD),
                        left + 14, top + 79, 0xFFFFFF);
            } else {
                g.drawString(this.font, Component.literal("Ascend to Mythic to unlock " + profile.archetype().displayName + " trait")
                        .withStyle(ChatFormatting.GRAY), left + 14, top + 79, 0xAAAAAA);
            }
        } else {
            g.drawString(this.font, Component.literal(data.breedName + " (Not yet Apothic)").withStyle(ChatFormatting.GRAY), left + 14, top + 34, 0xCCCCCC);
            g.drawString(this.font, Component.literal("Ascend your cat to roll an Archetype + cat-native affixes!").withStyle(ChatFormatting.DARK_AQUA),
                    left + 14, top + 52, 0x88CCCC);
        }

        // Section divider
        g.drawString(this.font, Component.literal("Equipped Gear (Weapon, Tool & Armor)").withStyle(ChatFormatting.GOLD), left + 10, top + 96, 0xFFFFFF);

        // 6 Equipped Gear Cards (2 cols x 3 rows)
        ItemStack hovered = ItemStack.EMPTY;
        int gridTop = top + 106;
        for (int i = 0; i < 6; i++) {
            int col = i % 2;
            int row = i / 2;
            int x = left + 10 + col * 148;
            int y = gridTop + row * 34;
            g.fill(x, y, x + 142, y + 30, 0xCC211A30);
            ItemStack stack = data.gear[i];
            if (!stack.isEmpty()) {
                g.renderItem(stack, x + 4, y + 7);
                if (mouseX >= x + 4 && mouseX <= x + 20 && mouseY >= y + 7 && mouseY <= y + 23) {
                    hovered = stack;
                }
                String label = SLOT_NAMES[i];
                g.drawString(this.font, label, x + 24, y + 5, 0xE0E0E0);
                String rar = data.gearRarity[i].isEmpty() ? (data.gearAffixable[i] ? "No Affix" : "N/A") : data.gearRarity[i];
                int colRgb = data.gearRarity[i].isEmpty() ? 0x888888 : data.gearRarityRgb[i];
                g.drawString(this.font, rar, x + 24, y + 16, colRgb);
            } else {
                g.drawString(this.font, SLOT_NAMES[i], x + 8, y + 6, 0x666666);
                g.drawString(this.font, "Empty", x + 8, y + 17, 0x555555);
            }
        }

        super.render(g, mouseX, mouseY, partialTick);

        if (!hovered.isEmpty()) {
            g.renderTooltip(this.font, hovered, mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
