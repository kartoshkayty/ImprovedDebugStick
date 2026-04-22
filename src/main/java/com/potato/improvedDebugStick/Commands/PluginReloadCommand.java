package com.potato.improvedDebugStick.Commands;

import com.potato.improvedDebugStick.Main;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.jspecify.annotations.NullMarked;

@NullMarked
public class PluginReloadCommand implements BasicCommand {
    private final Main main;

    public PluginReloadCommand(Main main) {
        this.main = main;
    }

    public String name() {
        return "reload";
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        main.reloadConfig();
        source.getSender().sendMessage(Component.text("Конфигурация успешно перезагружена!", TextColor.color(0x008000)));
    }

    @Override
    public String permission() {
        return "improveddebugstick.reload";
    }
}
