package my.hud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class MyHud implements ClientModInitializer {
    static final String[] NAMES = {"Прицел", "Шляпа", "Круг прыжка", "Шлейф", "Эффект удара"};
    static final boolean[] ON = {true, true, true, true, true};
    private boolean wasOnGround = true;

    @Override
    public void onInitializeClient() {
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Меню My HUD", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.wasPressed()) client.setScreen(new Menu());
            effects(client);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && ON[4]) {
                for (int i = 0; i < 15; i++) {
                    world.addParticleClient(ParticleTypes.END_ROD,
                            entity.getX(), entity.getY() + 1, entity.getZ(),
                            (Math.random() - 0.5) * 0.3, Math.random() * 0.2,
                            (Math.random() - 0.5) * 0.3);
                }
            }
            return ActionResult.PASS;
        });

        HudElementRegistry.addLast(Identifier.of("myhud", "hud"), (ctx, tick) -> crosshair(ctx));
    }

    private void effects(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.isPaused()) return;
        double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
        DustParticleEffect color = new DustParticleEffect(0x55FFFF, 0.6f);

        boolean onGround = mc.player.isOnGround();
        if (ON[2] && wasOnGround && !onGround && mc.player.getVelocity().y > 0) {
            ring(mc, color, x, y + 0.1, z, 1.0, 40);
        }
        wasOnGround = onGround;

        if (ON[3] && mc.player.getVelocity().horizontalLengthSquared() > 0.003) {
            spawn(mc, color, x, y + 0.3, z);
        }

        if (ON[1] && !mc.options.getPerspective().isFirstPerson() && mc.player.age % 3 == 0) {
            double top = y + mc.player.getHeight();
            for (int i = 0; i < 4; i++) {
                ring(mc, color, x, top + i * 0.1, z, 0.6 - i * 0.17, 20 - i * 5);
            }
        }
    }

    private void ring(MinecraftClient mc, ParticleEffect p, double x, double y, double z,
                      double radius, int count) {
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count;
            spawn(mc, p, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius);
        }
    }

    private void spawn(MinecraftClient mc, ParticleEffect p, double x, double y, double z) {
        mc.world.addParticleClient(p, x, y, z, 0, 0, 0);
    }

    private void crosshair(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!ON[0] || mc.player == null || mc.options.hudHidden
                || !mc.options.getPerspective().isFirstPerson()) return;
        int cx = ctx.getScaledWindowWidth() / 2;
        int cy = ctx.getScaledWindowHeight() / 2;
        int c = 0xFF55FFFF;
        ctx.fill(cx - 8, cy, cx - 3, cy + 1, c);
        ctx.fill(cx + 4, cy, cx + 9, cy + 1, c);
        ctx.fill(cx, cy - 8, cx + 1, cy - 3, c);
        ctx.fill(cx, cy + 4, cx + 1, cy + 9, c);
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
