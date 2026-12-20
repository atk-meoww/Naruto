package com.naruto.commands;

import com.naruto.NarutoPlugin;
import com.naruto.dojutsu.DojutsuManager;
import com.naruto.dojutsu.DojutsuManager.Dojutsu;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class NarutoCommand implements CommandExecutor, TabCompleter {
    private final NarutoPlugin plugin;

    public NarutoCommand(NarutoPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Chỉ người chơi mới có thể sử dụng lệnh này.");
            return true;
        }

        if (!NarutoPlugin.isNaruto(player)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Bạn không có quyền!"));
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            plugin.getNarutoMenu().openHub(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "clan":
                if (args.length < 2) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cCách dùng: /naruto clan <tên tộc>"));
                } else {
                    try {
                        com.naruto.clan.ClanManager.Clan clanEnum = com.naruto.clan.ClanManager.Clan.valueOf(args[1].toUpperCase());
                        plugin.getClanManager().setClan(player, clanEnum);
                    } catch (IllegalArgumentException e) {
                        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Tộc không hợp lệ."));
                    }
                }
                break;
            case "give":
                if (!player.isOp()) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn không có quyền sử dụng lệnh này!"));
                    return true;
                }
                if (args.length < 3) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cSử dụng: /naruto give <player> <kunai|samehada|hiraishin|gunbai|kubikiribocho|kusanagi|akatsuki>"));
                    return true;
                }
                org.bukkit.entity.Player target = org.bukkit.Bukkit.getPlayer(args[1]);
                if (target == null) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông tìm thấy người chơi này!"));
                    return true;
                }
                String itemType = args[2].toLowerCase();
                if (itemType.equals("kunai")) {
                    target.getInventory().addItem(com.naruto.items.ItemManager.createKunai(plugin));
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aĐã đưa Kunai cho " + target.getName()));
                } else if (itemType.equals("samehada")) {
                    target.getInventory().addItem(com.naruto.items.ItemManager.createSamehada(plugin));
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aĐã đưa Samehada cho " + target.getName()));
                } else if (itemType.equals("hiraishin")) {
                    target.getInventory().addItem(com.naruto.items.ItemManager.createHiraishin(plugin));
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aĐã đưa Kunai Phi Lôi Thần cho " + target.getName()));
                } else if (itemType.equals("gunbai")) {
                    target.getInventory().addItem(com.naruto.items.ItemManager.createGunbai(plugin));
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aĐã đưa Quạt Ba Tiêu cho " + target.getName()));
                } else if (itemType.equals("kubikiribocho")) {
                    target.getInventory().addItem(com.naruto.items.ItemManager.createKubikiribocho(plugin));
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aĐã đưa Đao Phủ Đầu cho " + target.getName()));
                } else if (itemType.equals("kusanagi")) {
                    target.getInventory().addItem(com.naruto.items.ItemManager.createKusanagi(plugin));
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aĐã đưa Kiếm Kusanagi cho " + target.getName()));
                } else if (itemType.equals("akatsuki_cloak") || itemType.equals("akatsuki")) {
                    target.getInventory().addItem(com.naruto.items.ItemManager.createAkatsukiCloak(plugin));
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aĐã đưa Áo Choàng Akatsuki cho " + target.getName()));
                } else {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cVật phẩm không tồn tại!"));
                }
                break;
            case "contract":
                if (!player.isOp()) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn không có quyền sử dụng lệnh này!"));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cSử dụng: /naruto contract <gamabunta|gedomazo|katsuyu|manda>"));
                    return true;
                }
                String contractType = args[1].toLowerCase();
                if (contractType.equals("gamabunta")) {
                    player.getInventory().addItem(com.naruto.items.ItemManager.createContractGamabunta(plugin));
                } else if (contractType.equals("gedomazo")) {
                    player.getInventory().addItem(com.naruto.items.ItemManager.createContractGedoMazo(plugin));
                } else if (contractType.equals("katsuyu")) {
                    player.getInventory().addItem(com.naruto.items.ItemManager.createContractKatsuyu(plugin));
                } else if (contractType.equals("manda")) {
                    player.getInventory().addItem(com.naruto.items.ItemManager.createContractManda(plugin));
                } else {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cLoại khế ước không tồn tại!"));
                    return true;
                }
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aĐã lấy Cuộn Giấy Khế Ước!"));
                break;
            case "dojutsu":
                if (args.length < 2) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cCách dùng: /naruto dojutsu <tên>"));
                } else {
                    try {
                        Dojutsu dojutsu = Dojutsu.valueOf(args[1].toUpperCase());
                        plugin.getDojutsuManager().setDojutsu(player, dojutsu);
                    } catch (IllegalArgumentException e) {
                        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Dojutsu không hợp lệ."));
                    }
                }
                break;
            case "amaterasu":
                plugin.getDojutsuManager().castAmaterasu(player);
                break;
            case "susanoo":
                plugin.getTransformManager().activateSusanoo(player);
                break;
            case "yasaka":
                plugin.getJutsuManager().castYasaka(player);
                break;
            case "shinra":
                plugin.getJutsuManager().castShinraTensei(player);
                break;
            case "meteor":
                plugin.getJutsuManager().castMeteor(player);
                break;
            case "chibaku":
                plugin.getJutsuManager().castChibakuTensei(player);
                break;
            case "goukakyuu":
                plugin.getJutsuManager().castGoukakyuu(player);
                break;
            case "housenka":
                plugin.getJutsuManager().castHousenka(player);
                break;
            case "chidori":
                plugin.getJutsuManager().castChidori(player);
                break;
            case "kirin":
                plugin.getJutsuManager().castKirin(player);
                break;
            case "suiryuudan":
                plugin.getJutsuManager().castSuiryuudan(player);
                break;
            case "phongnhan":
                plugin.getJutsuManager().castPhongNhan(player);
                break;
            case "tuongdat":
                plugin.getJutsuManager().castTuongDat(player);
                break;
            case "kurama":
                plugin.getTransformManager().activateKurama(player);
                break;
            case "baryon":
                plugin.getTransformManager().activateBaryon(player);
                break;
            case "chakramode":
                plugin.getTransformManager().activateKurama(player);
                break;
            case "god":
                plugin.getTransformManager().toggleGodMode(player);
                break;
            case "cursemark":
                plugin.getTransformManager().activateCurseMark(player);
                break;
                
            case "rasengan":
                if (!plugin.getClanManager().isUzumaki(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này chỉ dành cho tộc Uzumaki!"));
                    return true;
                }
                plugin.getJutsuManager().castRasengan(player);
                break;
            case "rasenshuriken":
                if (!plugin.getClanManager().isUzumaki(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này chỉ dành cho tộc Uzumaki!"));
                    return true;
                }
                plugin.getJutsuManager().castRasenshuriken(player);
                break;
            case "kagebunshin":
                if (!plugin.getClanManager().isUzumaki(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này chỉ dành cho tộc Uzumaki!"));
                    return true;
                }
                plugin.getJutsuManager().castKageBunshin(player);
                break;
            case "mokuryu":
                if (!plugin.getClanManager().isSenju(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng Mộc Độn chỉ dành cho tộc Senju!"));
                    return true;
                }
                plugin.getJutsuManager().castMokuryu(player);
                break;
            case "jukaikoutan":
                if (!plugin.getClanManager().isSenju(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng Mộc Độn chỉ dành cho tộc Senju!"));
                    return true;
                }
                plugin.getJutsuManager().castJukaiKoutan(player);
                break;
            case "kaiten":
                if (!plugin.getClanManager().isHyuga(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng Nhu Quyền chỉ dành cho tộc Hyuga!"));
                    return true;
                }
                plugin.getJutsuManager().castKaiten(player);
                break;
            case "64palms":
                if (!plugin.getClanManager().isHyuga(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng Nhu Quyền chỉ dành cho tộc Hyuga!"));
                    return true;
                }
                plugin.getJutsuManager().cast64Palms(player);
                break;
            case "kamui":
                if (!plugin.getDojutsuManager().hasMangekyou(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này yêu cầu Mangekyou Sharingan!"));
                    return true;
                }
                plugin.getJutsuManager().castKamui(player);
                break;
            case "sixpaths":
                if (plugin.getDojutsuManager().getDojutsu(player.getUniqueId()) != Dojutsu.RINNEGAN && plugin.getDojutsuManager().getDojutsu(player.getUniqueId()) != Dojutsu.RINNESHARINGAN) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng Lục Đạo Luân Hồi yêu cầu Rinnegan!"));
                    return true;
                }
                plugin.getJutsuManager().castSixPaths(player);
                break;
            case "tsukuyomi":
                if (!plugin.getDojutsuManager().hasMangekyou(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này yêu cầu Mangekyou Sharingan!"));
                    return true;
                }
                plugin.getJutsuManager().castTsukuyomi(player);
                break;
            case "raijin":
                plugin.getJutsuManager().castRaijin(player);
                break;
            case "shikifuujin":
                plugin.getJutsuManager().castShikiFuujin(player);
                break;
            case "goukamekkyaku":
                if (!plugin.getClanManager().isUchiha(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này chỉ dành cho tộc Uchiha!"));
                    return true;
                }
                plugin.getJutsuManager().castGoukaMekkyaku(player);
                break;
            case "myoujinmon":
                if (!plugin.getClanManager().isSenju(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này chỉ dành cho tộc Senju!"));
                    return true;
                }
                plugin.getJutsuManager().castMyoujinmon(player);
                break;
            case "edotensei":
                if (!plugin.getClanManager().isSenju(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này chỉ dành cho tộc Senju!"));
                    return true;
                }
                plugin.getJutsuManager().castEdoTensei(player);
                break;
            case "kamuiabsorb":
                if (!plugin.getDojutsuManager().hasMangekyou(player.getUniqueId()) && !plugin.getDojutsuManager().hasRinnegan(player.getUniqueId()) && !plugin.getDojutsuManager().hasRinneSharingan(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này yêu cầu Mangekyou Sharingan!"));
                    return true;
                }
                plugin.getJutsuManager().castKamuiAbsorb(player);
                break;
            case "kamuitp":
                if (!plugin.getDojutsuManager().hasMangekyou(player.getUniqueId()) && !plugin.getDojutsuManager().hasRinneSharingan(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này yêu cầu Mangekyou Sharingan!"));
                    return true;
                }
                plugin.getJutsuManager().castKamuiTp(player);
                break;
            case "bijuudama":
                if (!plugin.getClanManager().isUzumaki(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này chỉ dành cho tộc Uzumaki!"));
                    return true;
                }
                plugin.getJutsuManager().castBijuudama(player);
                break;
            case "copyjutsu":
                if (!plugin.getClanManager().isUchiha(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này chỉ dành cho tộc Uchiha!"));
                    return true;
                }
                plugin.getJutsuManager().castCopiedJutsu(player);
                break;
            case "rank":
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&eCấp bậc Nhẫn Giả hiện tại của bạn: &a" + plugin.getRankManager().getRank(player.getUniqueId()).getDisplayName()));
                break;
            case "rankup":
                plugin.getRankManager().rankUp(player);
                break;
            case "amenotejikara":
                if (plugin.getDojutsuManager().getDojutsu(player.getUniqueId()) != Dojutsu.RINNEGAN) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này yêu cầu Rinnegan!"));
                    return true;
                }
                plugin.getJutsuManager().castAmenotejikara(player);
                break;
            case "karasubunshin":
                if (!plugin.getClanManager().isUchiha(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này chỉ dành cho tộc Uchiha!"));
                    return true;
                }
                plugin.getJutsuManager().castKarasuBunshin(player);
                break;
            case "goldenwheel":
                if (!plugin.getDojutsuManager().hasTenseigan(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng yêu cầu Tenseigan!"));
                    return true;
                }
                plugin.getJutsuManager().castGoldenWheel(player);
                break;
            case "jouganweakness":
                if (!plugin.getDojutsuManager().hasJougan(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng yêu cầu Jougan!"));
                    return true;
                }
                plugin.getJutsuManager().castJouganWeakness(player);
                break;
            case "blooddragon":
                if (!plugin.getDojutsuManager().hasKetsuryugan(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng yêu cầu Ketsuryugan!"));
                    return true;
                }
                plugin.getJutsuManager().castBloodDragon(player);
                break;
            case "mugentsukuyomi":
                if (!plugin.getDojutsuManager().hasRinneSharingan(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng yêu cầu Rinne Sharingan!"));
                    return true;
                }
                plugin.getJutsuManager().castMugenTsukuyomi(player);
                break;
            case "ashbones":
                if (plugin.getDojutsuManager().getDojutsu(player.getUniqueId()) != Dojutsu.RINNEGAN && !plugin.getClanManager().isKaguya(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng của Kaguya yêu cầu Rinnegan hoặc Tộc Kaguya!"));
                    return true;
                }
                plugin.getJutsuManager().castAshBones(player);
                break;
            case "8gates":
                if (args.length < 2) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cCách dùng: /naruto 8gates <1-8>"));
                } else {
                    try {
                        int gate = Integer.parseInt(args[1]);
                        plugin.getJutsuManager().toggle8Gates(player, gate);
                    } catch (NumberFormatException e) {
                        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Vui lòng nhập số từ 1-8."));
                    }
                }
                break;
            case "izanagi":
                if (!plugin.getDojutsuManager().hasMangekyou(player.getUniqueId()) && !plugin.getDojutsuManager().hasRinneSharingan(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này yêu cầu Mangekyou Sharingan!"));
                    return true;
                }
                plugin.getJutsuManager().castIzanagi(player);
                break;
            case "izanami":
                if (!plugin.getDojutsuManager().hasMangekyou(player.getUniqueId()) && !plugin.getDojutsuManager().hasRinneSharingan(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này yêu cầu Mangekyou Sharingan!"));
                    return true;
                }
                plugin.getJutsuManager().castIzanami(player);
                break;
            case "hiraishin":
                plugin.getJutsuManager().castHiraishin(player);
                break;
            case "nightguy":
                plugin.getJutsuManager().castNightGuy(player);
                break;
            case "limbo":
                if (!plugin.getDojutsuManager().hasRinnegan(player.getUniqueId()) && !plugin.getDojutsuManager().hasRinneSharingan(player.getUniqueId())) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKỹ năng này yêu cầu Rinnegan!"));
                    return true;
                }
                plugin.getJutsuManager().castLimbo(player);
                break;
            case "truthballs":
                plugin.getJutsuManager().castTruthBalls(player);
                break;
            case "shootball":
                plugin.getJutsuManager().shootTruthBall(player);
                break;
            case "sandcoffin":
                plugin.getJutsuManager().castSandCoffin(player);
                break;
            case "sandcrush":
                plugin.getJutsuManager().castSandCrush(player);
                break;
            case "koto":
                plugin.getJutsuManager().castKotoamatsukami(player);
                break;
            case "summon":
                if (args.length < 2) {
                    player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cCách dùng: /naruto summon <gamabunta|gedomazo|katsuyu|manda>"));
                } else {
                    if (args[1].equalsIgnoreCase("gamabunta")) {
                        plugin.getJutsuManager().castSummonGamabunta(player);
                    } else if (args[1].equalsIgnoreCase("gedomazo")) {
                        plugin.getJutsuManager().castSummonGedoMazo(player);
                    } else if (args[1].equalsIgnoreCase("katsuyu")) {
                        plugin.getJutsuManager().castSummonKatsuyu(player);
                    } else if (args[1].equalsIgnoreCase("manda")) {
                        plugin.getJutsuManager().castSummonManda(player);
                    } else {
                        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cThú triệu hồi không hợp lệ! Dùng gamabunta, gedomazo, katsuyu hoặc manda"));
                    }
                }
                break;
            
            case "stop":
                plugin.getDojutsuManager().stopAmaterasu(player.getUniqueId());
                plugin.getDojutsuManager().setDojutsu(player, Dojutsu.NONE);
                plugin.getJutsuManager().restoreDotonWall(player.getUniqueId());
                plugin.getTransformManager().deactivateAll(player);
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &fĐã dừng tất cả."));
                break;
            case "status":
                String clan = plugin.getClanManager().getClan(player.getUniqueId()) != null ? plugin.getClanManager().getClan(player.getUniqueId()).toString() : "Chưa chọn";
                String dojutsu = plugin.getDojutsuManager().getDojutsu(player.getUniqueId()) != null ? plugin.getDojutsuManager().getDojutsu(player.getUniqueId()).toString() : "NONE";
                long chakra = plugin.getChakraManager().getChakra(player.getUniqueId());
                long maxChakra = plugin.getChakraManager().getMaxChakra(player.getUniqueId());
                String transform = plugin.getTransformManager().getTransform(player.getUniqueId()) != null ? plugin.getTransformManager().getTransform(player.getUniqueId()).toString() : "NONE";
                boolean godMode = plugin.getTransformManager().isGodMode(player.getUniqueId());
                boolean susanoo = plugin.getTransformManager().isSusanooActive(player.getUniqueId());
                
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6═══ Thông Tin Nhẫn Giả ═══"));
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&eTộc: &f" + clan));
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&eDojutsu: &f" + dojutsu));
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&eChakra: &f" + chakra + " / " + maxChakra));
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&eTransform: &f" + transform));
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&eGod Mode: &f" + (godMode ? "Bật" : "Tắt")));
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&eSusanoo: &f" + (susanoo ? "Bật" : "Tắt")));
                break;
            default:
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Lệnh không hợp lệ! Dùng /naruto menu"));
                break;
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player) || !NarutoPlugin.isNaruto(player)) {
            return new ArrayList<>();
        }

        List<String> subcommands = Arrays.asList(
            "menu", "give", "clan", "dojutsu", "addchakra", "setchakra", "amaterasu", "shinra", "meteor", "chibaku",
            "goukakyuu", "housenka", "chidori", "kirin", "suiryuudan", "phongnhan", "tuongdat",
            "rasengan", "rasenshuriken", "kagebunshin", "mokuryu", "jukaikoutan", 
            "kaiten", "64palms", "kamui", "tsukuyomi", "raijin", "8gates",
            "shikifuujin", "goukamekkyaku", "myoujinmon", "edotensei", "kamuiabsorb", "kamuitp", "bijuudama", "copyjutsu", "amenotejikara", "karasubunshin", "ashbones",
            "goldenwheel", "jouganweakness", "blooddragon", "mugentsukuyomi", "yasaka", "susanoo", "chakramode", "baryon", "kurama", "god", "rank", "rankup",
            "izanagi", "izanami", "hiraishin", "nightguy", "limbo", "truthballs", "shootball", "sandcoffin", "sandcrush", "koto", "summon", "contract"
        );
        
        if (args.length == 1) {
            return subcommands.stream().filter(s -> s.startsWith(args[0].toLowerCase())).collect(java.util.stream.Collectors.toList());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            return null;
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            List<String> completions = new ArrayList<>();
            String partial = args[2].toLowerCase();
            if ("kunai".startsWith(partial)) completions.add("kunai");
            if ("samehada".startsWith(partial)) completions.add("samehada");
            if ("hiraishin".startsWith(partial)) completions.add("hiraishin");
            return completions;
        } else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("clan")) {
                return Arrays.stream(com.naruto.clan.ClanManager.Clan.values())
                        .map(Enum::name)
                        .filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase()))
                        .collect(java.util.stream.Collectors.toList());
            } else if (args[0].equalsIgnoreCase("dojutsu")) {
                return Arrays.stream(com.naruto.dojutsu.DojutsuManager.Dojutsu.values())
                        .map(Enum::name)
                        .filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase()))
                        .collect(java.util.stream.Collectors.toList());
            } else if (args[0].equalsIgnoreCase("8gates")) {
                return Arrays.asList("1", "2", "3", "4", "5", "6", "7", "8").stream().filter(s -> s.startsWith(args[1])).collect(java.util.stream.Collectors.toList());
            } else if (args[0].equalsIgnoreCase("summon") || args[0].equalsIgnoreCase("contract")) {
                return Arrays.asList("gamabunta", "gedomazo", "katsuyu", "manda").stream().filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase())).collect(java.util.stream.Collectors.toList());
            }
        }
        
        return new ArrayList<>();
    }
}
