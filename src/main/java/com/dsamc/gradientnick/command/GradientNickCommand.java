package com.dsamc.gradientnick.command;

import com.dsamc.gradientnick.GradientNickPlugin;
import com.dsamc.gradientnick.service.NicknameService;
import com.dsamc.gradientnick.service.NicknameService.ApplyResult;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class GradientNickCommand implements CommandExecutor, TabCompleter {
    private final GradientNickPlugin plugin;
    private final NicknameService nicknameService;

    public GradientNickCommand(GradientNickPlugin plugin, NicknameService nicknameService) {
        this.plugin = plugin;
        this.nicknameService = nicknameService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender, label);
            return true;
        }

        String subCommand = args[0].toLowerCase(Locale.ROOT);
        return switch (subCommand) {
            case "set" -> handleSet(sender, label, args);
            case "raw" -> handleRaw(sender, label, args);
            case "clear", "remove", "reset" -> handleClear(sender, args);
            case "list" -> handleList(sender);
            case "preview" -> handlePreview(sender, args);
            case "previewraw" -> handlePreviewRaw(sender, args);
            case "reload" -> handleReload(sender);
            default -> {
                sendHelp(sender, label);
                yield true;
            }
        };
    }

    private boolean handleSet(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(color("&cOnly players can use /" + label + " set."));
            return true;
        }

        if (!player.hasPermission("gradientnick.use")) {
            sender.sendMessage(color(plugin.getConfig().getString("messages.no-permission", "&cYou do not have permission.")));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(color("&cUsage: /" + label + " set <gradient> [nickname]"));
            return true;
        }

        String gradientId = args[1];
        String nickname = args.length >= 3 ? String.join(" ", slice(args, 2)) : player.getName();
        ApplyResult result = nicknameService.apply(player, gradientId, nickname, true);
        sender.sendMessage(color(result.message()));
        return true;
    }

    private boolean handleRaw(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(color("&cOnly players can use /" + label + " raw."));
            return true;
        }

        if (!player.hasPermission("gradientnick.use")) {
            sender.sendMessage(color(plugin.getConfig().getString("messages.no-permission", "&cYou do not have permission.")));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(color("&cUsage: /" + label + " raw <formatted nickname>"));
            return true;
        }

        String nickname = String.join(" ", slice(args, 1));
        ApplyResult result = nicknameService.applyRaw(player, nickname, true);
        sender.sendMessage(color(result.message()));
        return true;
    }

    private boolean handleClear(CommandSender sender, String[] args) {
        if (args.length >= 2) {
            if (!sender.hasPermission("gradientnick.admin")) {
                sender.sendMessage(color(plugin.getConfig().getString("messages.no-permission", "&cYou do not have permission.")));
                return true;
            }

            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(color(plugin.getConfig().getString("messages.player-not-found", "&cThat player is not online.")));
                return true;
            }

            nicknameService.clear(target);
            sender.sendMessage(color(plugin.getConfig().getString("messages.cleared-other", "&aCleared &f%player%&a's gradient nickname.")
                .replace("%player%", target.getName())));
            target.sendMessage(color(plugin.getConfig().getString("messages.cleared", "&eYour gradient nickname was cleared.")));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(color("&cConsole must specify a player: /gradientnick clear <player>"));
            return true;
        }

        if (!player.hasPermission("gradientnick.use")) {
            sender.sendMessage(color(plugin.getConfig().getString("messages.no-permission", "&cYou do not have permission.")));
            return true;
        }

        nicknameService.clear(player);
        sender.sendMessage(color(plugin.getConfig().getString("messages.cleared", "&eYour gradient nickname was cleared.")));
        return true;
    }

    private boolean handleList(CommandSender sender) {
        List<String> gradients = nicknameService.getGradientIds();
        sender.sendMessage(color("&6Available gradients: &f" + String.join("&7, &f", gradients)));
        sender.sendMessage(color("&7Use &f/gradientnick set <gradient> [nickname]&7 or hook that command into DeluxeMenus."));
        return true;
    }

    private boolean handlePreview(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(color("&cUsage: /gradientnick preview <gradient> [text]"));
            return true;
        }

        String gradientId = args[1];
        String text = args.length >= 3 ? String.join(" ", slice(args, 2)) : sender.getName();
        String preview = nicknameService.preview(gradientId, text);
        sender.sendMessage(color(preview));
        return true;
    }

    private boolean handlePreviewRaw(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(color("&cUsage: /gradientnick previewraw <formatted nickname>"));
            return true;
        }

        String text = String.join(" ", slice(args, 1));
        sender.sendMessage(color(nicknameService.previewRaw(text)));
        return true;
    }

    private boolean handleReload(CommandSender sender) {
        if (!sender.hasPermission("gradientnick.reload")) {
            sender.sendMessage(color(plugin.getConfig().getString("messages.no-permission", "&cYou do not have permission.")));
            return true;
        }

        plugin.reloadConfig();
        nicknameService.reload();
        sender.sendMessage(color(plugin.getConfig().getString("messages.reloaded", "&aGradientNick config reloaded.")));
        return true;
    }

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage(color("&6GradientNick commands"));
        sender.sendMessage(color("&e/" + label + " list &7- show available gradients"));
        sender.sendMessage(color("&e/" + label + " set <gradient> [nickname] &7- apply a gradient nickname"));
        sender.sendMessage(color("&e/" + label + " raw <formatted nickname> &7- apply a preformatted nickname"));
        sender.sendMessage(color("&e/" + label + " clear [player] &7- clear a gradient nickname"));
        sender.sendMessage(color("&e/" + label + " preview <gradient> [text] &7- preview a style"));
        sender.sendMessage(color("&e/" + label + " previewraw <formatted nickname> &7- preview a preformatted nickname"));
        if (sender.hasPermission("gradientnick.reload")) {
            sender.sendMessage(color("&e/" + label + " reload &7- reload the config"));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filter(List.of("set", "raw", "clear", "list", "preview", "previewraw", "reload"), args[0]);
        }

        if (args.length == 2 && ("set".equalsIgnoreCase(args[0]) || "preview".equalsIgnoreCase(args[0]))) {
            return filter(nicknameService.getGradientIds(), args[1]);
        }

        if (args.length == 2 && "clear".equalsIgnoreCase(args[0]) && sender.hasPermission("gradientnick.admin")) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()), args[1]);
        }

        return Collections.emptyList();
    }

    private List<String> filter(List<String> options, String input) {
        String lowered = input.toLowerCase(Locale.ROOT);
        return options.stream()
            .filter(option -> option.toLowerCase(Locale.ROOT).startsWith(lowered))
            .collect(Collectors.toList());
    }

    private List<String> slice(String[] input, int from) {
        List<String> values = new ArrayList<>();
        for (int i = from; i < input.length; i++) {
            values.add(input[i]);
        }
        return values;
    }

    private String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input);
    }
}
