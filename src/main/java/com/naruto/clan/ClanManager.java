package com.naruto.clan;

import com.naruto.NarutoPlugin;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ClanManager {
    public enum Clan {
        UCHIHA("Uchiha", "&c"),
        UZUMAKI("Uzumaki", "&6"),
        HYUGA("Hyuga", "&f"),
        SENJU("Senju", "&2"),
        NARA("Nara", "&8"),
        AKIMICHI("Akimichi", "&e"),
        YAMANAKA("Yamanaka", "&d"),
        KAGUYA("Kaguya", "&f"),
        OTSUTSUKI("Otsutsuki", "&f"),
        SABAKU("Sabaku", "&e");
        
        private final String displayName;
        private final String colorCode;
        
        Clan(String displayName, String colorCode) {
            this.displayName = displayName;
            this.colorCode = colorCode;
        }
        
        public String getDisplayName() { return displayName; }
        public String getColorCode() { return colorCode; }
    }
    
    private final NarutoPlugin plugin;
    private final Map<UUID, Clan> currentClan = new ConcurrentHashMap<>();
    
    private final org.bukkit.NamespacedKey HYUGA_ATTACK_SPEED_KEY;
    private final org.bukkit.NamespacedKey SENJU_HEALTH_KEY;
    private final org.bukkit.NamespacedKey AKIMICHI_KB_KEY;
    private final org.bukkit.NamespacedKey KAGUYA_ARMOR_KEY;
    
    public ClanManager(NarutoPlugin plugin) {
        this.plugin = plugin;
        this.HYUGA_ATTACK_SPEED_KEY = new org.bukkit.NamespacedKey(plugin, "hyuga_attack_speed");
        this.SENJU_HEALTH_KEY = new org.bukkit.NamespacedKey(plugin, "senju_health");
        this.AKIMICHI_KB_KEY = new org.bukkit.NamespacedKey(plugin, "akimichi_kb");
        this.KAGUYA_ARMOR_KEY = new org.bukkit.NamespacedKey(plugin, "kaguya_armor");
    }
    
    public void setClan(Player player, Clan clan) {
        Clan old = currentClan.get(player.getUniqueId());
        if (old != null) {
            removeModifiers(player, old);
        }
        currentClan.put(player.getUniqueId(), clan);
        applyModifiers(player, clan);
        
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
            "&6[Naruto] &fBạn đã chọn tộc " + clan.getColorCode() + clan.getDisplayName()
        ));
    }
    
    private void applyModifiers(Player player, Clan clan) {
        switch (clan) {
            case HYUGA:
                double speedBonus = plugin.getConfig().getDouble("clans.hyuga-attack-speed", 0.25);
                AttributeModifier hyugaMod = new AttributeModifier(
                    HYUGA_ATTACK_SPEED_KEY, 
                    speedBonus, 
                    AttributeModifier.Operation.ADD_SCALAR
                );
                if (player.getAttribute(Attribute.ATTACK_SPEED) != null) {
                    player.getAttribute(Attribute.ATTACK_SPEED).addModifier(hyugaMod);
                }
                break;
            case SENJU:
                double healthBonus = plugin.getConfig().getDouble("clans.senju-health", 0.20);
                AttributeModifier senjuMod = new AttributeModifier(
                    SENJU_HEALTH_KEY, 
                    healthBonus, 
                    AttributeModifier.Operation.ADD_SCALAR
                );
                if (player.getAttribute(Attribute.MAX_HEALTH) != null) {
                    player.getAttribute(Attribute.MAX_HEALTH).addModifier(senjuMod);
                }
                break;
            case AKIMICHI:
                double kbBonus = plugin.getConfig().getDouble("clans.akimichi-kb-resist", 0.50);
                AttributeModifier akimichiMod = new AttributeModifier(
                    AKIMICHI_KB_KEY, 
                    kbBonus, 
                    AttributeModifier.Operation.ADD_SCALAR
                );
                if (player.getAttribute(Attribute.KNOCKBACK_RESISTANCE) != null) {
                    player.getAttribute(Attribute.KNOCKBACK_RESISTANCE).addModifier(akimichiMod);
                }
                break;
            case KAGUYA:
                double armorBonus = plugin.getConfig().getDouble("clans.kaguya-armor", 10.0);
                AttributeModifier kaguyaMod = new AttributeModifier(
                    KAGUYA_ARMOR_KEY, 
                    armorBonus, 
                    AttributeModifier.Operation.ADD_NUMBER
                );
                if (player.getAttribute(Attribute.ARMOR) != null) {
                    player.getAttribute(Attribute.ARMOR).addModifier(kaguyaMod);
                }
                break;
            default:
                break;
        }
    }
    
    private void removeModifiers(Player player, Clan clan) {
        switch (clan) {
            case HYUGA:
                if (player.getAttribute(Attribute.ATTACK_SPEED) != null) {
                    player.getAttribute(Attribute.ATTACK_SPEED).getModifiers().stream()
                        .filter(mod -> mod.getKey().equals(HYUGA_ATTACK_SPEED_KEY))
                        .forEach(mod -> player.getAttribute(Attribute.ATTACK_SPEED).removeModifier(mod));
                }
                break;
            case SENJU:
                if (player.getAttribute(Attribute.MAX_HEALTH) != null) {
                    player.getAttribute(Attribute.MAX_HEALTH).getModifiers().stream()
                        .filter(mod -> mod.getKey().equals(SENJU_HEALTH_KEY))
                        .forEach(mod -> player.getAttribute(Attribute.MAX_HEALTH).removeModifier(mod));
                }
                break;
            case AKIMICHI:
                if (player.getAttribute(Attribute.KNOCKBACK_RESISTANCE) != null) {
                    player.getAttribute(Attribute.KNOCKBACK_RESISTANCE).getModifiers().stream()
                        .filter(mod -> mod.getKey().equals(AKIMICHI_KB_KEY))
                        .forEach(mod -> player.getAttribute(Attribute.KNOCKBACK_RESISTANCE).removeModifier(mod));
                }
                break;
            case KAGUYA:
                if (player.getAttribute(Attribute.ARMOR) != null) {
                    player.getAttribute(Attribute.ARMOR).getModifiers().stream()
                        .filter(mod -> mod.getKey().equals(KAGUYA_ARMOR_KEY))
                        .forEach(mod -> player.getAttribute(Attribute.ARMOR).removeModifier(mod));
                }
                break;
            default:
                break;
        }
    }
    
    public Clan getClan(UUID uuid) {
        return currentClan.get(uuid);
    }
    
    public boolean isUchiha(UUID uuid) {
        Clan c = getClan(uuid);
        return c == Clan.UCHIHA || c == Clan.OTSUTSUKI;
    }
    
    public boolean isUzumaki(UUID uuid) {
        Clan c = getClan(uuid);
        return c == Clan.UZUMAKI || c == Clan.OTSUTSUKI;
    }
    
    public boolean isHyuga(UUID uuid) {
        Clan c = getClan(uuid);
        return c == Clan.HYUGA || c == Clan.OTSUTSUKI;
    }
    
    public boolean isSenju(UUID uuid) {
        Clan c = getClan(uuid);
        return c == Clan.SENJU || c == Clan.OTSUTSUKI;
    }
    
    public boolean isKaguya(UUID uuid) {
        Clan c = getClan(uuid);
        return c == Clan.KAGUYA || c == Clan.OTSUTSUKI;
    }
    
    public boolean isNara(UUID uuid) {
        Clan c = getClan(uuid);
        return c == Clan.NARA || c == Clan.OTSUTSUKI;
    }
    
    public boolean isAkimichi(UUID uuid) {
        Clan c = getClan(uuid);
        return c == Clan.AKIMICHI || c == Clan.OTSUTSUKI;
    }
    
    public boolean isYamanaka(UUID uuid) {
        Clan c = getClan(uuid);
        return c == Clan.YAMANAKA || c == Clan.OTSUTSUKI;
    }
    
    public boolean isSabaku(UUID uuid) {
        Clan c = getClan(uuid);
        return c == Clan.SABAKU || c == Clan.OTSUTSUKI;
    }
    
    
    public void cleanupPlayer(Player player) {
        Clan clan = currentClan.remove(player.getUniqueId());
        if (clan != null) {
            removeModifiers(player, clan);
        }
    }
}
