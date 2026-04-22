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
import java.util.*;
import java.util.List;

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

        setInitialItemNBT(item, block);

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

    private void setInitialItemNBT(ItemStack item, Block block) {
        NBT.modifyComponents(item, (nbt) -> {
            ReadWriteNBT state = nbt.getOrCreateCompound("minecraft:debug_stick_state");

            Map<?, ?> bList = findByMaterial(block.getType());
            if (bList == null) return;

            List<?> pList = (List<?>) bList.get("properties");
            if (pList.isEmpty()) return;

            String key = block.getType().getKey().toString();
            String existValue = state.getString(key);

            if (!existValue.isBlank()) return;

            String value = (String) pList.stream().findFirst().orElse(null);
            assert value != null;

            state.setString(key, value);
        });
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
        Map<?, ?> item = findByMaterial(block.getType());
        if (item == null) {
            return false;
        }

        return (boolean) item.get("deny_block");
    }

    private boolean hasBlockedProperties(ItemStack item, Block block) {
        ReadWriteNBT nbt = NBT.itemStackToNBT(item);
        ReadWriteNBT components = nbt.getCompound("components");
        if (components == null) {
            return false;
        }

        ReadWriteNBT state = components.getCompound("minecraft:debug_stick_state");
        if (state == null) {
            return false;
        }

        NamespacedKey key = block.getType().getKey();
        String currentProperty = state.getString(key.toString());

        if (currentProperty == null) {
            return false;
        }

        boolean globalBlocked = isBlockedProperty(currentProperty);

        if (globalBlocked) {
            return true;
        }

        Map<?, ?> blacklistItem = findByMaterial(block.getType());
        if (blacklistItem == null) {
            return false;
        }

        List<?> denyProperties = (List<?>) blacklistItem.get("properties");
        return denyProperties.contains(currentProperty);
    }

    private boolean isBlockedProperty(String property) {
        List<String> blacklist = main.getConfig().getStringList("properties_blacklist");

        for (String blockedProperty : blacklist) {
            if (!blockedProperty.equals(property)) continue;
            return true;
        }

        return false;
    }

    private Map<?, ?> findByMaterial(Material material) {
        List<Map<?, ?>> blacklist = main.getConfig().getMapList("blacklist");

        for (Map<?, ?> item : blacklist) {
            String rawMaterial = (String) item.get("material");
            if (!rawMaterial.equals(material.toString())) continue;

            return item;
        }

        return null;
    }
}
