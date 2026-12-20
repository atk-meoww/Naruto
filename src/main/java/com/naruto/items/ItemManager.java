package com.naruto.items;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class ItemManager {
    
    public static final String KEY_WEAPON = "naruto_weapon";
    public static final String KEY_CONTRACT = "naruto_contract";
    
    public static ItemStack createKunai(org.bukkit.plugin.Plugin plugin) {
        ItemStack item = new ItemStack(Material.SNOWBALL, 16);
        ItemMeta meta = item.getItemMeta();
        
        meta.displayName(Component.text("Kunai Khởi Nổ").color(NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Ném ra sẽ phát nổ khi chạm đất hoặc mục tiêu.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        
        NamespacedKey key = new NamespacedKey(plugin, KEY_WEAPON);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, "KUNAI");
        
        item.setItemMeta(meta);
        return item;
    }
    
    public static ItemStack createSamehada(org.bukkit.plugin.Plugin plugin) {
        ItemStack item = new ItemStack(Material.NETHERITE_SWORD, 1);
        ItemMeta meta = item.getItemMeta();
        
        meta.displayName(Component.text("Samehada").color(NamedTextColor.BLUE).decoration(TextDecoration.ITALIC, false));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Thanh đại đao hút Chakra của làng Sương Mù.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Hút năng lượng sống của mọi mục tiêu trúng đòn,").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("hồi 50 Triệu Chakra cho người sử dụng.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Nếu mục tiêu là Ninja, mục tiêu sẽ bị trừ 50 Triệu Chakra.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        
        NamespacedKey key = new NamespacedKey(plugin, KEY_WEAPON);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, "SAMEHADA");
        
        item.setItemMeta(meta);
        return item;
    }
    public static ItemStack createHiraishin(org.bukkit.plugin.Plugin plugin) {
        ItemStack item = new ItemStack(Material.SNOWBALL, 1);
        ItemMeta meta = item.getItemMeta();
        
        meta.displayName(Component.text("⚡ Kunai Phi Lôi Thần").color(NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Ném ra để đặt Dấu ấn Phi Lôi Thần.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Dùng /naruto hiraishin để dịch chuyển tức thì!").color(NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        
        NamespacedKey key = new NamespacedKey(plugin, KEY_WEAPON);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, "HIRAISHIN");
        
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack createAkatsukiCloak(org.bukkit.plugin.Plugin plugin) {
        ItemStack item = new ItemStack(Material.LEATHER_CHESTPLATE, 1);
        org.bukkit.inventory.meta.LeatherArmorMeta meta = (org.bukkit.inventory.meta.LeatherArmorMeta) item.getItemMeta();
        
        meta.displayName(Component.text("☁ Áo Choàng Akatsuki").color(NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        meta.setColor(org.bukkit.Color.RED);
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Trang phục của tổ chức lính đánh thuê nguy hiểm nhất.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Tác dụng: Ẩn tên (Nametag) và Tăng Tốc Độ.").color(NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        
        NamespacedKey key = new NamespacedKey(plugin, KEY_WEAPON);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, "AKATSUKI_CLOAK");
        
        item.setItemMeta(meta);
        return item;
    }
    
    public static ItemStack createGunbai(org.bukkit.plugin.Plugin plugin) {
        ItemStack item = new ItemStack(Material.IRON_HOE, 1);
        ItemMeta meta = item.getItemMeta();
        
        meta.displayName(Component.text("💨 Quạt Ba Tiêu (Gunbai)").color(NamedTextColor.WHITE).decoration(TextDecoration.ITALIC, false));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Vũ khí huyền thoại của Uchiha Madara.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Chuột Phải: Tạo khiên gió trong 2 giây, phản lại 100%").color(NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("sát thương và hất văng kẻ địch (Uchiha Reflection).").color(NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        
        NamespacedKey key = new NamespacedKey(plugin, KEY_WEAPON);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, "GUNBAI");
        
        item.setItemMeta(meta);
        return item;
    }
    
    public static ItemStack createKubikiribocho(org.bukkit.plugin.Plugin plugin) {
        ItemStack item = new ItemStack(Material.IRON_SWORD, 1);
        ItemMeta meta = item.getItemMeta();
        
        meta.displayName(Component.text("🩸 Đao Phủ Đầu (Kubikiribocho)").color(NamedTextColor.DARK_RED).decoration(TextDecoration.ITALIC, false));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Thanh đại đao không bao giờ mẻ của Thất Kiếm Làng Sương Mù.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Chém trúng mục tiêu sẽ tự động hút máu để phục hồi độ bền.").color(NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Gây hiệu ứng Chảy Máu liên tục cho mục tiêu.").color(NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        
        NamespacedKey key = new NamespacedKey(plugin, KEY_WEAPON);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, "KUBIKIRIBOCHO");
        
        item.setItemMeta(meta);
        return item;
    }
    
    public static ItemStack createKusanagi(org.bukkit.plugin.Plugin plugin) {
        ItemStack item = new ItemStack(Material.IRON_SWORD, 1);
        ItemMeta meta = item.getItemMeta();
        
        meta.displayName(Component.text("⚡ Kiếm Kusanagi").color(NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Thanh kiếm được truyền luồng sét Chidori.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Tỉ lệ giật sét kẻ địch, gây Tê Liệt (Slowness cao).").color(NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        
        NamespacedKey key = new NamespacedKey(plugin, KEY_WEAPON);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, "KUSANAGI");
        
        item.setItemMeta(meta);
        return item;
    }
    
    public static ItemStack createContractGamabunta(org.bukkit.plugin.Plugin plugin) {
        ItemStack item = new ItemStack(Material.PAPER, 1);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("📜 Khế Ước Triệu Hồi: Gamabunta").color(NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Cầm trên tay và Click Chuột Phải để ký kết.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Yêu cầu hy sinh 50% Máu Tối Đa.").color(NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        NamespacedKey key = new NamespacedKey(plugin, KEY_CONTRACT);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, "GAMABUNTA");
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack createContractGedoMazo(org.bukkit.plugin.Plugin plugin) {
        ItemStack item = new ItemStack(Material.PAPER, 1);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("📜 Khế Ước Triệu Hồi: Ngoại Đạo Ma Tượng").color(NamedTextColor.DARK_PURPLE).decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Cầm trên tay và Click Chuột Phải để ký kết.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Yêu cầu hy sinh 50% Máu Tối Đa.").color(NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        NamespacedKey key = new NamespacedKey(plugin, KEY_CONTRACT);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, "GEDOMAZO");
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack createContractKatsuyu(org.bukkit.plugin.Plugin plugin) {
        ItemStack item = new ItemStack(Material.PAPER, 1);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("📜 Khế Ước Triệu Hồi: Katsuyu").color(NamedTextColor.LIGHT_PURPLE).decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Cầm trên tay và Click Chuột Phải để ký kết.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Yêu cầu hy sinh 50% Máu Tối Đa.").color(NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        NamespacedKey key = new NamespacedKey(plugin, KEY_CONTRACT);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, "KATSUYU");
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack createContractManda(org.bukkit.plugin.Plugin plugin) {
        ItemStack item = new ItemStack(Material.PAPER, 1);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("📜 Khế Ước Triệu Hồi: Manda").color(NamedTextColor.DARK_GREEN).decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Cầm trên tay và Click Chuột Phải để ký kết.").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Yêu cầu hy sinh 50% Máu Tối Đa.").color(NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        NamespacedKey key = new NamespacedKey(plugin, KEY_CONTRACT);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, "MANDA");
        item.setItemMeta(meta);
        return item;
    }
}
