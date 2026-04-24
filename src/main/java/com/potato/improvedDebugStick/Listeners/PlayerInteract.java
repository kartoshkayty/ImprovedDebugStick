package com.potato.improvedDebugStick.Listeners;

import com.potato.improvedDebugStick.Main;
import de.tr7zw.changeme.nbtapi.NBT;
import de.tr7zw.changeme.nbtapi.iface.ReadWriteNBT;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Slab;
import org.bukkit.craftbukkit.block.CraftBlock;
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
            return defaultPropertyIsBlocked(block);
        }

        ReadWriteNBT state = components.getCompound("minecraft:debug_stick_state");
        if (state == null) {
            return defaultPropertyIsBlocked(block);
        }

        NamespacedKey key = block.getType().getKey();
        String currentProperty = state.getString(key.toString());

        if (currentProperty == null || currentProperty.isBlank()) {
            return defaultPropertyIsBlocked(block);
        }

        return isBlockedProperty(block.getType(), currentProperty);
    }

    private boolean defaultPropertyIsBlocked(Block block) {
        BlockState state = ((CraftBlock) block).getNMS();
        Collection<Property<?>> properties = state.getProperties();
        Property<?> first = properties.stream().findFirst().orElse(null);

        if (first == null) {
            return false;
        }

        String name = first.getName();
        return isBlockedProperty(block.getType(), name);
    }

    private boolean isBlockedProperty(Material material, String property) {
        if (isBlockedProperty(property)) {
            return true;
        }

        Map<?, ?> blacklistItem = findByMaterial(material);
        if (blacklistItem == null) {
            return false;
        }

        List<?> blockedProps = (List<?>) blacklistItem.get("properties");
        return blockedProps.contains(property);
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
