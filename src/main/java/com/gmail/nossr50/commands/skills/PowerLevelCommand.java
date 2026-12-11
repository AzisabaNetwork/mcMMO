package com.gmail.nossr50.commands.skills;

import com.gmail.nossr50.commands.CommandManager;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.locale.LocaleLoader;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** {@code /mmopower} (permission {@code mcmmo.commands.mmopower} in plugin.yml). */
public class PowerLevelCommand implements CommandExecutor {
    private final @NotNull CommandManager commandManager;

    public PowerLevelCommand(@NotNull CommandManager commandManager) {
        this.commandManager = commandManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
            @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(LocaleLoader.getString("Commands.NoConsole"));
            return true;
        }

        final McMMOPlayer mmoPlayer = commandManager.requireLoadedData(player);
        if (mmoPlayer == null) {
            return true;
        }

        player.sendMessage(ChatColor.DARK_AQUA + "Your " + ChatColor.GOLD + "[mcMMO]"
                + ChatColor.DARK_AQUA + " power level is: " + ChatColor.GREEN
                + mmoPlayer.getPowerLevel());
        return true;
    }
}
