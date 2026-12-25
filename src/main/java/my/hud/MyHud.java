package my.hud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;

public class MyHud implements ClientModInitializer {
    static final String[] NAMES = {"FPS", "Координаты", "CPS", "Броня"};
    static final boolean[] ON = {true, true, true, true};
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private boolean wasPressed;

    @Override
    public void onInitializeClient() {
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Меню My HUD", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.wasPressed()) client.setScreen(new Menu());
        });

        HudElementRegistry.addLast(Identifier.of("myhud", "hud"), (ctx, tick) -> render(ctx));
    }

    private void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        long now = System.currentTimeMillis();
        boolean pressed = mc.options.attackKey.isPressed();
        if (pressed && !wasPressed) clicks.add(now);
        wasPressed = pressed;
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();

        int y = 5;
        if (ON[0]) y = line(ctx, "FPS: " + mc.getCurrentFps(), y);
        if (ON[1]) y = line(ctx, "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY()
                + " " + mc.player.getBlockZ() + " (" + mc.player.getHorizontalFacing().asString() + ")", y);
        if (ON[2]) y = line(ctx, "CPS: " + clicks.size(), y);
        if (ON[3]) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (EquipmentSlot slot : slots) {
                ItemStack item = mc.player.getEquippedStack(slot);
                if (item.isEmpty() || !item.isDamageable()) continue;
                int left = item.getMaxDamage() - item.getDamage();
                y = line(ctx, item.getName().getString() + ": " + left, y);
            }
        }
    }

    private int line(DrawContext ctx, String text, int y) {
        ctx.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, text, 5, y, 0xFF55FFFF);
        return y + 11;
    }

    static class Menu extends Screen {
        Menu() { super(Text.literal("My HUD")); }

        @Override
        protected void init() {
            for (int i = 0; i < NAMES.length; i++) {
                int n = i;
                addDrawableChild(ButtonWidget.builder(label(n), button -> {
                    ON[n] = !ON[n];
                    button.setMessage(label(n));
                }).dimensions(width / 2 - 75, 40 + i * 24, 150, 20).build());
            }
        }

        private static Text label(int n) {
            return Text.literal(NAMES[n] + (ON[n] ? ": вкл" : ": выкл"));
        }

        @Override
        public boolean shouldPause() { return false; }
    }
}
