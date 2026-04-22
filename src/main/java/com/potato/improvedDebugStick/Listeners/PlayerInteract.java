package com.potato.improvedDebugStick.Listeners;

import com.potato.improvedDebugStick.Main;
import de.tr7zw.changeme.nbtapi.NBT;
import de.tr7zw.changeme.nbtapi.iface.ReadWriteNBT;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Slab;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PlayerInteract implements Listener {
    private final Main main;

    public  PlayerInteract(Main main) {
        this.main = main;
    }

    @EventHandler
    public void onEvent(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action.isLeftClick()) return;

        ItemStack item = event.getItem();
        Block block = event.getClickedBlock();

        if (block == null || item == null || item.getType() != Material.DEBUG_STICK) return;

        boolean deny = isBlockedBlock(block) || isWaterlogged(item, block);
        if (deny) {
            String message = Optional.ofNullable(main.getConfig().getString("message")).orElse("<red>Вы не можете этого сделать!</red>");
            Component parsed = MiniMessage.miniMessage().deserialize(message);

            Player player = event.getPlayer();

            player.sendMessage(parsed);
            event.setCancelled(true);

            return;
        }

        boolean isSlab = handleSlab(block);
        if (isSlab) {
            event.setCancelled(true);
        }
    }

    private boolean handleSlab(Block block) {
        if (!(block.getBlockData() instanceof Slab slab)) {
            return false;
        }

        List<Slab.Type> allowedTypes = new ArrayList<>();

        allowedTypes.add(Slab.Type.TOP);
        allowedTypes.add(Slab.Type.BOTTOM);

        int index = allowedTypes.indexOf(slab.getType());
        int nextIndex = (index + 1) % allowedTypes.size();

        slab.setType(allowedTypes.get(nextIndex));
        block.setBlockData(slab);

        return true;
    }

    private boolean isBlockedBlock(Block block) {
        List<String> raw = main.getConfig().getStringList("blacklist");

        for (String blockLike : raw) {
            try {
                Material parsed = Material.valueOf(blockLike);
                if (parsed != block.getType()) continue;

                return true;
            } catch (IllegalArgumentException _ignored) {
                main.getLogger().info(blockLike + " is not a material!");
            }
        }

        return false;
    }

    private boolean isWaterlogged(ItemStack item, Block block) {
        ReadWriteNBT nbt = NBT.itemStackToNBT(item);
        ReadWriteNBT stick = nbt.getCompound("components");
        if (stick == null) {
            return false;
        }

        ReadWriteNBT state = stick.getCompound("minecraft:debug_stick_state");
        if (state == null) {
            return false;
        }

        NamespacedKey key = block.getType().getKey();
        String currentProperty = state.getString(key.toString());

        if (currentProperty == null) {
            return false;
        }

        return currentProperty.equals("waterlogged");
    }
}
