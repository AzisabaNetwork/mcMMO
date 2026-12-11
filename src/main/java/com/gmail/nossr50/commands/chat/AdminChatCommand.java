package com.gmail.nossr50.commands.chat;

import com.gmail.nossr50.commands.CommandManager;
import com.gmail.nossr50.datatypes.chat.ChatChannel;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.mcMMO;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * {@code /adminchat} (permission {@code mcmmo.chat.adminchat} in plugin.yml): toggles admin chat,
 * or sends the arguments to it.
 */
public class AdminChatCommand implements CommandExecutor {
    private final @NotNull mcMMO pluginRef;
    private final @NotNull CommandManager commandManager;

    public AdminChatCommand(@NotNull mcMMO pluginRef, @NotNull CommandManager commandManager) {
        this.pluginRef = pluginRef;
        this.commandManager = commandManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
            @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            if (args.length == 0) {
                mcMMO.p.getLogger().info("You cannot switch chat channels as console,"
                        + " please provide full arguments.");
            } else {
                pluginRef.getChatManager().processConsoleMessage(args);
            }
            return true;
        }

        final McMMOPlayer mmoPlayer = commandManager.requireLoadedData(player);
        if (mmoPlayer == null || !commandManager.checkAdmin(player)) {
            return true;
        }

        if (args.length == 0) {
            pluginRef.getChatManager().setOrToggleChatChannel(mmoPlayer, ChatChannel.ADMIN);
        } else {
            pluginRef.getChatManager().processPlayerMessage(mmoPlayer, args, ChatChannel.ADMIN);
        }
        return true;
    }
}
