package com.naruto.chakra;

import com.naruto.NarutoPlugin;
import com.naruto.clan.ClanManager;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ChakraManager {
    private final NarutoPlugin plugin;
    private final Map<UUID, Long> chakra = new ConcurrentHashMap<>();
    private ScheduledTask regenTask;
    
    private final long maxChakra;
    private final long regenPerSecond;
    private final long dojutsuCostPerSecond;
    
    public ChakraManager(NarutoPlugin plugin) {
        this.plugin = plugin;
        this.maxChakra = plugin.getConfig().getLong("chakra.max", 10000000000L);
        this.regenPerSecond = plugin.getConfig().getLong("chakra.regen-per-second", 100000000L);
        this.dojutsuCostPerSecond = plugin.getConfig().getLong("costs.dojutsu-per-second", 50000000L);
    }
    
    public void initPlayer(UUID uuid) {
        chakra.put(uuid, getMaxChakra(uuid));
    }
    
    public void cleanupPlayer(UUID uuid) {
        chakra.remove(uuid);
    }
    
    public long getChakra(UUID uuid) {
        return chakra.getOrDefault(uuid, 0L);
    }
    
    public boolean hasChakra(UUID uuid, long amount) {
        return getChakra(uuid) >= amount;
    }
    
    public long getMaxChakra(UUID uuid) {
        long max = maxChakra;
        ClanManager cm = plugin.getClanManager();
        if (cm != null && cm.getClan(uuid) == ClanManager.Clan.UZUMAKI) {
            max = (long) (max * (1.0 + plugin.getConfig().getDouble("clans.uzumaki-chakra-bonus", 0.3)));
        }
        return max;
    }
    
    public long getRegenRate(UUID uuid) {
        long rate = regenPerSecond;
        ClanManager cm = plugin.getClanManager();
        if (cm != null && cm.getClan(uuid) == ClanManager.Clan.NARA) {
            rate = (long) (rate * (1.0 + plugin.getConfig().getDouble("clans.nara-regen-bonus", 0.2)));
        }
        return rate;
    }
    
    public boolean consumeChakra(UUID uuid, long amount) {
        if (plugin.getTransformManager() != null && plugin.getTransformManager().isGodMode(uuid)) {
            return true;
        }
        
        long current = getChakra(uuid);
        if (current < amount) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&9[Chakra] &cKhông đủ Chakra!"));
            }
            return false;
        }
        
        chakra.put(uuid, current - amount);
        return true;
    }
    
    public void addChakra(UUID uuid, long amount) {
        long current = getChakra(uuid);
        long max = getMaxChakra(uuid);
        chakra.put(uuid, Math.min(max, current + amount));
    }
    
    public void setChakra(UUID uuid, long amount) {
        chakra.put(uuid, amount);
    }
    
    public void emptyChakra(UUID uuid) {
        chakra.put(uuid, 0L);
    }
    
    private void sendActionBar(Player player, UUID uuid) {
        long current = getChakra(uuid);
        long max = getMaxChakra(uuid);
        
        int barLength = 20;
        double ratio = (double) current / (double) max;
        int filled = (int) Math.round(ratio * barLength);
        filled = Math.max(0, Math.min(barLength, filled));
        
        StringBuilder barBuilder = new StringBuilder();
        for (int i = 0; i < filled; i++) barBuilder.append("█");
        String filledPart = barBuilder.toString();
        barBuilder.setLength(0);
        for (int i = filled; i < barLength; i++) barBuilder.append("░");
        String emptyPart = barBuilder.toString();
        
        TextColor barColor;
        if (ratio > 0.5) {
            barColor = NamedTextColor.GREEN;
        } else if (ratio > 0.25) {
            barColor = NamedTextColor.YELLOW;
        } else {
            barColor = NamedTextColor.RED;
        }
        
        Component actionBar;
        if (plugin.getTransformManager() != null && plugin.getTransformManager().isGodMode(uuid)) {
            actionBar = Component.text("⚡ Chakra ", NamedTextColor.GOLD)
                .append(Component.text("[", NamedTextColor.GRAY))
                .append(Component.text("████████████████████", NamedTextColor.LIGHT_PURPLE))
                .append(Component.text("]", NamedTextColor.GRAY))
                .append(Component.text(" ∞ / ∞", NamedTextColor.AQUA));
        } else {
            actionBar = Component.text("⚡ Chakra ", NamedTextColor.GOLD)
                .append(Component.text("[", NamedTextColor.GRAY))
                .append(Component.text(filledPart, barColor))
                .append(Component.text(emptyPart, NamedTextColor.DARK_GRAY))
                .append(Component.text("]", NamedTextColor.GRAY))
                .append(Component.text(String.format(" %,d / %,d", current, max), NamedTextColor.AQUA));
        }
        
        player.sendActionBar(actionBar);
    }
    
    public void startRegenLoop() {
        regenTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            for (UUID uuid : chakra.keySet()) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null && player.isOnline() && NarutoPlugin.isNaruto(player)) {
                    long rate = getRegenRate(uuid);
                    addChakra(uuid, rate);
                    
                    if (plugin.getDojutsuManager() != null && plugin.getDojutsuManager().isDojutsuActive(uuid)) {
                        consumeChakra(uuid, dojutsuCostPerSecond);
                    }
                    
                    player.getScheduler().run(plugin, t -> {
                        sendActionBar(player, uuid);
                        
                        org.bukkit.inventory.ItemStack chest = player.getInventory().getChestplate();
                        boolean isAkatsuki = false;
                        if (chest != null && chest.hasItemMeta()) {
                            org.bukkit.NamespacedKey key = new org.bukkit.NamespacedKey(plugin, "naruto_weapon");
                            String weaponType = chest.getItemMeta().getPersistentDataContainer().get(key, org.bukkit.persistence.PersistentDataType.STRING);
                            if ("AKATSUKI_CLOAK".equals(weaponType)) {
                                isAkatsuki = true;
                                player.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SPEED, 40, 1, false, false));
                            }
                        }
                        final boolean finalIsAkatsuki = isAkatsuki;
                        try {
                            org.bukkit.scoreboard.Scoreboard board = player.getScoreboard();
                            org.bukkit.scoreboard.Team team = board.getTeam("akatsuki");
                            if (team == null) {
                                team = board.registerNewTeam("akatsuki");
                                team.setOption(org.bukkit.scoreboard.Team.Option.NAME_TAG_VISIBILITY, org.bukkit.scoreboard.Team.OptionStatus.NEVER);
                            }
                            if (finalIsAkatsuki) {
                                if (!team.hasEntry(player.getName())) team.addEntry(player.getName());
                            } else {
                                if (team.hasEntry(player.getName())) team.removeEntry(player.getName());
                            }
                        } catch (Exception e) {
                        }
                    }, null);
                }
            }
        }, 20L, 20L);
    }
    
    public void showBossBar(Player player) {
        sendActionBar(player, player.getUniqueId());
    }
    
    public void hideBossBar(Player player) {
    }
    
    public void cancelAllTasks() {
        if (regenTask != null && !regenTask.isCancelled()) {
            regenTask.cancel();
        }
    }
}
