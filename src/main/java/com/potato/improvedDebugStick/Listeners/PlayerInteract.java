package com.potato.improvedDebugStick.Listeners;

import com.potato.improvedDebugStick.Main;
import com.potato.improvedDebugStick.Structures.BlacklistItem;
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
import java.util.Objects;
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

        boolean deny = isBlockedBlock(block) || hasBlockedProperties(item, block);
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
        List<BlacklistItem> raw = new ArrayList<>();
        main.getConfig().getList("blacklist", raw);

        for (BlacklistItem item : raw) {
            Material material = Material.getMaterial(item.material());
            if (material == null) {
                main.getLogger().info(item.material() + " is not material!");
                continue;
            }

            if (material == block.getType() && item.deny_block()) {
                return true;
            }
        }

        return false;
    }

    private boolean hasBlockedProperties(ItemStack item, Block block) {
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

        List<BlacklistItem> raw = new ArrayList<>();
        main.getConfig().getList("blacklist", raw);

        Optional<BlacklistItem> nullableBItem = raw
                .stream()
                .filter(
                        (o) -> Objects.equals(o.material(), block.getType().toString()))
                .findFirst();
        if (nullableBItem.isEmpty()) return false;

        BlacklistItem blacklistItem = nullableBItem.get();
        return blacklistItem.properties().contains(currentProperty);
    }
}
