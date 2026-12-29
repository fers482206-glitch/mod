package dev.pvphud;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class PvpHud implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "PvP HUD: меню", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Hud.tick(mc);
            while (menu.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(new MenuScreen());
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("pvphud", "hud"), Hud::render);
    }
}
