package com.naruto.jutsu;

import com.naruto.NarutoPlugin;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ContractManager {
    private final NarutoPlugin plugin;
    private final File file;
    private final YamlConfiguration config;

    public ContractManager(NarutoPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "contracts.yml");
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create contracts.yml!");
            }
        }
        this.config = YamlConfiguration.loadConfiguration(file);
    }

    public boolean hasContract(UUID uuid, String summonType) {
        if (!config.contains(uuid.toString())) {
            return false;
        }
        List<String> contracts = config.getStringList(uuid.toString());
        return contracts.contains(summonType.toUpperCase());
    }

    public void signContract(Player player, String summonType) {
        UUID uuid = player.getUniqueId();
        List<String> contracts = config.getStringList(uuid.toString());
        if (contracts == null) {
            contracts = new ArrayList<>();
        }
        
        if (!contracts.contains(summonType.toUpperCase())) {
            contracts.add(summonType.toUpperCase());
            config.set(uuid.toString(), contracts);
            save();
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &aBạn đã ký Khế Ước Triệu Hồi với: &e" + getSummonName(summonType)));
        }
    }
    
    private String getSummonName(String type) {
        return switch (type.toUpperCase()) {
            case "GAMABUNTA" -> "Gamabunta (Cóc Đại Nhân)";
            case "GEDOMAZO" -> "Ngoại Đạo Ma Tượng";
            case "KATSUYU" -> "Katsuyu (Ốc Sên Hồi Máu)";
            case "MANDA" -> "Manda (Rắn Chúa)";
            default -> type;
        };
    }

    public void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save contracts.yml!");
        }
    }
}
