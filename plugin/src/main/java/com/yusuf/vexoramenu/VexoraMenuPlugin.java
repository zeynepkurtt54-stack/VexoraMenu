package com.yusuf.vexoramenu;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class VexoraMenuPlugin extends JavaPlugin implements Listener {

    private static final Component MENU_TITLE = Component.text("VexoraNetwork Ayarlar", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD);

    private final Set<UUID> tpaAutoDeny = new HashSet<>();
    private final Set<UUID> tpaDisabled = new HashSet<>();
    private final Set<UUID> chatMuted = new HashSet<>();

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("ayarlar")) {
            return false;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Bu komut sadece oyuncular icindir.", NamedTextColor.RED));
            return true;
        }
        openMenu(player);
        return true;
    }

    private void openMenu(Player player) {
        UUID uuid = player.getUniqueId();
        Inventory inv = Bukkit.createInventory(null, 27, MENU_TITLE);

        inv.setItem(11, makeItem(
                tpaAutoDeny.contains(uuid) ? Material.RED_DYE : Material.LIME_DYE,
                "TPA Oto Reddet",
                tpaAutoDeny.contains(uuid) ? "Durum: ACIK (Gelenler otomatik reddedilir)" : "Durum: KAPALI"
        ));

        inv.setItem(13, makeItem(
                tpaDisabled.contains(uuid) ? Material.BARRIER : Material.ENDER_PEARL,
                "TPA Istekleri",
                tpaDisabled.contains(uuid) ? "Durum: KAPALI (Kimse TPA atamaz)" : "Durum: ACIK"
        ));

        inv.setItem(15, makeItem(
                chatMuted.contains(uuid) ? Material.GRAY_DYE : Material.PAPER,
                "Sohbeti Kapat",
                chatMuted.contains(uuid) ? "Durum: KAPALI (Sohbet gizli)" : "Durum: ACIK"
        ));

        player.openInventory(inv);
    }

    private ItemStack makeItem(Material material, String name, String loreText) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.AQUA, TextDecoration.BOLD));
        meta.lore(List.of(Component.text(loreText, NamedTextColor.GRAY)));
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!event.getView().title().equals(MENU_TITLE)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        UUID uuid = player.getUniqueId();
        switch (event.getRawSlot()) {
            case 11 -> {
                toggle(tpaAutoDeny, uuid);
                player.sendMessage(Component.text("TPA Oto Reddet: " + (tpaAutoDeny.contains(uuid) ? "ACIK" : "KAPALI"), NamedTextColor.LIGHT_PURPLE));
                openMenu(player);
            }
            case 13 -> {
                toggle(tpaDisabled, uuid);
                player.sendMessage(Component.text("TPA Istekleri: " + (tpaDisabled.contains(uuid) ? "KAPALI" : "ACIK"), NamedTextColor.LIGHT_PURPLE));
                openMenu(player);
            }
            case 15 -> {
                toggle(chatMuted, uuid);
                player.sendMessage(Component.text("Sohbet: " + (chatMuted.contains(uuid) ? "KAPALI" : "ACIK"), NamedTextColor.LIGHT_PURPLE));
                openMenu(player);
            }
            default -> {
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTpaCommand(PlayerCommandPreprocessEvent event) {
        String msg = event.getMessage().toLowerCase();
        if (!msg.startsWith("/tpa ") && !msg.startsWith("/tpahere ")) {
            return;
        }
        String[] parts = event.getMessage().split("\\s+");
        if (parts.length < 2) {
            return;
        }
        Player target = Bukkit.getPlayerExact(parts[1]);
        if (target == null) {
            return;
        }

        UUID targetId = target.getUniqueId();
        if (tpaDisabled.contains(targetId)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Component.text(target.getName() + " TPA isteklerini kapatti.", NamedTextColor.RED));
        } else if (tpaAutoDeny.contains(targetId)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Component.text(target.getName() + " TPA isteklerini otomatik reddediyor.", NamedTextColor.RED));
            target.sendMessage(Component.text(event.getPlayer().getName() + " TPA istegi otomatik reddedildi.", NamedTextColor.YELLOW));
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        event.viewers().removeIf(audience -> audience instanceof Player p && chatMuted.contains(p.getUniqueId()));
    }

    private void toggle(Set<UUID> set, UUID uuid) {
        if (!set.add(uuid)) {
            set.remove(uuid);
        }
    }
}
