package osama.invsee;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class InvseeMod implements ClientModInitializer {
    private static final int TOTEM_SLOT = 4; // Hotbar 5
    private static final int RADIUS = 6;
    private static final float LOW_HEALTH = 6.0f; // 3 Herzen

    @Override
    public void onInitializeClient() {
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.invsee_makro.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_T, KeyMapping.Category.MISC));

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            if (client.options.keyChat.saveString().equals("key.keyboard.t")) {
                client.options.keyChat.setKey(InputConstants.UNKNOWN);
                KeyMapping.resetMapping();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) invsee(client);
            autoTotem(client);
        });
    }

    private void autoTotem(Minecraft client) {
        if (client.player == null || client.level == null || client.screen != null) return;
        var inv = client.player.getInventory();
        if (!inv.getItem(TOTEM_SLOT).is(Items.TOTEM_OF_UNDYING)) return;
        if (inv.getSelectedSlot() == TOTEM_SLOT) return;
        if (danger(client)) inv.setSelectedSlot(TOTEM_SLOT);
    }

    private boolean danger(Minecraft client) {
        Player p = client.player;
        if (p.getHealth() <= LOW_HEALTH) return true;
        if (!client.level.getEntitiesOfClass(EndCrystal.class, p.getBoundingBox().inflate(RADIUS)).isEmpty()) return true;
        BlockPos c = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-RADIUS, -RADIUS, -RADIUS), c.offset(RADIUS, RADIUS, RADIUS))) {
            BlockState s = client.level.getBlockState(pos);
            if (s.is(Blocks.RESPAWN_ANCHOR) && s.getValue(RespawnAnchorBlock.CHARGE) > 0) return true;
        }
        return false;
    }

    private void invsee(Minecraft client) {
        if (client.player == null || client.level == null) return;
        Vec3 start = client.player.getEyePosition();
        Vec3 end = start.add(client.player.getViewVector(1.0f).scale(64));
        Player target = null;
        double best = Double.MAX_VALUE;
        for (Player other : client.level.players()) {
            if (other == client.player) continue;
            var hit = other.getBoundingBox().inflate(0.3).clip(start, end);
            if (hit.isPresent() && start.distanceToSqr(hit.get()) < best) {
                best = start.distanceToSqr(hit.get());
                target = other;
            }
        }
        if (target != null) {
            client.player.connection.sendCommand("invsee " + target.getGameProfile().name());
        }
    }
}
