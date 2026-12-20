package com.naruto.rank;

import com.naruto.NarutoPlugin;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class RankManager {

    private final NarutoPlugin plugin;
    private final Map<UUID, Rank> playerRanks = new ConcurrentHashMap<>();
    private final File file;
    private final YamlConfiguration config;

    public enum Rank {
        ACADEMY("Học Viện", 0, 20.0, 0.1),
        GENIN("Hạ Nhẫn", 500_000_000L, 24.0, 0.1),
        CHUNIN("Trung Nhẫn", 2_000_000_000L, 28.0, 0.1),
        JONIN("Thượng Nhẫn", 5_000_000_000L, 32.0, 0.12),
        KAGE("Kage", 10_000_000_000L, 40.0, 0.14);

        private final String displayName;
        private final long cost;
        private final double maxHealth;
        private final double speed;

        Rank(String displayName, long cost, double maxHealth, double speed) {
            this.displayName = displayName;
            this.cost = cost;
            this.maxHealth = maxHealth;
            this.speed = speed;
        }

        public String getDisplayName() { return displayName; }
        public long getCost() { return cost; }
        public double getMaxHealth() { return maxHealth; }
        public double getSpeed() { return speed; }
    }

    public RankManager(NarutoPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "ranks.yml");
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        this.config = YamlConfiguration.loadConfiguration(file);
    }

    public Rank getRank(UUID uuid) {
        return playerRanks.getOrDefault(uuid, Rank.ACADEMY);
    }

    public void initPlayer(Player player) {
        UUID uuid = player.getUniqueId();
        if (config.contains(uuid.toString())) {
            String rankStr = config.getString(uuid.toString());
            try {
                playerRanks.put(uuid, Rank.valueOf(rankStr));
            } catch (IllegalArgumentException e) {
                playerRanks.put(uuid, Rank.ACADEMY);
            }
        } else {
            playerRanks.put(uuid, Rank.ACADEMY);
        }
        applyPassiveBuffs(player);
    }

    public void cleanupPlayer(Player player) {
        UUID uuid = player.getUniqueId();
        if (playerRanks.containsKey(uuid)) {
            config.set(uuid.toString(), playerRanks.get(uuid).name());
            playerRanks.remove(uuid);
            saveData();
        }
    }

    public void saveData() {
        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void applyPassiveBuffs(Player player) {
        if (!NarutoPlugin.isNaruto(player)) return;
        Rank rank = getRank(player.getUniqueId());
        
        AttributeInstance hp = player.getAttribute(Attribute.MAX_HEALTH);
        if (hp != null) {
            hp.setBaseValue(rank.getMaxHealth());
        }
        
        AttributeInstance spd = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (spd != null) {
            spd.setBaseValue(rank.getSpeed());
        }
    }

    public void rankUp(Player player) {
        if (!NarutoPlugin.isNaruto(player)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn không phải là Nhẫn Giả hợp lệ!"));
            return;
        }

        Rank current = getRank(player.getUniqueId());
        Rank next = null;
        switch (current) {
            case ACADEMY: next = Rank.GENIN; break;
            case GENIN: next = Rank.CHUNIN; break;
            case CHUNIN: next = Rank.JONIN; break;
            case JONIN: next = Rank.KAGE; break;
            case KAGE:
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aBạn đã đạt cấp bậc cao nhất (Kage)!"));
                return;
        }

        if (next != null) {
            long cost = next.getCost();
            if (plugin.getChakraManager().hasChakra(player.getUniqueId(), cost)) {
                plugin.getChakraManager().consumeChakra(player.getUniqueId(), cost);
                playerRanks.put(player.getUniqueId(), next);
                applyPassiveBuffs(player);
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&a&lTHĂNG CẤP! &fBạn đã thăng lên cấp bậc &e" + next.getDisplayName() + "&f!"));
                saveData();
            } else {
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn cần &e" + cost + " Chakra &cđể thăng lên " + next.getDisplayName() + "!"));
            }
        }
    }
}
