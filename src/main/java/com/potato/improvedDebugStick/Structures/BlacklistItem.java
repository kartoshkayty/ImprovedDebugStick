package com.potato.improvedDebugStick.Structures;

import org.bukkit.Material;

import java.util.List;

public record BlacklistItem(String material, boolean deny_block, List<String> properties) {
}