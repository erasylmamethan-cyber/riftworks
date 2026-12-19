package com.riftworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.riftworks.item.GunTier;
import com.riftworks.net.C2SSetRiftTarget;
import com.riftworks.net.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Окно ввода координат и выбора измерения для второго конца портала. */
public class RiftTargetScreen extends Screen {

    private static final String[] DIMENSION_IDS = {
            "minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"
    };
    private static final String[] DIMENSION_KEYS = {
            "riftworks.dim.overworld", "riftworks.dim.nether", "riftworks.dim.end"
    };

    private final GunTier tier;
    private final BlockPos origin;

    private EditBox xField;
    private EditBox yField;
    private EditBox zField;
    private Button dimensionButton;
    private int dimensionIndex;
    private Component error = Component.empty();

    public RiftTargetScreen(GunTier tier, BlockPos origin) {
        super(Component.translatable("riftworks.screen.title"));
        this.tier = tier;
        this.origin = origin;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = this.height / 2 - 56;

        this.xField = this.addRenderableWidget(
                new EditBox(this.font, cx - 100, top + 16, 60, 20, Component.literal("X")));
        this.yField = this.addRenderableWidget(
                new EditBox(this.font, cx - 30, top + 16, 60, 20, Component.literal("Y")));
        this.zField = this.addRenderableWidget(
                new EditBox(this.font, cx + 40, top + 16, 60, 20, Component.literal("Z")));

        this.xField.setValue(String.valueOf(this.origin.getX()));
        this.yField.setValue(String.valueOf(this.origin.getY()));
        this.zField.setValue(String.valueOf(this.origin.getZ()));

        for (EditBox box : new EditBox[]{this.xField, this.yField, this.zField}) {
            box.setMaxLength(10);
            box.setFilter(RiftTargetScreen::isNumeric);
        }

        this.dimensionButton = this.addRenderableWidget(new Button(cx - 100, top + 56, 200, 20,
                this.dimensionLabel(), button -> {
            this.dimensionIndex = (this.dimensionIndex + 1) % DIMENSION_IDS.length;
            button.setMessage(this.dimensionLabel());
        }));
        this.dimensionButton.active = this.tier.allowsCrossDimension();

        this.addRenderableWidget(new Button(cx - 100, top + 86, 96, 20,
                Component.translatable("riftworks.screen.open"), button -> this.confirm()));

        this.addRenderableWidget(new Button(cx + 4, top + 86, 96, 20,
                Component.translatable("gui.cancel"), button -> this.onClose()));

        this.setInitialFocus(this.xField);
    }

    private static boolean isNumeric(String value) {
        if (value.isEmpty() || value.equals("-")) {
            return true;
        }
        try {
            Integer.parseInt(value);
            return true;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private Component dimensionLabel() {
        return Component.translatable("riftworks.screen.dimension",
                Component.translatable(DIMENSION_KEYS[this.dimensionIndex]));
    }

    private void confirm() {
        Integer x = parse(this.xField.getValue());
        Integer y = parse(this.yField.getValue());
        Integer z = parse(this.zField.getValue());

        if (x == null || y == null || z == null) {
            this.error = Component.translatable("riftworks.screen.error_numbers")
                    .withStyle(ChatFormatting.RED);
            return;
        }

        ModNetwork.CHANNEL.sendToServer(
                new C2SSetRiftTarget(new BlockPos(x, y, z), DIMENSION_IDS[this.dimensionIndex]));
        this.onClose();
    }

    private static Integer parse(String value) {
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(pose);

        int cx = this.width / 2;
        int top = this.height / 2 - 56;

        drawCenteredString(pose, this.font, this.title, cx, top - 6, 0xFFFFFF);
        drawCenteredString(pose, this.font,
                Component.translatable("riftworks.screen.hint").withStyle(ChatFormatting.GRAY),
                cx, top + 42, 0xAAAAAA);

        if (!this.tier.allowsCrossDimension()) {
            drawCenteredString(pose, this.font,
                    Component.translatable("riftworks.screen.locked").withStyle(ChatFormatting.RED),
                    cx, top + 78, 0xFF5555);
        }

        if (this.error != Component.empty()) {
            drawCenteredString(pose, this.font, this.error, cx, top + 112, 0xFF5555);
        }

        super.render(pose, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
