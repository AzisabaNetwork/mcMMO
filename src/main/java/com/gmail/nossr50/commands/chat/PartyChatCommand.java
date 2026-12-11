package com.gmail.nossr50.commands.chat;

import com.gmail.nossr50.commands.CommandManager;
import com.gmail.nossr50.datatypes.chat.ChatChannel;
import com.gmail.nossr50.datatypes.party.Party;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.util.text.StringUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * {@code /partychat} (permission {@code mcmmo.chat.partychat} in plugin.yml): toggles party chat,
 * or sends the arguments to it. The console names the party first.
 */
public class PartyChatCommand implements CommandExecutor {
    private final @NotNull mcMMO pluginRef;
    private final @NotNull CommandManager commandManager;

    public PartyChatCommand(@NotNull mcMMO pluginRef, @NotNull CommandManager commandManager) {
        this.pluginRef = pluginRef;
        this.commandManager = commandManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
            @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            processConsole(args);
            return true;
        }

        final McMMOPlayer mmoPlayer = commandManager.requireLoadedData(player);
        if (mmoPlayer == null || !commandManager.checkInParty(mmoPlayer)) {
            return true;
        }

        if (args.length == 0) {
            pluginRef.getChatManager().setOrToggleChatChannel(mmoPlayer, ChatChannel.PARTY);
        } else {
            pluginRef.getChatManager().processPlayerMessage(mmoPlayer, args, ChatChannel.PARTY);
        }
        return true;
    }

    private void processConsole(@NotNull String[] args) {
        if (args.length == 0) {
            mcMMO.p.getLogger().info("You cannot switch chat channels as console,"
                    + " please provide full arguments.");
        } else if (args.length == 1) {
            mcMMO.p.getLogger()
                    .severe("You need to specify a party name and then write a message afterwards.");
        } else {
            final Party targetParty = mcMMO.p.getPartyManager().getParty(args[0]);
            if (targetParty != null) {
                pluginRef.getChatManager()
                        .processConsoleMessage(StringUtils.buildStringAfterNthElement(args, 1),
                                targetParty);
            } else {
                mcMMO.p.getLogger().severe("A party with that name doesn't exist!");
            }
        }
    }
}
