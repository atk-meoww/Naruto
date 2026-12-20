package com.naruto.menu;

import com.naruto.NarutoPlugin;
import com.naruto.dojutsu.DojutsuManager;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

public class NarutoMenu implements Listener {
    private final NarutoPlugin plugin;
    private final Set<Inventory> openMenus = Collections.newSetFromMap(new WeakHashMap<>());

    public NarutoMenu(NarutoPlugin plugin) {
        this.plugin = plugin;
    }

    private ItemStack createItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize(name));
            if (lore.length > 0) {
                meta.lore(List.of(lore).stream().map(l -> LegacyComponentSerializer.legacyAmpersand().deserialize(l)).toList());
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createGlowItem(Material material, String name, String... lore) {
        ItemStack item = createItem(material, name, lore);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void fillPane(Inventory inv) {
        ItemStack pane = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null) {
                inv.setItem(i, pane);
            }
        }
    }

    public void openHub(Player player) {
        player.getScheduler().run(plugin, task -> {
            Inventory inv = Bukkit.createInventory(null, 27, LegacyComponentSerializer.legacyAmpersand().deserialize("&6✦ Naruto Menu ✦"));
            inv.setItem(10, createItem(Material.NETHER_STAR, "&e⚔ Chọn Tộc", "&7Nhấp để chọn clan"));
            inv.setItem(12, createItem(Material.ENDER_EYE, "&d👁 Dojutsu"));
            inv.setItem(14, createItem(Material.BLAZE_POWDER, "&c⚡ Jutsu"));

            String clan = plugin.getClanManager().getClan(player.getUniqueId()) != null ? plugin.getClanManager().getClan(player.getUniqueId()).toString() : "Chưa chọn";
            String dojutsu = plugin.getDojutsuManager().getDojutsu(player.getUniqueId()) != null ? plugin.getDojutsuManager().getDojutsu(player.getUniqueId()).toString() : "NONE";
            long chakra = plugin.getChakraManager().getChakra(player.getUniqueId());
            inv.setItem(16, createItem(Material.BOOK, "&a📊 Trạng thái", "&7Tộc: &f" + clan, "&7Dojutsu: &f" + dojutsu, "&7Chakra: &f" + chakra));
            
            inv.setItem(22, createItem(Material.BARRIER, "&c✖ Đóng"));
            fillPane(inv);
            
            openMenus.add(inv);
            player.openInventory(inv);
        }, null);
    }

    public void openClanMenu(Player player) {
        player.getScheduler().run(plugin, task -> {
            Inventory inv = Bukkit.createInventory(null, 27, LegacyComponentSerializer.legacyAmpersand().deserialize("&6⚔ Chọn Tộc"));
            inv.setItem(10, createItem(Material.RED_WOOL, "&cUchiha", "&7+30% sát thương jutsu"));
            inv.setItem(11, createItem(Material.ORANGE_WOOL, "&6Uzumaki", "&7+30% Chakra tối đa"));
            inv.setItem(12, createItem(Material.WHITE_WOOL, "&fHyuga", "&7+25% tốc độ đánh"));
            inv.setItem(13, createItem(Material.GREEN_WOOL, "&2Senju", "&7+20% máu tối đa"));
            inv.setItem(14, createItem(Material.GRAY_WOOL, "&8Nara", "&7+20% hồi Chakra"));
            inv.setItem(15, createItem(Material.YELLOW_WOOL, "&eAkimichi", "&7+knockback resist, +15% melee"));
            inv.setItem(16, createItem(Material.PINK_WOOL, "&dYamanaka", "&7+50% tầm Byakugan"));
            inv.setItem(17, createItem(Material.BONE_BLOCK, "&fKaguya", "&7Sử dụng Cốt Độn"));
            inv.setItem(20, createItem(Material.NETHER_STAR, "&4Otsutsuki", "&7Thủy tổ Nhẫn giả", "&7Sử dụng mọi nhẫn thuật"));
            inv.setItem(21, createItem(Material.YELLOW_CONCRETE, "&eSabaku", "&7Điều khiển cát"));
            inv.setItem(22, createItem(Material.ARROW, "&7◀ Quay lại"));
            fillPane(inv);
            
            openMenus.add(inv);
            player.openInventory(inv);
        }, null);
    }

    public void openDojutsuMenu(Player player) {
        player.getScheduler().run(plugin, task -> {
            Inventory inv = Bukkit.createInventory(null, 27, LegacyComponentSerializer.legacyAmpersand().deserialize("&d👁 Dojutsu"));
            DojutsuManager.Dojutsu current = plugin.getDojutsuManager().getDojutsu(player.getUniqueId());
            
            if (current == DojutsuManager.Dojutsu.SHARINGAN) {
                inv.setItem(10, createGlowItem(Material.RED_STAINED_GLASS_PANE, "&cSharingan"));
            } else {
                inv.setItem(10, createItem(Material.RED_STAINED_GLASS_PANE, "&cSharingan"));
            }

            if (current == DojutsuManager.Dojutsu.SHARINGAN || current == DojutsuManager.Dojutsu.MANGEKYOU) {
                if (current == DojutsuManager.Dojutsu.MANGEKYOU) {
                    inv.setItem(11, createGlowItem(Material.MAGENTA_STAINED_GLASS_PANE, "&5Mangekyou Sharingan"));
                } else {
                    inv.setItem(11, createItem(Material.MAGENTA_STAINED_GLASS_PANE, "&5Mangekyou Sharingan"));
                }
            } else {
                inv.setItem(11, createItem(Material.GRAY_STAINED_GLASS_PANE, "&5Mangekyou Sharingan", "&7Yêu cầu: Sharingan"));
            }

            if (current == DojutsuManager.Dojutsu.BYAKUGAN) {
                inv.setItem(13, createGlowItem(Material.LIGHT_BLUE_STAINED_GLASS_PANE, "&bByakugan"));
            } else {
                inv.setItem(13, createItem(Material.LIGHT_BLUE_STAINED_GLASS_PANE, "&bByakugan"));
            }

            if (current == DojutsuManager.Dojutsu.RINNEGAN) {
                inv.setItem(15, createGlowItem(Material.PURPLE_STAINED_GLASS_PANE, "&5Rinnegan"));
            } else {
                inv.setItem(15, createItem(Material.PURPLE_STAINED_GLASS_PANE, "&5Rinnegan"));
            }
            
            if (current == DojutsuManager.Dojutsu.BYAKUGAN || current == DojutsuManager.Dojutsu.TENSEIGAN) {
                if (current == DojutsuManager.Dojutsu.TENSEIGAN) {
                    inv.setItem(14, createGlowItem(Material.CYAN_STAINED_GLASS_PANE, "&3Tenseigan"));
                } else {
                    inv.setItem(14, createItem(Material.CYAN_STAINED_GLASS_PANE, "&3Tenseigan"));
                }
            } else {
                inv.setItem(14, createItem(Material.GRAY_STAINED_GLASS_PANE, "&3Tenseigan", "&7Yêu cầu: Byakugan"));
            }
            
            if (current == DojutsuManager.Dojutsu.JOUGAN) {
                inv.setItem(16, createGlowItem(Material.LIGHT_BLUE_STAINED_GLASS_PANE, "&bJougan"));
            } else {
                inv.setItem(16, createItem(Material.LIGHT_BLUE_STAINED_GLASS_PANE, "&bJougan"));
            }
            
            if (current == DojutsuManager.Dojutsu.KETSURYUGAN) {
                inv.setItem(17, createGlowItem(Material.RED_STAINED_GLASS_PANE, "&cHuyết Long Nhãn"));
            } else {
                inv.setItem(17, createItem(Material.RED_STAINED_GLASS_PANE, "&cHuyết Long Nhãn"));
            }
            
            if (current == DojutsuManager.Dojutsu.RINNESHARINGAN) {
                inv.setItem(20, createGlowItem(Material.NETHER_STAR, "&4👁 Rinne Sharingan", "&7Cấp bậc Lục Đạo"));
            } else {
                inv.setItem(20, createItem(Material.NETHER_STAR, "&4👁 Rinne Sharingan", "&7Cấp bậc Lục Đạo"));
            }

            inv.setItem(4, createItem(Material.SPIDER_EYE, "&7Tắt Dojutsu (NONE)"));
            inv.setItem(22, createItem(Material.ARROW, "&7◀ Quay lại"));
            fillPane(inv);
            
            openMenus.add(inv);
            player.openInventory(inv);
        }, null);
    }

    public void openJutsuMenuPage1(Player player) {
        player.getScheduler().run(plugin, task -> {
            Inventory inv = Bukkit.createInventory(null, 54, LegacyComponentSerializer.legacyAmpersand().deserialize("&c⚡ Jutsu (Trang 1)"));
            
            inv.setItem(0, createItem(Material.FIRE_CHARGE, "&c🔥 Goukakyuu", "豪火球の術 | 500M Chakra"));
            inv.setItem(1, createItem(Material.FIRE_CHARGE, "&c🔥 Housenka", "鳳仙火の術 | 500M Chakra"));
            inv.setItem(2, createItem(Material.FEATHER, "&f💨 Phong Nhận", "風刃 | 500M Chakra"));
            inv.setItem(3, createItem(Material.PRISMARINE_SHARD, "&b🌊 Thủy Long Đạn", "水龍弾の術 | 500M Chakra"));
            inv.setItem(4, createItem(Material.GOLD_NUGGET, "&e⚡ Chidori", "千鳥 | 800M Chakra"));
            inv.setItem(5, createItem(Material.GOLD_INGOT, "&e⚡ Kirin", "麒麟 | 2.5B Chakra | ULTIMATE"));
            inv.setItem(6, createItem(Material.BRICK, "&6🏔 Tường Đất", "土流壁の術 | 500M Chakra"));
            inv.setItem(7, createItem(Material.SLIME_BALL, "&a🐸 Triệu Hồi", "口寄せの術 | Cần có Khế Ước | Dùng /naruto summon <gamabunta|gedomazo|katsuyu|manda>"));
            
            boolean isSabaku = plugin.getClanManager().isSabaku(player.getUniqueId());
            inv.setItem(9, isSabaku ? createItem(Material.SAND, "&e⏳ Quan Tài Cát", "砂縛柩 | Nhốt mục tiêu | Yêu cầu: Sabaku") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Sabaku"));
            inv.setItem(10, isSabaku ? createItem(Material.RED_SAND, "&4💀 Sa Bạo Tống Táng", "砂瀑送葬 | Bóp nát mục tiêu trong Quan Tài Cát | Yêu cầu: Sabaku") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Sabaku"));
            
            boolean isUzumaki = plugin.getClanManager().isUzumaki(player.getUniqueId());
            inv.setItem(18, isUzumaki ? createItem(Material.WIND_CHARGE, "&b🌀 Rasengan", "螺旋丸 | Hất tung | Yêu cầu: Uzumaki") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Uzumaki"));
            inv.setItem(19, isUzumaki ? createItem(Material.PHANTOM_MEMBRANE, "&b🌪 Rasenshuriken", "螺旋手裏剣 | Sát thương nổ | Yêu cầu: Uzumaki") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Uzumaki"));
            inv.setItem(20, isUzumaki ? createItem(Material.ZOMBIE_HEAD, "&e👥 Kage Bunshin", "影分身の術 | Triệu hồi 3 phân thân | Yêu cầu: Uzumaki") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Uzumaki"));
            inv.setItem(21, isUzumaki ? createItem(Material.WITHER_SKELETON_SKULL, "&8🌑 Bom Vĩ Thú", "尾獣玉 | Sát thương nổ diện rộng | Yêu cầu: Uzumaki") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Uzumaki"));
            inv.setItem(22, isUzumaki ? createGlowItem(Material.MAGMA_CREAM, "&6🦊 Kurama Chakra Mode", "九喇嘛モード | Siêu Tốc Độ, Siêu Hồi Phục | Yêu cầu: Uzumaki") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Uzumaki"));
            inv.setItem(23, isUzumaki ? createGlowItem(Material.REDSTONE, "&4🔴 Baryon Mode", "重粒子モード | Sát thương vật lý hủy diệt, Rút máu liên tục | Yêu cầu: Uzumaki") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Uzumaki"));
            
            boolean isSenju = plugin.getClanManager().isSenju(player.getUniqueId());
            inv.setItem(27, isSenju ? createItem(Material.OAK_LOG, "&2🐉 Mộc Long", "木遁・木龍の術 | Trói & Hút Chakra | Yêu cầu: Senju") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Senju"));
            inv.setItem(28, isSenju ? createItem(Material.OAK_LEAVES, "&2🌳 Thụ Giới Giáng Lâm", "木遁秘術・樹界降誕 | Rừng cây | Yêu cầu: Senju") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Senju"));
            inv.setItem(29, isSenju ? createItem(Material.RED_CONCRETE, "&4⛩ Minh Thần Môn", "明神門 | Triệu hồi cổng phong ấn | Yêu cầu: Senju") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Senju"));
            inv.setItem(30, isSenju ? createItem(Material.SKELETON_SKULL, "&7💀 Uế Thổ Chuyển Sinh", "穢土転生 | Triệu hồi người chết | Yêu cầu: Senju") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Senju"));
            
            boolean isHyuga = plugin.getClanManager().isHyuga(player.getUniqueId());
            inv.setItem(36, isHyuga ? createItem(Material.SHIELD, "&f🛡 Hồi Thiên", "八卦掌回天 | Vô địch & Đẩy lùi | Yêu cầu: Hyuga") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Hyuga"));
            inv.setItem(37, isHyuga ? createItem(Material.QUARTZ, "&f👊 Bát Quái 64 Chưởng", "八卦六十四掌 | Phong ấn Chakra | Yêu cầu: Hyuga") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Hyuga"));
            
            boolean isUchiha = plugin.getClanManager().isUchiha(player.getUniqueId());
            inv.setItem(45, isUchiha ? createItem(Material.MAGMA_BLOCK, "&c🔥 Hào Hỏa Diệt Khước", "火遁・豪火滅却 | Biển lửa | Yêu cầu: Uchiha") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Uchiha"));
            inv.setItem(46, isUchiha ? createItem(Material.FEATHER, "&8🐦 Phân Thân Quạ", "烏分身の術 | Ảo thuật bỏ trốn | Yêu cầu: Uchiha") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Uchiha"));
            
            inv.setItem(49, createItem(Material.ARROW, "&7◀ Về Menu Chính"));
            inv.setItem(53, createItem(Material.ARROW, "&aTrang Tiếp Theo ▶"));
            fillPane(inv);
            
            openMenus.add(inv);
            player.openInventory(inv);
        }, null);
    }
    
    public void openJutsuMenuPage2(Player player) {
        player.getScheduler().run(plugin, task -> {
            Inventory inv = Bukkit.createInventory(null, 54, LegacyComponentSerializer.legacyAmpersand().deserialize("&c⚡ Bí Thuật & Nhãn Thuật (Trang 2)"));
            
            inv.setItem(0, createItem(Material.BLAZE_ROD, "&c🔥 Bát Môn Độn Giáp", "八門遁甲 | Kích hoạt cửa 1 (Dùng lệnh để chọn cửa)"));
            inv.setItem(1, createItem(Material.ARROW, "&e⚡ Phi Lôi Thần", "飛雷神の術 | Đưa bạn đến Kunai đã đánh dấu"));
            inv.setItem(2, createItem(Material.SOUL_CAMPFIRE, "&b👻 Thi Quỷ Phong Tận", "屍鬼封尽 | Đổi mạng với kẻ thù"));
            inv.setItem(3, createItem(Material.WITHER_ROSE, "&5☯ Nguyền Ấn", "呪印術 | Trạng thái 1 & 2 | Tăng sức mạnh, cho phép bay"));
            
            DojutsuManager.Dojutsu current = plugin.getDojutsuManager().getDojutsu(player.getUniqueId());
            boolean hasMangekyou = plugin.getDojutsuManager().hasMangekyou(player.getUniqueId());
            boolean hasRinnegan = plugin.getDojutsuManager().hasRinnegan(player.getUniqueId());
            boolean hasRinneSharingan = plugin.getDojutsuManager().hasRinneSharingan(player.getUniqueId());
            
            boolean canUseBaseMangekyou = current == DojutsuManager.Dojutsu.MANGEKYOU || hasRinneSharingan;
            
            inv.setItem(9, canUseBaseMangekyou ? createItem(Material.ENDER_PEARL, "&5🌌 Kamui", "神威 | Tàng hình xuyên thấu | Yêu cầu: Mangekyou") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Mangekyou"));
            inv.setItem(10, canUseBaseMangekyou ? createItem(Material.SPIDER_EYE, "&c👁 Tsukuyomi", "月読 | Ảo thuật, Khóa mục tiêu, Rút 80% máu | Yêu cầu: Mangekyou") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Mangekyou"));
            inv.setItem(11, hasMangekyou ? createItem(Material.CRYING_OBSIDIAN, "&5🌀 Kamui (Hút)", "神威 | Hút mục tiêu vào dị giới | Yêu cầu: Mangekyou") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Mangekyou/Rinnegan"));
            inv.setItem(12, hasMangekyou ? createItem(Material.BONE_BLOCK, "&5🛡 Susanoo", "須佐能乎 | Vị thần bảo hộ bất tử | Yêu cầu: Mangekyou") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Mangekyou"));
            inv.setItem(13, hasMangekyou ? createItem(Material.FIRE_CHARGE, "&5☄ Yasaka Magatama", "八坂ノ勾玉 | Ném ngọc lửa nổ | Yêu cầu: Đang bật Susanoo") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Mangekyou"));
            inv.setItem(14, hasMangekyou ? createItem(Material.GHAST_TEAR, "&5🔮 Izanagi", "伊邪那岐 | Chống chết, thay đổi thực tại | Yêu cầu: Mangekyou") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Mangekyou"));
            inv.setItem(15, hasMangekyou ? createItem(Material.ENDER_EYE, "&5👁 Izanami", "伊邪那美 | Vòng lặp vô cực 30s | Yêu cầu: Mangekyou") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Mangekyou"));
            inv.setItem(16, hasMangekyou ? createItem(Material.ENDER_EYE, "&5🌀 Biệt Thiên Thần", "別天神 | Thao túng tâm trí | Yêu cầu: Mangekyou") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Mangekyou"));
            
            inv.setItem(18, hasRinnegan ? createItem(Material.ENDER_EYE, "&5☯ Shinra Tensei", "神羅天征 | 1B Chakra | Yêu cầu: Rinnegan") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Rinnegan"));
            inv.setItem(19, hasRinnegan ? createItem(Material.MAGMA_CREAM, "&5☄ Meteor", "隕石 | 3B Chakra | Yêu cầu: Rinnegan") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Rinnegan"));
            inv.setItem(20, hasRinnegan ? createItem(Material.END_CRYSTAL, "&5🌀 Chibaku Tensei", "地爆天星 | 3B Chakra | Yêu cầu: Rinnegan") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Rinnegan"));
            inv.setItem(21, hasRinnegan ? createItem(Material.CHORUS_FRUIT, "&d✨ Thiên Thủ Lực", "天手力 | Hoán đổi vị trí tức thời | Yêu cầu: Rinnegan") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Rinnegan"));
            inv.setItem(22, hasRinnegan ? createItem(Material.WITHER_SKELETON_SKULL, "&8👻 Limbo: Hengoku", "輪墓・辺獄 | Gọi 4 phân thân tàng hình bảo vệ | Yêu cầu: Rinnegan") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Rinnegan"));
            inv.setItem(23, hasRinnegan ? createItem(Material.BLACK_CONCRETE, "&5⚫ Cầu Đạo Ngọc", "求道玉 | Bảo vệ & Tấn công | Nhấp để gọi | Yêu cầu: Rinnegan") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Rinnegan"));
            inv.setItem(24, hasRinnegan ? createItem(Material.ZOMBIE_HEAD, "&5👤 Lục Đạo Luân Hồi", "ペイン六道 | Gọi 6 thân xác bảo vệ | Yêu cầu: Rinnegan") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Rinnegan"));
            
            boolean isKaguyaClan = plugin.getClanManager().isKaguya(player.getUniqueId());
            inv.setItem(26, (hasRinnegan || isKaguyaClan) ? createItem(Material.BONE, "&f🦴 Tro Cốt Hủy Diệt", "共殺の灰骨 | Kaguya (1 Hit Kill) | Yêu cầu: Rinnegan/Kaguya") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Rinnegan hoặc Tộc Kaguya"));
            
            boolean hasTenseigan = plugin.getDojutsuManager().hasTenseigan(player.getUniqueId());
            inv.setItem(27, hasTenseigan ? createItem(Material.GLOWSTONE, "&e✨ Kim Luân Chuyển Sinh Bạo", "金輪転生爆 | Chẻ đôi mặt trăng | Yêu cầu: Tenseigan") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Tenseigan"));
            
            boolean hasJougan = plugin.getDojutsuManager().hasJougan(player.getUniqueId());
            inv.setItem(28, hasJougan ? createItem(Material.END_ROD, "&b👁 Điểm Yếu Tuyệt Đối", "Xuyên giáp 100% đòn đánh | Yêu cầu: Jougan") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Jougan"));
            
            boolean hasKetsuryugan = plugin.getDojutsuManager().hasKetsuryugan(player.getUniqueId());
            inv.setItem(29, hasKetsuryugan ? createItem(Material.REDSTONE_BLOCK, "&c🩸 Huyết Long Thăng Thiên", "血龍昇天 | Triệu hồi rồng máu | Yêu cầu: Ketsuryugan") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Ketsuryugan"));
            
            inv.setItem(30, hasRinneSharingan ? createItem(Material.ENDER_EYE, "&4🌕 Vô Hạn Nguyệt Độc", "無限月読 | Ảo thuật tuyệt đối | Yêu cầu: Rinne Sharingan") : createItem(Material.BARRIER, "&cKhóa", "&7Yêu cầu: Rinne Sharingan"));
            
            inv.setItem(45, createItem(Material.ARROW, "&7◀ Trang Trước"));
            inv.setItem(49, createItem(Material.ARROW, "&7◀ Về Menu Chính"));
            fillPane(inv);
            
            openMenus.add(inv);
            player.openInventory(inv);
        }, null);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void handleClick(InventoryClickEvent event) {
        if (!openMenus.contains(event.getInventory())) return;
        event.setCancelled(true);
        
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getCurrentItem() == null) return;
        
        String title = LegacyComponentSerializer.legacyAmpersand().serialize(event.getView().title());
        int slot = event.getRawSlot();
        
        player.getScheduler().run(plugin, task -> {
            if (title.contains("Naruto Menu")) {
                if (slot == 10) openClanMenu(player);
                else if (slot == 12) openDojutsuMenu(player);
                else if (slot == 14) openJutsuMenuPage1(player);
                else if (slot == 22) player.closeInventory();
            } else if (title.contains("Chọn Tộc")) {
                if (slot == 10) plugin.getClanManager().setClan(player, com.naruto.clan.ClanManager.Clan.UCHIHA);
                else if (slot == 11) plugin.getClanManager().setClan(player, com.naruto.clan.ClanManager.Clan.UZUMAKI);
                else if (slot == 12) plugin.getClanManager().setClan(player, com.naruto.clan.ClanManager.Clan.HYUGA);
                else if (slot == 13) plugin.getClanManager().setClan(player, com.naruto.clan.ClanManager.Clan.SENJU);
                else if (slot == 14) plugin.getClanManager().setClan(player, com.naruto.clan.ClanManager.Clan.NARA);
                else if (slot == 15) plugin.getClanManager().setClan(player, com.naruto.clan.ClanManager.Clan.AKIMICHI);
                else if (slot == 16) plugin.getClanManager().setClan(player, com.naruto.clan.ClanManager.Clan.YAMANAKA);
                else if (slot == 17) plugin.getClanManager().setClan(player, com.naruto.clan.ClanManager.Clan.KAGUYA);
                else if (slot == 20) plugin.getClanManager().setClan(player, com.naruto.clan.ClanManager.Clan.OTSUTSUKI);
                else if (slot == 21) plugin.getClanManager().setClan(player, com.naruto.clan.ClanManager.Clan.SABAKU);
                else if (slot == 22) openHub(player);
            } else if (title.contains("Dojutsu")) {
                if (slot == 4) plugin.getDojutsuManager().setDojutsu(player, DojutsuManager.Dojutsu.NONE);
                else if (slot == 10) plugin.getDojutsuManager().setDojutsu(player, DojutsuManager.Dojutsu.SHARINGAN);
                else if (slot == 11) {
                    DojutsuManager.Dojutsu current = plugin.getDojutsuManager().getDojutsu(player.getUniqueId());
                    if (current == DojutsuManager.Dojutsu.SHARINGAN || current == DojutsuManager.Dojutsu.MANGEKYOU) {
                        plugin.getDojutsuManager().setDojutsu(player, DojutsuManager.Dojutsu.MANGEKYOU);
                    }
                }
                else if (slot == 13) plugin.getDojutsuManager().setDojutsu(player, DojutsuManager.Dojutsu.BYAKUGAN);
                else if (slot == 14) {
                    DojutsuManager.Dojutsu current = plugin.getDojutsuManager().getDojutsu(player.getUniqueId());
                    if (current == DojutsuManager.Dojutsu.BYAKUGAN || current == DojutsuManager.Dojutsu.TENSEIGAN) {
                        plugin.getDojutsuManager().setDojutsu(player, DojutsuManager.Dojutsu.TENSEIGAN);
                    }
                }
                else if (slot == 15) plugin.getDojutsuManager().setDojutsu(player, DojutsuManager.Dojutsu.RINNEGAN);
                else if (slot == 16) plugin.getDojutsuManager().setDojutsu(player, DojutsuManager.Dojutsu.JOUGAN);
                else if (slot == 17) plugin.getDojutsuManager().setDojutsu(player, DojutsuManager.Dojutsu.KETSURYUGAN);
                else if (slot == 20) plugin.getDojutsuManager().setDojutsu(player, DojutsuManager.Dojutsu.RINNESHARINGAN);
                else if (slot == 22) openHub(player);
            } else if (title.contains("Jutsu (Trang 1)")) {
                if (slot == 49) openHub(player);
                else if (slot == 53) openJutsuMenuPage2(player);
                else if (slot == 0) plugin.getJutsuManager().castGoukakyuu(player);
                else if (slot == 1) plugin.getJutsuManager().castHousenka(player);
                else if (slot == 2) plugin.getJutsuManager().castPhongNhan(player);
                else if (slot == 3) plugin.getJutsuManager().castSuiryuudan(player);
                else if (slot == 4) plugin.getJutsuManager().castChidori(player);
                else if (slot == 5) plugin.getJutsuManager().castKirin(player);
                else if (slot == 6) plugin.getJutsuManager().castTuongDat(player);
                else if (slot == 7) player.performCommand("naruto summon");
                
                else if (slot == 9 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castSandCoffin(player);
                else if (slot == 10 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castSandCrush(player);
                
                else if (slot == 18 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castRasengan(player);
                else if (slot == 19 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castRasenshuriken(player);
                else if (slot == 20 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castKageBunshin(player);
                else if (slot == 21 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castBijuudama(player);
                else if (slot == 22 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getTransformManager().activateKurama(player);
                else if (slot == 23 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getTransformManager().activateBaryon(player);
                
                else if (slot == 27 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castMokuryu(player);
                else if (slot == 28 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castJukaiKoutan(player);
                else if (slot == 29 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castMyoujinmon(player);
                else if (slot == 30 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castEdoTensei(player);
                
                else if (slot == 36 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castKaiten(player);
                else if (slot == 37 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().cast64Palms(player);
                
                else if (slot == 45 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castGoukaMekkyaku(player);
                else if (slot == 46 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castKarasuBunshin(player);
                
            } else if (title.contains("Bí Thuật & Nhãn Thuật (Trang 2)")) {
                if (slot == 45) openJutsuMenuPage1(player);
                else if (slot == 49) openHub(player);
                
                else if (slot == 0) plugin.getJutsuManager().toggle8Gates(player, 1);
                else if (slot == 1) plugin.getJutsuManager().castHiraishin(player);
                else if (slot == 2) plugin.getJutsuManager().castShikiFuujin(player);
                else if (slot == 3) player.performCommand("naruto cursemark");
                
                else if (slot == 9 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castKamui(player);
                else if (slot == 10 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castTsukuyomi(player);
                else if (slot == 11 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castKamuiAbsorb(player);
                else if (slot == 12 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getTransformManager().activateSusanoo(player);
                else if (slot == 13 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castYasaka(player);
                else if (slot == 14 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castIzanagi(player);
                else if (slot == 15 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castIzanami(player);
                else if (slot == 16 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castKotoamatsukami(player);
                
                else if (slot == 18 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castShinraTensei(player);
                else if (slot == 19 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castMeteor(player);
                else if (slot == 20 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castChibakuTensei(player);
                else if (slot == 21 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castAmenotejikara(player);
                else if (slot == 22 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castLimbo(player);
                else if (slot == 23 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castTruthBalls(player);
                else if (slot == 24 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castSixPaths(player);
                
                else if (slot == 26 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castAshBones(player);
                else if (slot == 27 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castGoldenWheel(player);
                else if (slot == 28 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castJouganWeakness(player);
                else if (slot == 29 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castBloodDragon(player);
                else if (slot == 30 && event.getCurrentItem().getType() != Material.BARRIER) plugin.getJutsuManager().castMugenTsukuyomi(player);
            }
        }, null);
    }

    @EventHandler
    public void handleClose(InventoryCloseEvent event) {
        openMenus.remove(event.getInventory());
    }

    @EventHandler
    public void handleDrag(InventoryDragEvent event) {
        if (openMenus.contains(event.getInventory())) {
            event.setCancelled(true);
        }
    }
}
