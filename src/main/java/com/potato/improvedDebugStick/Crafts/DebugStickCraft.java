package com.potato.improvedDebugStick.Crafts;

import com.potato.improvedDebugStick.Main;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;

public class DebugStickCraft {
    private final Main main;

    public DebugStickCraft(Main main) {
        this.main = main;
    }

    public void register() {
        NamespacedKey key = new NamespacedKey(main, "debug_stick");
        ItemStack item = ItemStack.of(Material.DEBUG_STICK);

        ShapedRecipe recipe = new ShapedRecipe(key, item);

        recipe.shape(
                "D",
                "S",
                "P"
        );

        recipe.setIngredient('D', Material.DIAMOND);
        recipe.setIngredient('S', Material.STICK);
        recipe.setIngredient('P', Material.ENDER_PEARL);

        main.getServer().addRecipe(recipe);
    }
}
