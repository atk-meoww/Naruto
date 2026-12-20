package com.naruto.jutsu;

import com.naruto.NarutoPlugin;
import com.naruto.clan.ClanManager;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LargeFireball;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.SmallFireball;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;

public class JutsuManager {
    private final NarutoPlugin plugin;
    
    private final Map<UUID, Map<Location, Material>> dotonWalls = new ConcurrentHashMap<>();
    private final Map<UUID, ScheduledTask> dotonTasks = new ConcurrentHashMap<>();
    
    private final Map<UUID, Long> lastCastTime = new ConcurrentHashMap<>();
    private final Map<UUID, Location> kamuiReturnLocations = new ConcurrentHashMap<>();
    
    private final Map<UUID, String> copiedJutsus = new ConcurrentHashMap<>();
    
    private final Map<UUID, Boolean> izanagiActive = new ConcurrentHashMap<>();
    private final Map<UUID, Long> izanagiCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> izanamiCooldowns = new ConcurrentHashMap<>();
    
    private final Map<UUID, Location> hiraishinMarks = new ConcurrentHashMap<>();
    
    private final Map<UUID, java.util.List<org.bukkit.entity.ArmorStand>> limboClones = new ConcurrentHashMap<>();
    
    private final Map<UUID, java.util.List<org.bukkit.entity.ArmorStand>> truthBalls = new ConcurrentHashMap<>();
    
    private final Map<UUID, UUID> sandCoffinTargets = new ConcurrentHashMap<>();
    private final Map<UUID, java.util.List<Location>> sandCoffinBlocks = new ConcurrentHashMap<>();
    
    private final Map<UUID, org.bukkit.entity.Entity> summonedEntities = new ConcurrentHashMap<>();
    private final Map<UUID, java.util.List<org.bukkit.entity.Entity>> sixPathsEntities = new ConcurrentHashMap<>();
    
    private final long antiSpamCooldown;
    private final double uchihaDamageBonus;
    
    public JutsuManager(NarutoPlugin plugin) {
        this.plugin = plugin;
        this.antiSpamCooldown = plugin.getConfig().getLong("jutsu.anti-spam-cooldown", 1000L);
        this.uchihaDamageBonus = plugin.getConfig().getDouble("jutsu.uchiha-damage-bonus", 0.2);
    }
    
    private double applyUchihaDamageBonus(UUID uuid, double baseDamage) {
        if (plugin.getClanManager().isUchiha(uuid)) {
            return baseDamage * (1.0 + uchihaDamageBonus);
        }
        return baseDamage;
    }
    
    public void dealSkillDamage(org.bukkit.entity.LivingEntity target, org.bukkit.entity.Player caster) {
        for (org.bukkit.potion.PotionEffect effect : target.getActivePotionEffects()) {
            target.removePotionEffect(effect.getType());
        }
        target.damage(100.0, caster);
    }
    
    private boolean isOnCooldown(UUID uuid) {
        long now = System.currentTimeMillis();
        if (lastCastTime.containsKey(uuid)) {
            if (now - lastCastTime.get(uuid) < antiSpamCooldown) {
                return true;
            }
        }
        lastCastTime.put(uuid, now);
        return false;
    }
    
    private void screenShake(Location loc, double radius, double strength, int times) {
        World world = loc.getWorld();
        Bukkit.getRegionScheduler().run(plugin, loc, task -> {
            for (Entity entity : world.getNearbyEntities(loc, radius, radius, radius)) {
                if (entity instanceof Player player) {
                    player.getScheduler().run(plugin, t -> {
                        for (int i = 0; i < times; i++) {
                            Vector shake = new Vector(
                                    (ThreadLocalRandom.current().nextDouble() - 0.5) * strength,
                                    (ThreadLocalRandom.current().nextDouble() - 0.5) * strength,
                                    (ThreadLocalRandom.current().nextDouble() - 0.5) * strength
                            );
                            player.setVelocity(player.getVelocity().add(shake));
                        }
                    }, null);
                }
            }
        });
    }
    
    private static final java.util.Map<String, String[]> JUTSU_TRANS = new java.util.HashMap<>();
    static {
        JUTSU_TRANS.put("Hào Hỏa Cầu", new String[]{"豪火球の術", "Great Fireball Jutsu"});
        JUTSU_TRANS.put("Phượng Tiên Hỏa", new String[]{"鳳仙火の術", "Phoenix Sage Fire"});
        JUTSU_TRANS.put("Phong Nhận", new String[]{"風刃", "Wind Blade"});
        JUTSU_TRANS.put("Thủy Long Đạn", new String[]{"水龍弾の術", "Water Dragon Bullet"});
        JUTSU_TRANS.put("Chidori", new String[]{"千鳥", "Chidori"});
        JUTSU_TRANS.put("Kirin", new String[]{"麒麟", "Kirin"});
        JUTSU_TRANS.put("Tường Đất", new String[]{"土流壁の術", "Mud Wall"});
        JUTSU_TRANS.put("Thần La Thiên Chinh", new String[]{"神羅天征", "Almighty Push"});
        JUTSU_TRANS.put("Triệu Hồi Thiên Thạch", new String[]{"隕石", "Tengai Shinsei"});
        JUTSU_TRANS.put("Địa Bạo Thiên Tinh", new String[]{"地爆天星", "Planetary Devastation"});
        JUTSU_TRANS.put("Rasengan", new String[]{"螺旋丸", "Rasengan"});
        JUTSU_TRANS.put("Rasenshuriken", new String[]{"風遁・螺旋手裏剣", "Rasenshuriken"});
        JUTSU_TRANS.put("Kage Bunshin", new String[]{"影分身の術", "Shadow Clone"});
        JUTSU_TRANS.put("Mộc Long", new String[]{"木遁・木龍の術", "Wood Dragon"});
        JUTSU_TRANS.put("Thụ Giới Giáng Lâm", new String[]{"木遁秘術・樹界降誕", "Deep Forest Emergence"});
        JUTSU_TRANS.put("Hồi Thiên", new String[]{"八卦掌回天", "Rotation"});
        JUTSU_TRANS.put("Bát Quái 64 Chưởng", new String[]{"八卦六十四掌", "64 Palms"});
        JUTSU_TRANS.put("Kamui", new String[]{"神威", "Kamui"});
        JUTSU_TRANS.put("Tsukuyomi", new String[]{"月読", "Tsukuyomi"});
        JUTSU_TRANS.put("Phi Lôi Thần", new String[]{"飛雷神の術", "Flying Thunder God"});
        JUTSU_TRANS.put("Thi Quỷ Phong Tận", new String[]{"屍鬼封尽", "Reaper Death Seal"});
        JUTSU_TRANS.put("Hào Hỏa Diệt Khước", new String[]{"火遁・豪火滅却", "Majestic Destroyer Flame"});
        JUTSU_TRANS.put("Minh Thần Môn", new String[]{"明神門", "Gracious Deity Gates"});
        JUTSU_TRANS.put("Uế Thổ Chuyển Sinh", new String[]{"穢土転生", "Edo Tensei"});
        JUTSU_TRANS.put("Kamui (Hút)", new String[]{"神威", "Kamui"});
        JUTSU_TRANS.put("Bom Vĩ Thú", new String[]{"尾獣玉", "Tailed Beast Ball"});
        JUTSU_TRANS.put("Thiên Thủ Lực", new String[]{"天手力", "Amenotejikara"});
        JUTSU_TRANS.put("Phân Thân Quạ", new String[]{"烏分身の術", "Crow Clone"});
        JUTSU_TRANS.put("Tro Cốt Hủy Diệt", new String[]{"共殺の灰骨", "All-Killing Ash Bones"});
        JUTSU_TRANS.put("Kinrin Tensei Baku (Kim Luân Chuyển Sinh Bạo)!", new String[]{"金輪転生爆", "Golden Wheel Reincarnation"});
        JUTSU_TRANS.put("Huyết Long Thăng Thiên!", new String[]{"血龍昇天", "Blood Dragon Ascension"});
        JUTSU_TRANS.put("Vô Hạn Nguyệt Độc", new String[]{"無限月読", "Infinite Tsukuyomi"});
        JUTSU_TRANS.put("Susanoo", new String[]{"須佐能乎", "Susanoo"});
        JUTSU_TRANS.put("Yasaka Magatama", new String[]{"八坂ノ勾玉", "Yasaka Magatama"});
    }

    private void serverBroadcast(Player caster, String skillName) {
        String rankStr = plugin.getRankManager().getRank(caster.getUniqueId()).name();
        String msg = "&6[" + rankStr + "] &f" + caster.getName() + " &7đã sử dụng &e" + skillName;
        Component component = LegacyComponentSerializer.legacyAmpersand().deserialize(msg);
        Bukkit.broadcast(component);
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.getScheduler().run(plugin, task -> {
                p.playSound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.0f);
            }, null);
        }
        
        String[] trans = JUTSU_TRANS.get(skillName);
        if (trans != null) {
            Title title = Title.title(
                Component.text(trans[0]).color(net.kyori.adventure.text.format.NamedTextColor.RED),
                Component.text(skillName + " | " + trans[1]).color(net.kyori.adventure.text.format.NamedTextColor.GOLD),
                Title.Times.times(Duration.ofMillis(300), Duration.ofMillis(2500), Duration.ofMillis(300))
            );
            caster.showTitle(title);
        }
    }
    
    private void ultimateTreatment(Player caster, String japName, String vietName, Sound sound) {
        String enName = vietName;
        String[] trans = JUTSU_TRANS.get(vietName);
        if (trans != null) {
            enName = trans[1];
        }
        
        Title title = Title.title(
                Component.text(japName).color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED),
                Component.text(vietName + " | " + enName).color(net.kyori.adventure.text.format.NamedTextColor.GOLD),
                Title.Times.times(Duration.ofMillis(500), Duration.ofMillis(3000), Duration.ofMillis(500))
        );
        caster.showTitle(title);
        
        caster.getScheduler().run(plugin, task -> {
            caster.playSound(caster.getLocation(), sound, 3.0f, 1.0f);
        }, null);
        
        Location loc = caster.getLocation();
        Bukkit.getRegionScheduler().run(plugin, loc, task -> {
            for (int i = 0; i < 360; i += 10) {
                double rad = Math.toRadians(i);
                for (double r = 1.0; r <= 3.0; r += 1.0) {
                    double x = Math.cos(rad) * r;
                    double z = Math.sin(rad) * r;
                    loc.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, loc.clone().add(x, 1.0, z), 1, 0, 0, 0, 0);
                }
            }
        });
        
        screenShake(loc, 20.0, 0.2, 3);
    }
    
    public void copyJutsu(Player caster, String jutsuName) {
        caster.getScheduler().run(plugin, task -> {
            for (Entity e : caster.getNearbyEntities(30, 30, 30)) {
                if (e instanceof Player observer && NarutoPlugin.isNaruto(observer) && plugin.getClanManager().isUchiha(observer.getUniqueId())) {
                    com.naruto.dojutsu.DojutsuManager.Dojutsu dojutsu = plugin.getDojutsuManager().getDojutsu(observer.getUniqueId());
                    if (dojutsu != null && dojutsu != com.naruto.dojutsu.DojutsuManager.Dojutsu.NONE) {
                        Vector toCaster = caster.getLocation().toVector().subtract(observer.getLocation().toVector()).normalize();
                        if (observer.getLocation().getDirection().dot(toCaster) > 0.7) {
                            copiedJutsus.put(observer.getUniqueId(), jutsuName);
                            observer.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c👁 [Sharingan] &fBạn đã sao chép thuật: &e" + jutsuName.toUpperCase()));
                        }
                    }
                }
            }
        }, null);
    }
    
    public void castCopiedJutsu(Player player) {
        String copied = copiedJutsus.get(player.getUniqueId());
        if (copied == null) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn chưa sao chép Nhẫn Thuật nào!"));
            return;
        }
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aĐang thi triển thuật đã sao chép..."));
        switch (copied) {
            case "goukakyuu": castGoukakyuu(player); break;
            case "housenka": castHousenka(player); break;
            case "chidori": castChidori(player); break;
            case "suiryuudan": castSuiryuudan(player); break;
            case "phongnhan": castPhongNhan(player); break;
            case "tuongdat": castTuongDat(player); break;
            case "rasengan": castRasengan(player); break;
            case "kagebunshin": castKageBunshin(player); break;
        }
    }

    
    public void castGoukakyuu(Player caster) {
        if (!NarutoPlugin.isNaruto(caster)) return;
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.goukakyuu", 500000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        copyJutsu(caster, "goukakyuu");
        serverBroadcast(caster, "Hào Hỏa Cầu");
        caster.playSound(caster.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 2.0f, 1.0f);
        
        caster.getScheduler().run(plugin, task -> {
            Location eyeLoc = caster.getEyeLocation();
            Vector dir = eyeLoc.getDirection();
            LargeFireball fireball = caster.getWorld().spawn(eyeLoc.add(dir.clone().multiply(1.5)), LargeFireball.class);
            fireball.setYield(3.0f);
            fireball.setShooter(caster);
            fireball.setVelocity(dir.multiply(1.5));
            
            ScheduledTask pTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                if (fireball.isDead() || !fireball.isValid()) {
                    t.cancel();
                    return;
                }
                Bukkit.getRegionScheduler().run(plugin, fireball.getLocation(), rt -> {
                    fireball.getWorld().spawnParticle(Particle.FLAME, fireball.getLocation(), 10, 0.2, 0.2, 0.2, 0.05);
                    fireball.getWorld().spawnParticle(Particle.LAVA, fireball.getLocation(), 5, 0.2, 0.2, 0.2, 0.05);
                });
            }, 1L, 1L);
        }, null);
    }
    
    public void castHousenka(Player caster) {
        if (!NarutoPlugin.isNaruto(caster)) return;
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.housenka", 500000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        copyJutsu(caster, "housenka");
        serverBroadcast(caster, "Phượng Tiên Hỏa");
        caster.playSound(caster.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1.0f, 1.0f);
        
        caster.getScheduler().run(plugin, task -> {
            int count = plugin.getConfig().getInt("jutsu.housenka-count", 6);
            double damage = applyUchihaDamageBonus(uuid, plugin.getConfig().getDouble("jutsu.housenka-damage", 10.0));
            Location eyeLoc = caster.getEyeLocation();
            Vector dir = eyeLoc.getDirection();
            
            for (int i = 0; i < count; i++) {
                double angle = Math.toRadians(-15.0 + (30.0 / Math.max(1, count - 1)) * i);
                Vector newDir = dir.clone().rotateAroundY(angle);
                SmallFireball fireball = caster.getWorld().spawn(eyeLoc.clone().add(newDir), SmallFireball.class);
                fireball.setShooter(caster);
                fireball.setVelocity(newDir.multiply(1.5));
                fireball.setYield(1.0f);
            }
        }, null);
    }
    
    
    public void castChidori(Player caster) {
        if (!NarutoPlugin.isNaruto(caster)) return;
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.chidori", 800000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        copyJutsu(caster, "chidori");
        serverBroadcast(caster, "Chidori");
        caster.playSound(caster.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 2.0f, 1.0f);
        
        caster.getScheduler().run(plugin, task -> {
            double speed = plugin.getConfig().getDouble("jutsu.chidori-speed", 2.0);
            caster.setVelocity(caster.getLocation().getDirection().multiply(speed));
            caster.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 1));
            
            AtomicInteger ticks = new AtomicInteger(0);
            double damage = applyUchihaDamageBonus(uuid, plugin.getConfig().getDouble("jutsu.chidori-damage", 40.0));
            
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                if (ticks.incrementAndGet() > 20 || !caster.isOnline() || caster.isDead()) {
                    t.cancel();
                    return;
                }
                
                caster.getScheduler().run(plugin, pt -> {
                    Location loc = caster.getLocation();
                    World world = loc.getWorld();
                    world.spawnParticle(Particle.ELECTRIC_SPARK, loc, 20, 0.5, 0.5, 0.5, 0.1);
                    world.spawnParticle(Particle.CRIT, loc, 10, 0.5, 0.5, 0.5, 0.1);
                    
                    for (Entity entity : world.getNearbyEntities(loc, 2.0, 2.0, 2.0)) {
                        if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                            dealSkillDamage(target, caster);
                            target.setVelocity(caster.getLocation().getDirection().multiply(1.5).setY(0.5));
                            world.playSound(target.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.0f);
                            t.cancel();
                            break;
                        }
                    }
                }, null);
            }, 1L, 1L);
        }, null);
    }
    
    public void castKirin(Player caster) {
        if (!NarutoPlugin.isNaruto(caster)) return;
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.kirin", 2500000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        ultimateTreatment(caster, "麒麟", "Kirin — Thần Sét", Sound.ENTITY_LIGHTNING_BOLT_THUNDER);
        serverBroadcast(caster, "Kirin — Thần Sét");
        
        caster.getScheduler().run(plugin, task -> {
            RayTraceResult ray = caster.getWorld().rayTraceBlocks(caster.getEyeLocation(), caster.getEyeLocation().getDirection(), 100.0);
            Location targetLoc = ray != null && ray.getHitBlock() != null ? ray.getHitBlock().getLocation() : caster.getEyeLocation().add(caster.getEyeLocation().getDirection().multiply(50));
            
            double damage = applyUchihaDamageBonus(uuid, plugin.getConfig().getDouble("jutsu.kirin-damage", 80.0));
            double radius = plugin.getConfig().getDouble("jutsu.kirin-radius", 10.0);
            
            Bukkit.getRegionScheduler().run(plugin, targetLoc, t -> {
                World world = targetLoc.getWorld();
                world.strikeLightning(targetLoc);
                for (int i = 0; i < 5; i++) {
                    double angle = Math.toRadians(i * 72);
                    Location strikeLoc = targetLoc.clone().add(Math.cos(angle) * 5, 0, Math.sin(angle) * 5);
                    world.strikeLightning(strikeLoc);
                }
                
                world.spawnParticle(Particle.ELECTRIC_SPARK, targetLoc, 500, radius, radius, radius, 0.1);
                
                for (Entity entity : world.getNearbyEntities(targetLoc, radius, radius, radius)) {
                    if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                        dealSkillDamage(target, caster);
                    }
                }
            });
        }, null);
    }
    
    
    public void castSuiryuudan(Player caster) {
        if (!NarutoPlugin.isNaruto(caster)) return;
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.suiryuudan", 500000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        copyJutsu(caster, "suiryuudan");
        serverBroadcast(caster, "Thủy Long Đạn");
        caster.playSound(caster.getLocation(), Sound.ENTITY_GENERIC_SPLASH, 2.0f, 1.0f);
        
        caster.getScheduler().run(plugin, task -> {
            Location startLoc = caster.getEyeLocation();
            Vector dir = startLoc.getDirection().normalize();
            double damage = applyUchihaDamageBonus(uuid, plugin.getConfig().getDouble("jutsu.suiryuudan-damage", 20.0));
            
            AtomicInteger ticks = new AtomicInteger(0);
            AtomicReference<Location> currentLoc = new AtomicReference<>(startLoc.clone());
            
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                if (ticks.incrementAndGet() > 40) {
                    t.cancel();
                    return;
                }
                
                Location loc = currentLoc.get().add(dir.clone().multiply(1.5));
                Bukkit.getRegionScheduler().run(plugin, loc, rt -> {
                    World world = loc.getWorld();
                    world.spawnParticle(Particle.SPLASH, loc, 50, 0.5, 0.5, 0.5, 0.1);
                    world.spawnParticle(Particle.DRIPPING_WATER, loc, 30, 0.5, 0.5, 0.5, 0.0);
                    
                    for (Entity entity : world.getNearbyEntities(loc, 2.0, 2.0, 2.0)) {
                        if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                            dealSkillDamage(target, caster);
                            Vector push = target.getLocation().toVector().subtract(caster.getLocation().toVector()).normalize().multiply(1.0).setY(0.5);
                            target.setVelocity(push);
                            t.cancel();
                            break;
                        }
                    }
                });
            }, 1L, 2L);
        }, null);
    }
    
    
    public void castPhongNhan(Player caster) {
        if (!NarutoPlugin.isNaruto(caster)) return;
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.phongnhan", 500000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        copyJutsu(caster, "phongnhan");
        serverBroadcast(caster, "Phong Nhận");
        caster.playSound(caster.getLocation(), Sound.ENTITY_PHANTOM_FLAP, 2.0f, 1.0f);
        
        caster.getScheduler().run(plugin, task -> {
            Location startLoc = caster.getEyeLocation();
            Vector dir = startLoc.getDirection().normalize();
            int range = plugin.getConfig().getInt("jutsu.phongnhan-range", 30);
            double damage = applyUchihaDamageBonus(uuid, plugin.getConfig().getDouble("jutsu.phongnhan-damage", 15.0));
            
            AtomicInteger ticks = new AtomicInteger(0);
            AtomicReference<Location> currentLoc = new AtomicReference<>(startLoc.clone());
            
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                if (ticks.incrementAndGet() > range) {
                    t.cancel();
                    return;
                }
                
                Location loc = currentLoc.get().add(dir);
                Bukkit.getRegionScheduler().run(plugin, loc, rt -> {
                    World world = loc.getWorld();
                    world.spawnParticle(Particle.SWEEP_ATTACK, loc, 1, 0, 0, 0, 0);
                    world.spawnParticle(Particle.CLOUD, loc, 5, 0.2, 0.2, 0.2, 0.05);
                    
                    for (Entity entity : world.getNearbyEntities(loc, 1.5, 1.5, 1.5)) {
                        if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                            dealSkillDamage(target, caster);
                            t.cancel();
                            break;
                        }
                    }
                });
            }, 1L, 1L);
        }, null);
    }
    
    
    public void castTuongDat(Player caster) {
        if (!NarutoPlugin.isNaruto(caster)) return;
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.tuongdat", 500000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        copyJutsu(caster, "tuongdat");
        serverBroadcast(caster, "Tường Đất");
        caster.playSound(caster.getLocation(), Sound.ENTITY_IRON_GOLEM_HURT, 2.0f, 1.0f);
        
        caster.getScheduler().run(plugin, task -> {
            Location loc = caster.getLocation();
            Vector dir = loc.getDirection().setY(0).normalize();
            Vector right = new Vector(-dir.getZ(), 0, dir.getX()).normalize();
            Location center = loc.clone().add(dir.multiply(2));
            
            int width = plugin.getConfig().getInt("jutsu.tuongdat-width", 5);
            int height = plugin.getConfig().getInt("jutsu.tuongdat-height", 4);
            long duration = plugin.getConfig().getLong("jutsu.tuongdat-duration", 400L);
            
            Map<Location, Material> wallBlocks = new ConcurrentHashMap<>();
            dotonWalls.put(uuid, wallBlocks);
            
            for (int w = -width / 2; w <= width / 2; w++) {
                for (int h = 0; h < height; h++) {
                    Location bLoc = center.clone().add(right.clone().multiply(w)).add(0, h, 0);
                    Bukkit.getRegionScheduler().run(plugin, bLoc, rt -> {
                        Block block = bLoc.getBlock();
                        if (block.getType() == Material.AIR || block.getType() == Material.WATER || block.getType() == Material.GRASS_BLOCK || block.getType() == Material.DIRT) {
                            wallBlocks.put(bLoc, block.getType());
                            block.setType(Material.STONE_BRICKS);
                        }
                    });
                }
            }
            
            ScheduledTask t = Bukkit.getGlobalRegionScheduler().runDelayed(plugin, rt -> {
                restoreDotonWall(uuid);
            }, duration);
            dotonTasks.put(uuid, t);
        }, null);
    }
    
    public void restoreDotonWall(UUID uuid) {
        Map<Location, Material> wallBlocks = dotonWalls.remove(uuid);
        if (wallBlocks != null) {
            for (Map.Entry<Location, Material> entry : wallBlocks.entrySet()) {
                Location loc = entry.getKey();
                Material mat = entry.getValue();
                Bukkit.getRegionScheduler().run(plugin, loc, task -> {
                    loc.getBlock().setType(mat);
                });
            }
        }
        ScheduledTask t = dotonTasks.remove(uuid);
        if (t != null && !t.isCancelled()) {
            t.cancel();
        }
    }
    
    
    public void castShinraTensei(Player caster) {
        if (!NarutoPlugin.isNaruto(caster)) return;
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        if (!plugin.getDojutsuManager().hasRinnegan(uuid)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn cần Rinnegan để sử dụng thuật này!"));
            return;
        }
        
        long cost = plugin.getConfig().getLong("costs.shinra", 1000000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        ultimateTreatment(caster, "神羅天征", "Shinra Tensei — Vạn Tượng Thiên Dẫn", Sound.ENTITY_WITHER_SPAWN);
        
        caster.getScheduler().run(plugin, task -> {
            Location loc = caster.getLocation();
            double radius = plugin.getConfig().getDouble("jutsu.shinra-radius", 15.0);
            double kb = plugin.getConfig().getDouble("jutsu.shinra-knockback", 2.5);
            double damage = applyUchihaDamageBonus(uuid, plugin.getConfig().getDouble("jutsu.shinra-damage", 30.0));
            
            Bukkit.getRegionScheduler().run(plugin, loc, t -> {
                World world = loc.getWorld();
                world.spawnParticle(Particle.EXPLOSION_EMITTER, loc, 1);
                
                for (double r = 1; r <= radius; r += 2) {
                    for (int i = 0; i < 360; i += 20) {
                        double rad = Math.toRadians(i);
                        Location pLoc = loc.clone().add(Math.cos(rad) * r, 0.5, Math.sin(rad) * r);
                        world.spawnParticle(Particle.END_ROD, pLoc, 1, 0, 0, 0, 0);
                    }
                }
                
                for (Entity entity : world.getNearbyEntities(loc, radius, radius, radius)) {
                    if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                        Vector dir = target.getLocation().toVector().subtract(loc.toVector()).normalize();
                        if (Double.isNaN(dir.getX())) dir = new Vector(0, 1, 0);
                        target.setVelocity(dir.multiply(kb));
                        dealSkillDamage(target, caster);
                    }
                }
            });
        }, null);
    }
    
    public void castMeteor(Player caster) {
        if (!NarutoPlugin.isNaruto(caster)) return;
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        if (!plugin.getDojutsuManager().hasRinnegan(uuid)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn cần Rinnegan để sử dụng thuật này!"));
            return;
        }
        
        long cost = plugin.getConfig().getLong("costs.meteor", 3000000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        ultimateTreatment(caster, "隕石", "Triệu Hồi Thiên Thạch", Sound.ENTITY_ENDER_DRAGON_GROWL);
        serverBroadcast(caster, "Triệu Hồi Thiên Thạch");
        
        caster.getScheduler().run(plugin, task -> {
            RayTraceResult ray = caster.getWorld().rayTraceBlocks(caster.getEyeLocation(), caster.getEyeLocation().getDirection(), 100.0);
            Location targetLoc = ray != null && ray.getHitBlock() != null ? ray.getHitBlock().getLocation() : caster.getEyeLocation().add(caster.getEyeLocation().getDirection().multiply(50));
            
            Location spawnLoc = targetLoc.clone().add(0, 60, 0);
            
            Bukkit.getRegionScheduler().run(plugin, spawnLoc, t -> {
                LargeFireball meteor = spawnLoc.getWorld().spawn(spawnLoc, LargeFireball.class);
                meteor.setShooter(caster);
                meteor.setVelocity(new Vector(0, -2.5, 0));
                meteor.setYield(0f);
                
                AtomicInteger ticks = new AtomicInteger(0);
                Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, visualTask -> {
                    if (!meteor.isValid() || ticks.incrementAndGet() > 40) {
                        visualTask.cancel();
                        return;
                    }
                    meteor.getScheduler().run(plugin, mt -> {
                        Location mLoc = meteor.getLocation();
                        for (double theta = 0; theta <= Math.PI; theta += Math.PI / 8) {
                            for (double phi = 0; phi <= 2 * Math.PI; phi += Math.PI / 8) {
                                double r = 5.0;
                                double x = r * Math.sin(theta) * Math.cos(phi);
                                double y = r * Math.cos(theta);
                                double z = r * Math.sin(theta) * Math.sin(phi);
                                mLoc.getWorld().spawnParticle(Particle.FLAME, mLoc.clone().add(x, y, z), 1, 0, 0, 0, 0);
                                mLoc.getWorld().spawnParticle(Particle.SMOKE, mLoc.clone().add(x, y, z), 1, 0, 0, 0, 0.01);
                            }
                        }
                    }, null);
                }, 1L, 1L);
                
                meteor.getScheduler().runDelayed(plugin, dt -> {
                    if (meteor.isValid()) {
                        Location hitLoc = meteor.getLocation();
                        meteor.remove();
                        Bukkit.getRegionScheduler().run(plugin, hitLoc, ht -> {
                            double radius = plugin.getConfig().getDouble("jutsu.meteor-radius", 20.0);
                            double damage = applyUchihaDamageBonus(uuid, plugin.getConfig().getDouble("jutsu.meteor-damage", 100.0));
                            
                            World world = hitLoc.getWorld();
                            for (int i = 0; i < 5; i++) {
                                world.spawnParticle(Particle.EXPLOSION_EMITTER, hitLoc.clone().add(Math.random()*10-5, 0, Math.random()*10-5), 5);
                            }
                            world.spawnParticle(Particle.FLAME, hitLoc, 1000, radius, radius/2, radius, 0.5);
                            world.spawnParticle(Particle.LAVA, hitLoc, 500, radius, radius/2, radius, 0.5);
                            world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, hitLoc, 1000, radius, radius, radius, 0.1);
                            
                            screenShake(hitLoc, radius * 3, 0.8, 10);
                            
                            for (Entity entity : world.getNearbyEntities(hitLoc, radius, radius/2, radius)) {
                                if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                                    dealSkillDamage(target, caster);
                                    target.setFireTicks(200);
                                }
                            }
                        });
                    }
                }, null, 30L);
            });
        }, null);
    }
    
    public void castChibakuTensei(Player caster) {
        if (!NarutoPlugin.isNaruto(caster)) return;
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        if (!plugin.getDojutsuManager().hasRinnegan(uuid)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn cần Rinnegan để sử dụng thuật này!"));
            return;
        }
        
        long cost = plugin.getConfig().getLong("costs.chibaku", 3000000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        ultimateTreatment(caster, "地爆天星", "Chibaku Tensei — Địa Bộc Thiên Tinh", Sound.ENTITY_WITHER_SPAWN);
        serverBroadcast(caster, "Chibaku Tensei");
        
        caster.getScheduler().run(plugin, task -> {
            RayTraceResult ray = caster.getWorld().rayTraceBlocks(caster.getEyeLocation(), caster.getEyeLocation().getDirection(), 100.0);
            Location targetLoc = ray != null && ray.getHitBlock() != null ? ray.getHitBlock().getLocation() : caster.getEyeLocation().add(caster.getEyeLocation().getDirection().multiply(50));
            Location center = targetLoc.clone().add(0, 15, 0);
            
            double radius = plugin.getConfig().getDouble("jutsu.chibaku-radius", 20.0);
            double damagePerTick = applyUchihaDamageBonus(uuid, plugin.getConfig().getDouble("jutsu.chibaku-damage", 15.0));
            
            AtomicInteger ticks = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                if (ticks.addAndGet(5) > 100) {
                    t.cancel();
                    return;
                }
                
                Bukkit.getRegionScheduler().run(plugin, center, rt -> {
                    World world = center.getWorld();
                    world.spawnParticle(Particle.PORTAL, center, 100, 2, 2, 2, 0.1);
                    world.spawnParticle(Particle.END_ROD, center, 20, 1, 1, 1, 0.05);
                    
                    for (int i = 0; i < 50; i++) {
                        double phi = Math.random() * Math.PI * 2;
                        double theta = Math.random() * Math.PI;
                        double r = radius * Math.random();
                        double x = r * Math.sin(theta) * Math.cos(phi);
                        double y = r * Math.sin(theta) * Math.sin(phi);
                        double z = r * Math.cos(theta);
                        world.spawnParticle(Particle.BLOCK_MARKER, center.clone().add(x, y, z), 1, Material.STONE.createBlockData());
                    }
                    
                    for (Entity entity : world.getNearbyEntities(center, radius, radius, radius)) {
                        if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                            target.getScheduler().run(plugin, et -> {
                                Vector toCenter = center.toVector().subtract(target.getLocation().toVector()).normalize().multiply(0.5);
                                target.setVelocity(toCenter);
                                target.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 10, 1, false, false, false));
                                dealSkillDamage(target, caster);
                            }, null);
                        }
                    }
                });
            }, 1L, 5L);
        }, null);
    }
    

    public void castRasengan(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.rasengan", 100000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;
        
        serverBroadcast(caster, "Rasengan");
        
        caster.getScheduler().run(plugin, task -> {
            Vector dir = caster.getLocation().getDirection().normalize().multiply(1.5);
            caster.setVelocity(dir);
            
            Location loc = caster.getLocation();
            loc.getWorld().spawnParticle(Particle.SWEEP_ATTACK, loc.add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0);
            loc.getWorld().playSound(loc, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.0f, 1.0f);
            
            for (Entity entity : caster.getNearbyEntities(2.0, 2.0, 2.0)) {
                if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                    target.getScheduler().run(plugin, t -> {
                        dealSkillDamage(target, caster);
                        target.setVelocity(new Vector(0, 1.2, 0));
                    }, null);
                }
            }
        }, null);
    }

    public void castRasenshuriken(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.rasenshuriken", 300000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;
        
        serverBroadcast(caster, "Rasenshuriken");
        
        caster.getScheduler().run(plugin, task -> {
            org.bukkit.entity.Snowball projectile = caster.launchProjectile(org.bukkit.entity.Snowball.class);
            projectile.setVelocity(caster.getLocation().getDirection().multiply(2.0));
            projectile.setGravity(false);
            
            AtomicInteger ticks = new AtomicInteger(0);
            ScheduledTask projTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                if (ticks.incrementAndGet() > 100 || !projectile.isValid()) {
                    if (projectile.isValid()) {
                        projectile.getScheduler().run(plugin, pt -> projectile.remove(), null);
                    }
                    t.cancel();
                    return;
                }
                
                projectile.getScheduler().run(plugin, pt -> {
                    Location loc = projectile.getLocation();
                    loc.getWorld().spawnParticle(Particle.CLOUD, loc, 10, 0.2, 0.2, 0.2, 0.1);
                    
                    if (ticks.get() % 5 == 0) {
                        for (Entity e : projectile.getNearbyEntities(1.5, 1.5, 1.5)) {
                            if (e instanceof LivingEntity target && !e.equals(caster)) {
                                explodeRasenshuriken(loc, caster);
                                projectile.remove();
                                t.cancel();
                                return;
                            }
                        }
                    }
                }, null);
            }, 1L, 1L);
        }, null);
    }
    
    private void explodeRasenshuriken(Location center, Player caster) {
        center.getWorld().playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 1.0f);
        screenShake(center, 15.0, 0.2, 3);
        
        AtomicInteger ticks = new AtomicInteger(0);
        Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            if (ticks.incrementAndGet() > 40) {
                task.cancel();
                return;
            }
            
            Bukkit.getRegionScheduler().run(plugin, center, t -> {
                center.getWorld().spawnParticle(Particle.SWEEP_ATTACK, center, 50, 4.0, 4.0, 4.0, 0.1);
                center.getWorld().spawnParticle(Particle.SONIC_BOOM, center, 5, 2.0, 2.0, 2.0, 0.1);
                
                for (Entity e : center.getWorld().getNearbyEntities(center, 5.0, 5.0, 5.0)) {
                    if (e instanceof LivingEntity target && !e.equals(caster)) {
                        target.getScheduler().run(plugin, tt -> {
                            Vector pull = center.toVector().subtract(target.getLocation().toVector()).normalize().multiply(0.2);
                            target.setVelocity(pull);
                            dealSkillDamage(target, caster);
                        }, null);
                    }
                }
            });
        }, 1L, 1L);
    }
    
    public void castKageBunshin(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.kagebunshin", 200000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;
        
        serverBroadcast(caster, "Kage Bunshin no Jutsu");
        
        caster.getScheduler().run(plugin, task -> {
            Location loc = caster.getLocation();
            loc.getWorld().playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 1.5f);
            loc.getWorld().spawnParticle(Particle.CLOUD, loc, 30, 1.0, 1.0, 1.0, 0.1);
            
            for (int i = 0; i < 3; i++) {
                Location spawnLoc = loc.clone().add(ThreadLocalRandom.current().nextDouble(-2, 2), 0, ThreadLocalRandom.current().nextDouble(-2, 2));
                
                org.bukkit.entity.Zombie bunshin = loc.getWorld().spawn(spawnLoc, org.bukkit.entity.Zombie.class, z -> {
                    z.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(plugin, "naruto_clone"), org.bukkit.persistence.PersistentDataType.STRING, caster.getUniqueId().toString());
                    z.customName(Component.text(caster.getName()));
                    z.setCustomNameVisible(true);
                    z.setAdult();
                    if (caster.getEquipment() != null) {
                        z.getEquipment().setArmorContents(caster.getEquipment().getArmorContents());
                        z.getEquipment().setItemInMainHand(caster.getEquipment().getItemInMainHand());
                        z.getEquipment().setItemInOffHand(caster.getEquipment().getItemInOffHand());
                        z.getEquipment().setItemInMainHandDropChance(0f);
                        z.getEquipment().setItemInOffHandDropChance(0f);
                        z.getEquipment().setHelmetDropChance(0f);
                        z.getEquipment().setChestplateDropChance(0f);
                        z.getEquipment().setLeggingsDropChance(0f);
                        z.getEquipment().setBootsDropChance(0f);
                    }
                    z.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 1200, 1));
                    z.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 1200, 0));
                });
                
                if (bunshin != null) {
                    bunshin.getScheduler().runDelayed(plugin, t -> {
                        if (bunshin.isValid()) {
                            bunshin.getWorld().spawnParticle(Particle.CLOUD, bunshin.getLocation(), 10, 0.5, 0.5, 0.5, 0.1);
                            bunshin.remove();
                        }
                    }, null, 1200L);
                }
            }
        }, null);
    }

    public void castMokuryu(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.mokuryu", 250000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;
        
        serverBroadcast(caster, "Mokuton: Mokuryu");
        
        caster.getScheduler().run(plugin, task -> {
            org.bukkit.entity.ArmorStand dragon = caster.getWorld().spawn(caster.getLocation(), org.bukkit.entity.ArmorStand.class);
            dragon.setVisible(false);
            dragon.setGravity(false);
            dragon.setMarker(true);
            
            AtomicInteger ticks = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                if (ticks.incrementAndGet() > 100 || !dragon.isValid()) {
                    if (dragon.isValid()) {
                        dragon.getScheduler().run(plugin, dt -> dragon.remove(), null);
                    }
                    t.cancel();
                    return;
                }
                
                dragon.getScheduler().run(plugin, dt -> {
                    dragon.teleport(dragon.getLocation().add(caster.getLocation().getDirection().multiply(1.5)));
                    Location loc = dragon.getLocation();
                    loc.getWorld().spawnParticle(Particle.BLOCK, loc, 20, 0.5, 0.5, 0.5, 0, Bukkit.createBlockData(Material.OAK_WOOD));
                    
                    for (Entity e : dragon.getNearbyEntities(2.0, 2.0, 2.0)) {
                        if (e instanceof LivingEntity target && !e.equals(caster)) {
                            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 2));
                            dealSkillDamage(target, caster);
                            if (target instanceof Player pTarget) {
                                long steal = 50000000L;
                                plugin.getChakraManager().consumeChakra(pTarget.getUniqueId(), steal);
                                plugin.getChakraManager().addChakra(uuid, steal);
                            }
                            dragon.remove();
                            t.cancel();
                            return;
                        }
                    }
                }, null);
            }, 1L, 1L);
        }, null);
    }

    public void castJukaiKoutan(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.jukaikoutan", 500000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;
        
        serverBroadcast(caster, "Mokuton: Jukai Koutan");
        
        caster.getScheduler().run(plugin, task -> {
            Location center = caster.getLocation();
            int radius = 7;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    for (int y = -2; y <= 3; y++) {
                        if (x*x + z*z > radius*radius) continue;
                        if (ThreadLocalRandom.current().nextDouble() > 0.3) continue;
                        
                        Location blockLoc = center.clone().add(x, y, z);
                        Block block = blockLoc.getBlock();
                        if (block.getType() == Material.AIR || block.getType() == Material.SHORT_GRASS) {
                            Material type = ThreadLocalRandom.current().nextBoolean() ? Material.OAK_WOOD : Material.OAK_LEAVES;
                            block.setType(type);
                            
                            Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> {
                                Bukkit.getRegionScheduler().run(plugin, blockLoc, bt -> {
                                    if (block.getType() == Material.OAK_WOOD || block.getType() == Material.OAK_LEAVES) {
                                        block.setType(Material.AIR);
                                    }
                                });
                            }, 200L);
                        }
                    }
                }
            }
        }, null);
    }

    public void castKaiten(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.kaiten", 200000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;
        
        serverBroadcast(caster, "Kaiten");
        
        caster.getScheduler().run(plugin, task -> {
            caster.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 60, 4));
            AtomicInteger ticks = new AtomicInteger(0);
            
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                if (ticks.incrementAndGet() > 60 || !caster.isOnline()) {
                    t.cancel();
                    return;
                }
                
                caster.getScheduler().run(plugin, ct -> {
                    Location loc = caster.getLocation().add(0, 1, 0);
                    loc.getWorld().playSound(loc, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.5f, 1.5f);
                    
                    double radius = 3.0;
                    for (double i = 0; i <= Math.PI; i += Math.PI / 10) {
                        double y = radius * Math.cos(i);
                        for (double a = 0; a < Math.PI * 2; a+= Math.PI / 10) {
                            double x = Math.cos(a) * radius * Math.sin(i);
                            double z = Math.sin(a) * radius * Math.sin(i);
                            loc.add(x, y, z);
                            loc.getWorld().spawnParticle(Particle.CLOUD, loc, 1, 0, 0, 0, 0);
                            loc.subtract(x, y, z);
                        }
                    }
                    
                    for (Entity e : caster.getNearbyEntities(radius, radius, radius)) {
                        if (e instanceof LivingEntity target && !e.equals(caster)) {
                            Vector push = target.getLocation().toVector().subtract(caster.getLocation().toVector()).normalize().multiply(1.5);
                            target.setVelocity(push);
                            dealSkillDamage(target, caster);
                        }
                    }
                }, null);
            }, 1L, 1L);
        }, null);
    }

    public void cast64Palms(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.64palms", 300000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;
        
        caster.getScheduler().run(plugin, task -> {
            Entity targetEntity = null;
            for (Entity e : caster.getNearbyEntities(3.0, 3.0, 3.0)) {
                if (e instanceof LivingEntity && !e.equals(caster)) {
                    targetEntity = e;
                    break;
                }
            }
            
            if (targetEntity == null) {
                caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông có mục tiêu ở gần!"));
                return;
            }
            
            serverBroadcast(caster, "Hakke Rokujuuyon Shou");
            LivingEntity target = (LivingEntity) targetEntity;
            
            AtomicInteger hits = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                if (hits.incrementAndGet() > 64 || !target.isValid() || !caster.isOnline()) {
                    if (target instanceof Player pTarget) {
                        plugin.getChakraManager().emptyChakra(pTarget.getUniqueId());
                        pTarget.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cToàn bộ Chakra đã bị phong ấn!"));
                    }
                    t.cancel();
                    return;
                }
                
                caster.getScheduler().run(plugin, ct -> {
                    target.getScheduler().run(plugin, tt -> {
                        caster.teleport(target.getLocation().add(target.getLocation().getDirection().multiply(1.5)));
                        dealSkillDamage(target, caster);
                        target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0, 1, 0), 10, 0.5, 0.5, 0.5, 0.1);
                        target.getWorld().playSound(target.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.0f, 1.5f);
                        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 10, 5));
                    }, null);
                }, null);
            }, 1L, 1L);
        }, null);
    }

    public void castKamui(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.kamui", 400000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;
        
        serverBroadcast(caster, "Kamui");
        
        caster.getScheduler().run(plugin, task -> {
            caster.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 100, 1));
            caster.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 100, 4));
            caster.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100, 4));
            caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.5f);
            caster.getWorld().spawnParticle(Particle.PORTAL, caster.getLocation(), 100, 1.0, 1.0, 1.0, 0.5);
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aĐã kích hoạt Kamui (Xuyên thấu) trong 5 giây!"));
        }, null);
    }

    public void castTsukuyomi(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.tsukuyomi", 400000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;
        
        caster.getScheduler().run(plugin, task -> {
            RayTraceResult result = caster.getWorld().rayTraceEntities(caster.getEyeLocation(), caster.getLocation().getDirection(), 20.0, e -> e instanceof LivingEntity && !e.equals(caster));
            if (result != null && result.getHitEntity() instanceof Player target) {
                serverBroadcast(caster, "Tsukuyomi");
                
                Location casterOriginal = caster.getLocation();
                Location targetOriginal = target.getLocation();
                
                org.bukkit.World tWorld = Bukkit.getWorld("tsukuyomi");
                if (tWorld == null) {
                    caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cLỗi: Không tìm thấy không gian Tsukuyomi!"));
                    return;
                }
                
                double rx = ThreadLocalRandom.current().nextDouble() * 10000 - 5000;
                double rz = ThreadLocalRandom.current().nextDouble() * 10000 - 5000;
                Location center = new Location(tWorld, rx, 51.0, rz);
                
                target.teleportAsync(center).thenAccept(success -> {
                    if (success) {
                        target.getScheduler().run(plugin, t -> {
                            target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 200, 1));
                            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 200, 10));
                            target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 200, 128));
                            target.showTitle(Title.title(
                                Component.text("TSUKUYOMI").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED),
                                Component.text("Không gian ảo thuật").color(net.kyori.adventure.text.format.NamedTextColor.GRAY),
                                Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(8), Duration.ofMillis(500))
                            ));
                            target.playSound(target.getLocation(), Sound.AMBIENT_CAVE, 1.0f, 0.5f);
                        }, null);
                        
                        Location casterLoc = center.clone().add(3, 0, 0);
                        casterLoc.setDirection(center.toVector().subtract(casterLoc.toVector()));
                        caster.teleportAsync(casterLoc).thenAccept(successCaster -> {
                            if (successCaster) {
                                caster.getScheduler().run(plugin, tc -> {
                                    caster.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 200, 4));
                                    caster.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 2));
                                    caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Tsukuyomi] Bạn có 10 giây để hành hạ mục tiêu!"));
                                }, null);
                                
                                Bukkit.getGlobalRegionScheduler().runDelayed(plugin, returnTask -> {
                                    if (target.isOnline()) {
                                        target.teleportAsync(targetOriginal).thenAccept(s -> {
                                            if (s) {
                                                target.getScheduler().run(plugin, tr -> {
                                                    double maxHealth = target.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
                                                    dealSkillDamage(target, caster);
                                                    target.removePotionEffect(PotionEffectType.BLINDNESS);
                                                    target.removePotionEffect(PotionEffectType.SLOWNESS);
                                                    target.removePotionEffect(PotionEffectType.JUMP_BOOST);
                                                    target.getWorld().playSound(target.getLocation(), Sound.ENTITY_PLAYER_HURT, 1.0f, 1.0f);
                                                }, null);
                                            }
                                        });
                                    }
                                    if (caster.isOnline()) {
                                        caster.teleportAsync(casterOriginal).thenAccept(s -> {
                                            if (s) {
                                                caster.getScheduler().run(plugin, cr -> {
                                                    caster.removePotionEffect(PotionEffectType.STRENGTH);
                                                    caster.removePotionEffect(PotionEffectType.SPEED);
                                                }, null);
                                            }
                                        });
                                    }
                                }, 200L);
                            }
                        });
                    }
                });
            } else {
                caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông trúng Ninja nào!"));
                plugin.getChakraManager().addChakra(uuid, cost);
            }
        }, null);
    }

    private final Map<UUID, Location> raijinMarkers = new ConcurrentHashMap<>();

    public void castRaijin(Player caster) {
        UUID uuid = caster.getUniqueId();
        
        if (raijinMarkers.containsKey(uuid)) {
            Location mark = raijinMarkers.remove(uuid);
            caster.getScheduler().run(plugin, task -> {
                caster.teleportAsync(mark).thenAccept(success -> {
                    if (success) {
                        caster.getWorld().playSound(mark, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.5f);
                        caster.getWorld().spawnParticle(Particle.FLASH, mark, 10, 0.5, 0.5, 0.5, 0);
                    }
                });
            }, null);
            return;
        }
        
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.raijin", 100000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;
        
        caster.getScheduler().run(plugin, task -> {
            org.bukkit.entity.Arrow kunai = caster.launchProjectile(org.bukkit.entity.Arrow.class);
            kunai.setPickupStatus(org.bukkit.entity.AbstractArrow.PickupStatus.DISALLOWED);
            kunai.setVelocity(caster.getLocation().getDirection().multiply(2.5));
            caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_ARROW_SHOOT, 1.0f, 1.0f);
            
            AtomicInteger ticks = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                if (ticks.incrementAndGet() > 100 || !kunai.isValid()) {
                    if (kunai.isValid()) {
                        kunai.getScheduler().run(plugin, kt -> kunai.remove(), null);
                    }
                    t.cancel();
                    return;
                }
                kunai.getScheduler().run(plugin, kt -> {
                    Location loc = kunai.getLocation();
                    loc.getWorld().spawnParticle(Particle.END_ROD, loc, 2, 0, 0, 0, 0);
                    if (kunai.isOnGround()) {
                        raijinMarkers.put(uuid, loc);
                        caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&eĐã đặt dấu ấn Hiraishin. Dùng chiêu lần nữa để dịch chuyển!"));
                        kunai.remove();
                        t.cancel();
                        
                        Bukkit.getGlobalRegionScheduler().runDelayed(plugin, dt -> {
                            raijinMarkers.remove(uuid);
                        }, 200L);
                    }
                }, null);
            }, 1L, 1L);
        }, null);
    }

    private final Map<UUID, Integer> activeGates = new ConcurrentHashMap<>();
    
    public void toggle8Gates(Player caster, int gateLevel) {
        UUID uuid = caster.getUniqueId();
        if (gateLevel < 1 || gateLevel > 8) return;
        
        if (gateLevel == 8) {
            serverBroadcast(caster, "Hachimon Tonkou: Shi Mon (Tử Môn)!");
        } else {
            serverBroadcast(caster, "Hachimon Tonkou: Cổng " + gateLevel);
        }
        
        activeGates.put(uuid, gateLevel);
        
        caster.getScheduler().run(plugin, task -> {
            caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 1.5f);
            
            AtomicInteger ticks = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                int currentGate = activeGates.getOrDefault(uuid, 0);
                if (currentGate != gateLevel || !caster.isOnline() || ticks.incrementAndGet() > 300) {
                    activeGates.remove(uuid);
                    if (gateLevel == 8 && caster.isOnline()) {
                        caster.getScheduler().run(plugin, ct -> {
                            caster.setHealth(0.0);
                            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cSinh lực cạn kiệt do mở Tử Môn..."));
                        }, null);
                    }
                    t.cancel();
                    return;
                }
                
                caster.getScheduler().run(plugin, ct -> {
                    caster.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, gateLevel - 1));
                    caster.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 40, gateLevel - 1));
                    caster.getWorld().spawnParticle(gateLevel >= 7 ? Particle.FLAME : Particle.CLOUD, caster.getLocation().add(0, 1, 0), 10 * gateLevel, 0.5, 0.5, 0.5, 0.1);
                    
                    if (ticks.get() % 20 == 0) {
                        caster.damage((double) gateLevel);
                    }
                }, null);
            }, 1L, 1L);
        }, null);
    }

    public void castShikiFuujin(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.shikifuujin", 500000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;

        caster.getScheduler().run(plugin, task -> {
            RayTraceResult result = caster.getWorld().rayTraceEntities(caster.getEyeLocation(), caster.getLocation().getDirection(), 10.0, e -> e instanceof LivingEntity && !e.equals(caster));
            if (result != null && result.getHitEntity() instanceof LivingEntity target) {
                serverBroadcast(caster, "Shiki Fuujin (Thi Quỷ Phong Tận)!");
                caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.0f, 0.5f);
                caster.getWorld().spawnParticle(Particle.SOUL, caster.getLocation().add(0, 1, 0), 100, 1.0, 1.0, 1.0, 0.1);
                
                target.getScheduler().run(plugin, t -> {
                    target.setHealth(0.0);
                }, null);
                
                caster.getScheduler().run(plugin, c -> {
                    caster.setHealth(0.0);
                    caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn đã hi sinh tính mạng để thi triển Thi Quỷ Phong Tận!"));
                }, null);
            } else {
                caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông có mục tiêu nào đủ gần!"));
                plugin.getChakraManager().addChakra(uuid, cost);
            }
        }, null);
    }

    public void castGoukaMekkyaku(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.goukamekkyaku", 300000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;

        serverBroadcast(caster, "Katon: Gouka Mekkyaku!");
        caster.getScheduler().run(plugin, task -> {
            caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_ENDER_DRAGON_SHOOT, 1.0f, 1.0f);
            Location startLoc = caster.getEyeLocation();
            org.bukkit.util.Vector dir = startLoc.getDirection().normalize();
            
            AtomicInteger step = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                int s = step.getAndIncrement();
                if (s > 20) {
                    t.cancel();
                    return;
                }
                caster.getScheduler().run(plugin, ct -> {
                    Location center = startLoc.clone().add(dir.clone().multiply(s * 1.5));
                    for (int x = -3; x <= 3; x++) {
                        for (int y = -1; y <= 3; y++) {
                            org.bukkit.util.Vector right = dir.clone().crossProduct(new org.bukkit.util.Vector(0, 1, 0)).normalize();
                            Location particleLoc = center.clone().add(right.multiply(x)).add(0, y, 0);
                            particleLoc.getWorld().spawnParticle(Particle.FLAME, particleLoc, 5, 0.2, 0.2, 0.2, 0.05);
                        }
                    }
                    center.getWorld().getNearbyEntities(center, 4, 4, 4).forEach(e -> {
                        if (e instanceof LivingEntity le && !e.equals(caster)) {
                            dealSkillDamage(le, caster);
                            le.setFireTicks(100);
                        }
                    });
                }, null);
            }, 1L, 2L);
        }, null);
    }

    private final Map<Location, Material> originalBlocks = new ConcurrentHashMap<>();

    public void castMyoujinmon(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.myoujinmon", 300000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;

        serverBroadcast(caster, "Myoujinmon (Minh Thần Môn)!");
        caster.getScheduler().run(plugin, task -> {
            caster.getWorld().playSound(caster.getLocation(), Sound.BLOCK_ANVIL_LAND, 1.0f, 0.5f);
            caster.getNearbyEntities(10, 10, 10).forEach(e -> {
                if (e instanceof LivingEntity le && !e.equals(caster)) {
                    le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 200, 10));
                    Location loc = le.getLocation();
                    java.util.List<Location> gates = java.util.List.of(loc.clone().add(0, 2, 0), loc.clone().add(1, 2, 0), loc.clone().add(-1, 2, 0));
                    for (Location gl : gates) {
                        if (gl.getBlock().getType() == Material.AIR) {
                            originalBlocks.put(gl.getBlock().getLocation(), Material.AIR);
                            gl.getBlock().setType(Material.RED_CONCRETE);
                        }
                    }
                    Bukkit.getGlobalRegionScheduler().runDelayed(plugin, dt -> {
                        for (Location gl : gates) {
                            if (gl.getBlock().getType() == Material.RED_CONCRETE) {
                                gl.getBlock().setType(Material.AIR);
                                originalBlocks.remove(gl.getBlock().getLocation());
                            }
                        }
                    }, 200L);
                }
            });
        }, null);
    }

    public void castEdoTensei(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.edotensei", 400000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;

        serverBroadcast(caster, "Kuchiyose: Edo Tensei!");
        caster.getScheduler().run(plugin, task -> {
            caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_ZOMBIE_VILLAGER_CURE, 1.0f, 0.5f);
            for (int i = 0; i < 3; i++) {
                Location spawnLoc = caster.getLocation().add(Math.random() * 4 - 2, 0, Math.random() * 4 - 2);
                
                org.bukkit.entity.WitherSkeleton edo = caster.getWorld().spawn(spawnLoc, org.bukkit.entity.WitherSkeleton.class, z -> {
                    z.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(plugin, "naruto_clone"), org.bukkit.persistence.PersistentDataType.STRING, caster.getUniqueId().toString());
                    z.customName(Component.text("Edo Tensei", net.kyori.adventure.text.format.NamedTextColor.RED));
                    z.setCustomNameVisible(true);
                    z.getEquipment().setItemInMainHand(new org.bukkit.inventory.ItemStack(Material.IRON_SWORD));
                    z.getEquipment().setItemInMainHandDropChance(0f);
                    z.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 1200, 2));
                    z.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 1200, 1));
                    z.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 1200, 0));
                });
                
                if (edo != null) {
                    edo.getScheduler().runDelayed(plugin, dt -> {
                        if (edo.isValid()) {
                            edo.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, edo.getLocation(), 20, 0.5, 0.5, 0.5, 0.05);
                            edo.remove();
                        }
                    }, null, 1200L);
                }
            }
        }, null);
    }

    public void castKamuiAbsorb(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.kamuiabsorb", 400000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;

        caster.getScheduler().run(plugin, task -> {
            RayTraceResult result = caster.getWorld().rayTraceEntities(caster.getEyeLocation(), caster.getLocation().getDirection(), 15.0, e -> e instanceof LivingEntity && !e.equals(caster));
            if (result != null && result.getHitEntity() instanceof LivingEntity target) {
                serverBroadcast(caster, "Kamui!");
                target.getScheduler().run(plugin, tt -> {
                    org.bukkit.World kamuiWorld = Bukkit.getWorld("kamui");
                    if (kamuiWorld == null) {
                        caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cThế giới Kamui chưa được tạo!"));
                        return;
                    }
                    
                    Location originalLoc = target.getLocation();
                    Location prisonLoc = new Location(kamuiWorld, originalLoc.getX(), 100, originalLoc.getZ(), originalLoc.getYaw(), originalLoc.getPitch());
                    
                    target.teleportAsync(prisonLoc).thenAccept(success -> {
                        if (success) {
                            target.getWorld().spawnParticle(Particle.PORTAL, originalLoc, 50, 0.5, 1.0, 0.5, 0.5);
                            target.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&4Bạn đã bị hút vào Dị giới Kamui!"));
                        }
                    });
                }, null);
            } else {
                caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông trúng mục tiêu nào!"));
                plugin.getChakraManager().addChakra(uuid, cost);
            }
        }, null);
    }
    
    public void castKamuiTp(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long cost = plugin.getConfig().getLong("costs.kamuitp", 200000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        serverBroadcast(caster, "Kamui Dị Giới");
        caster.getScheduler().run(plugin, task -> {
            World kamuiWorld = Bukkit.getWorld("kamui");
            if (kamuiWorld == null) {
                caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cThế giới Kamui chưa được khởi tạo!"));
                return;
            }
            
            if (caster.getWorld().equals(kamuiWorld)) {
                Location returnLoc = kamuiReturnLocations.remove(uuid);
                if (returnLoc == null) {
                    returnLoc = Bukkit.getWorlds().get(0).getSpawnLocation();
                }
                final Location finalLoc = returnLoc;
                caster.teleportAsync(finalLoc).thenAccept(success -> {
                    if (success) {
                        caster.getWorld().spawnParticle(Particle.PORTAL, finalLoc, 100, 1.0, 1.0, 1.0, 0.5);
                        caster.getWorld().playSound(finalLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
                        caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aĐã thoát khỏi Dị giới Kamui!"));
                    }
                });
            } else {
                kamuiReturnLocations.put(uuid, caster.getLocation());
                Location tpLoc = new Location(kamuiWorld, caster.getLocation().getX(), 80, caster.getLocation().getZ(), caster.getLocation().getYaw(), caster.getLocation().getPitch());
                caster.teleportAsync(tpLoc).thenAccept(success -> {
                    if (success) {
                        caster.getWorld().spawnParticle(Particle.PORTAL, tpLoc, 100, 1.0, 1.0, 1.0, 0.5);
                        caster.getWorld().playSound(tpLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
                        caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&5Bạn đã tiến vào Dị giới Kamui!"));
                    }
                });
            }
        }, null);
    }

    public void castBijuudama(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.bijuudama", 500000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;

        serverBroadcast(caster, "Bijuudama (Bom Vĩ Thú)!");
        caster.getScheduler().run(plugin, task -> {
            caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_WITHER_SHOOT, 1.0f, 0.5f);
            org.bukkit.entity.WitherSkull skull = caster.launchProjectile(org.bukkit.entity.WitherSkull.class);
            skull.setCharged(true);
            skull.setVelocity(caster.getLocation().getDirection().multiply(3.0));
            skull.setYield(10.0f);
            skull.setIsIncendiary(true);
        }, null);
    }

    public void castAmenotejikara(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.amenotejikara", 200000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;

        caster.getScheduler().run(plugin, task -> {
            RayTraceResult result = caster.getWorld().rayTraceEntities(caster.getEyeLocation(), caster.getLocation().getDirection(), 30.0, e -> e instanceof LivingEntity && !e.equals(caster));
            if (result != null && result.getHitEntity() instanceof LivingEntity target) {
                serverBroadcast(caster, "Amenotejikara!");
                Location casterLoc = caster.getLocation();
                Location targetLoc = target.getLocation();
                
                caster.getWorld().playSound(casterLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.5f);
                caster.getWorld().spawnParticle(Particle.PORTAL, casterLoc, 50, 0.5, 1.0, 0.5, 0.5);
                
                caster.teleportAsync(targetLoc);
                target.getScheduler().run(plugin, tt -> {
                    target.teleportAsync(casterLoc);
                    target.getWorld().playSound(targetLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.5f);
                    target.getWorld().spawnParticle(Particle.PORTAL, targetLoc, 50, 0.5, 1.0, 0.5, 0.5);
                }, null);
            } else {
                caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông có mục tiêu trong tầm nhìn!"));
                plugin.getChakraManager().addChakra(uuid, cost);
            }
        }, null);
    }

    public void castKarasuBunshin(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.karasubunshin", 150000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;

        serverBroadcast(caster, "Karasu Bunshin!");
        caster.getScheduler().run(plugin, task -> {
            Location originalLoc = caster.getLocation();
            
            for (int i = 0; i < 5; i++) {
                org.bukkit.entity.Bat bat = caster.getWorld().spawn(originalLoc.clone().add(0, 1, 0), org.bukkit.entity.Bat.class);
                bat.getScheduler().runDelayed(plugin, dt -> {
                    if (bat.isValid()) bat.remove();
                }, null, 100L);
            }
            
            originalLoc.getWorld().spawnParticle(Particle.SQUID_INK, originalLoc, 100, 1.0, 1.0, 1.0, 0.1);
            originalLoc.getWorld().playSound(originalLoc, Sound.ENTITY_BAT_TAKEOFF, 1.0f, 1.0f);
            
            Location fallback = originalLoc.clone().add(originalLoc.getDirection().multiply(-10));
            fallback.setY(caster.getWorld().getHighestBlockYAt(fallback));
            
            caster.teleportAsync(fallback.add(0, 1, 0)).thenAccept(success -> {
                if (success) {
                    caster.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 60, 1));
                }
            });
        }, null);
    }

    public void castAshBones(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.ashbones", 1000000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;

        serverBroadcast(caster, "Tomogoroshi no Haikotsu (Tro Cốt Hủy Diệt)!");
        caster.getScheduler().run(plugin, task -> {
            caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_SKELETON_SHOOT, 1.0f, 0.5f);
            org.bukkit.entity.Snowball bone = caster.launchProjectile(org.bukkit.entity.Snowball.class);
            bone.setItem(new org.bukkit.inventory.ItemStack(Material.BONE));
            bone.setVelocity(caster.getLocation().getDirection().multiply(2.0));
            
            AtomicInteger ticks = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                if (ticks.incrementAndGet() > 100 || !bone.isValid()) {
                    if (bone.isValid()) {
                        bone.getScheduler().run(plugin, bt -> bone.remove(), null);
                    }
                    t.cancel();
                    return;
                }
                bone.getScheduler().run(plugin, kt -> {
                    bone.getWorld().spawnParticle(Particle.ASH, bone.getLocation(), 10, 0.1, 0.1, 0.1, 0);
                    
                    for (org.bukkit.entity.Entity e : bone.getNearbyEntities(1.5, 1.5, 1.5)) {
                        if (e instanceof LivingEntity target && !e.equals(caster)) {
                            target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 60, 5));
                            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 10));
                            target.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, target.getLocation(), 100, 0.5, 1.0, 0.5, 0.1);
                            target.getWorld().playSound(target.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 1.0f, 1.0f);
                            
                            Bukkit.getGlobalRegionScheduler().runDelayed(plugin, dt -> {
                                target.getScheduler().run(plugin, dt2 -> {
                                    target.setHealth(0.0);
                                }, null);
                            }, 60L);
                            
                            bone.remove();
                            t.cancel();
                            break;
                        }
                    }
                }, null);
            }, 1L, 1L);
        }, null);
    }

    public void castGoldenWheel(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.goldenwheel", 1000000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;

        serverBroadcast(caster, "Kinrin Tensei Baku (Kim Luân Chuyển Sinh Bạo)!");
        caster.getScheduler().run(plugin, task -> {
            caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_ENDER_DRAGON_SHOOT, 1.0f, 0.5f);
            
            Location startLoc = caster.getEyeLocation();
            org.bukkit.util.Vector dir = startLoc.getDirection().normalize();
            
            AtomicInteger step = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                int s = step.getAndIncrement();
                if (s > 40) {
                    t.cancel();
                    return;
                }
                caster.getScheduler().run(plugin, ct -> {
                    Location center = startLoc.clone().add(dir.clone().multiply(s));
                    for (int x = -1; x <= 1; x++) {
                        for (int y = -5; y <= 5; y++) {
                            org.bukkit.util.Vector right = dir.clone().crossProduct(new org.bukkit.util.Vector(0, 1, 0)).normalize();
                            Location particleLoc = center.clone().add(right.multiply(x)).add(0, y, 0);
                            particleLoc.getWorld().spawnParticle(Particle.GLOW, particleLoc, 5, 0.1, 0.1, 0.1, 0);
                        }
                    }
                    center.getWorld().getNearbyEntities(center, 3, 5, 3).forEach(e -> {
                        if (e instanceof LivingEntity le && !e.equals(caster)) {
                            dealSkillDamage(le, caster);
                            le.getWorld().spawnParticle(Particle.EXPLOSION, le.getLocation(), 1);
                        }
                    });
                }, null);
            }, 1L, 1L);
        }, null);
    }
    
    public void castJouganWeakness(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.jouganweakness", 200000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;

        caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&b[Jougan] Bạn đã nhìn thấy điểm yếu tuyệt đối của mọi kẻ địch!"));
        caster.getWorld().playSound(caster.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 2.0f);
        caster.getWorld().spawnParticle(Particle.END_ROD, caster.getLocation().add(0, 1, 0), 50, 0.5, 1.0, 0.5, 0.1);
        
        plugin.getDojutsuManager().setJouganCritical(uuid, true);
        
        Bukkit.getGlobalRegionScheduler().runDelayed(plugin, dt -> {
            plugin.getDojutsuManager().setJouganCritical(uuid, false);
        }, 200L);
    }
    
    public void castBloodDragon(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        long cost = plugin.getConfig().getLong("costs.blooddragon", 400000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) return;

        serverBroadcast(caster, "Huyết Long Thăng Thiên!");
        caster.getScheduler().run(plugin, task -> {
            caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 1.5f);
            
            Location startLoc = caster.getEyeLocation();
            org.bukkit.util.Vector dir = startLoc.getDirection().normalize();
            
            AtomicInteger step = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                int s = step.getAndIncrement();
                if (s > 30) {
                    t.cancel();
                    return;
                }
                caster.getScheduler().run(plugin, ct -> {
                    Location center = startLoc.clone().add(dir.clone().multiply(s));
                    
                    Particle.DustOptions dust = new Particle.DustOptions(org.bukkit.Color.RED, 2.0f);
                    for (int i = 0; i < 20; i++) {
                        double offsetX = (Math.random() - 0.5) * 2.0;
                        double offsetY = (Math.random() - 0.5) * 2.0;
                        double offsetZ = (Math.random() - 0.5) * 2.0;
                        center.getWorld().spawnParticle(Particle.DUST, center.clone().add(offsetX, offsetY, offsetZ), 1, dust);
                    }
                    
                    center.getWorld().getNearbyEntities(center, 2, 2, 2).forEach(e -> {
                        if (e instanceof LivingEntity le && !e.equals(caster)) {
                            dealSkillDamage(le, caster);
                            le.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 100, 2));
                        }
                    });
                }, null);
            }, 1L, 1L);
        }, null);
    }

    private long getChunkKey(int x, int z) {
        return (long) x & 4294967295L | ((long) z & 4294967295L) << 32;
    }
    public void castMugenTsukuyomi(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        if (!plugin.getDojutsuManager().hasRinneSharingan(uuid)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn cần Rinne Sharingan để sử dụng Vô Hạn Nguyệt Độc!"));
            return;
        }

        long cost = plugin.getConfig().getLong("costs.mugentsukuyomi", 5000000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }

        ultimateTreatment(caster, "無限月読", "Vô Hạn Nguyệt Độc", Sound.AMBIENT_CAVE);
        serverBroadcast(caster, "Vô Hạn Nguyệt Độc");
        
        caster.getScheduler().run(plugin, task -> {
            World world = caster.getWorld();
            world.setTime(18000);
            world.playSound(caster.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 2.0f, 0.1f);
            
            screenShake(caster.getLocation(), 200, 1.0, 60);
            
            Location center = caster.getLocation().clone().add(caster.getLocation().getDirection().multiply(10));
            center.setY(world.getHighestBlockYAt(center.getBlockX(), center.getBlockZ()));
            
            Map<Long, Map<Location, Material>> blocksToSet = new java.util.HashMap<>();
            int maxTreeHeight = Math.min(200, world.getMaxHeight() - center.getBlockY());
            
            for (int y = 0; y < maxTreeHeight; y++) {
                for (int x = -3; x <= 3; x++) {
                    for (int z = -3; z <= 3; z++) {
                        if (x*x + z*z <= 9) {
                            Location loc = center.clone().add(x, y, z);
                            if (loc.getBlockY() >= world.getMaxHeight()) continue;
                            long chunkKey = getChunkKey(loc.getBlockX() >> 4, loc.getBlockZ() >> 4);
                            blocksToSet.computeIfAbsent(chunkKey, k -> new java.util.HashMap<>()).put(loc, Material.DARK_OAK_WOOD);
                        }
                    }
                }
            }
            
            int topY = center.getBlockY() + maxTreeHeight - 1;
            for (int y = -2; y <= 4; y++) {
                int radius = (y == -2) ? 4 : (y == -1) ? 7 : (y == 0 || y == 1) ? 10 : (y == 2) ? 12 : (y == 3) ? 9 : 5;
                for (int x = -radius; x <= radius; x++) {
                    for (int z = -radius; z <= radius; z++) {
                        if (x*x + z*z <= radius*radius) {
                            Location loc = center.clone().add(x, maxTreeHeight - 5 + y, z);
                            if (loc.getBlockY() >= world.getMaxHeight()) continue;
                            
                            Material mat = Material.RED_CONCRETE;
                            if (y >= 1 && x*x + z*z <= 9) mat = Material.SHROOMLIGHT;
                            if (y == 4 && x*x + z*z <= 4) mat = Material.REDSTONE_BLOCK;
                            
                            long chunkKey = getChunkKey(loc.getBlockX() >> 4, loc.getBlockZ() >> 4);
                            blocksToSet.computeIfAbsent(chunkKey, k -> new java.util.HashMap<>()).put(loc, mat);
                        }
                    }
                }
            }
            
            java.util.concurrent.ConcurrentHashMap<Location, org.bukkit.block.data.BlockData> originalBlocks = new java.util.concurrent.ConcurrentHashMap<>();
            
            for (Map.Entry<Long, Map<Location, Material>> entry : blocksToSet.entrySet()) {
                int chunkX = (int) (entry.getKey() & 4294967295L);
                int chunkZ = (int) (entry.getKey() >> 32);
                
                Bukkit.getRegionScheduler().run(plugin, world, chunkX, chunkZ, rt -> {
                    for (Map.Entry<Location, Material> blockEntry : entry.getValue().entrySet()) {
                        Location loc = blockEntry.getKey();
                        originalBlocks.put(loc, loc.getBlock().getBlockData());
                        loc.getBlock().setType(blockEntry.getValue(), false);
                    }
                });
            }
            
            Location flowerCenter = center.clone().add(0, maxTreeHeight, 0);
            io.papermc.paper.threadedregions.scheduler.ScheduledTask particleTask = Bukkit.getRegionScheduler().runAtFixedRate(plugin, flowerCenter, pt -> {
                flowerCenter.getWorld().spawnParticle(Particle.FALLING_SPORE_BLOSSOM, flowerCenter, 100, 20, 10, 20, 0.1);
                flowerCenter.getWorld().spawnParticle(Particle.DUST, flowerCenter, 50, 20, 10, 20, new Particle.DustOptions(org.bukkit.Color.RED, 2.0f));
            }, 1L, 20L);
            
            Bukkit.getGlobalRegionScheduler().run(plugin, t -> {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (p.equals(caster)) continue;
                    if (p.getWorld().equals(world) && p.getLocation().distance(caster.getLocation()) <= 200) {
                        p.getScheduler().run(plugin, pt -> {
                            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 2400, 255));
                            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 2400, 1));
                            p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 2400, 1));
                            p.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&4Bạn đã chìm vào Vô Hạn Nguyệt Độc..."));
                            p.playSound(p.getLocation(), Sound.BLOCK_PORTAL_TRIGGER, 1.0f, 0.5f);
                            
                            Location pLoc = p.getLocation().getBlock().getLocation();
                            Location pHead = pLoc.clone().add(0, 1, 0);
                            Bukkit.getRegionScheduler().run(plugin, pLoc, rt -> {
                                if (pLoc.getBlock().getType() == Material.AIR) {
                                    originalBlocks.put(pLoc, pLoc.getBlock().getBlockData());
                                    pLoc.getBlock().setType(Material.COBWEB, false);
                                }
                                if (pHead.getBlock().getType() == Material.AIR) {
                                    originalBlocks.put(pHead, pHead.getBlock().getBlockData());
                                    pHead.getBlock().setType(Material.COBWEB, false);
                                }
                            });
                            
                            AtomicInteger ticks = new AtomicInteger(0);
                            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, dotTask -> {
                                if (!p.isOnline() || ticks.incrementAndGet() > 15) {
                                    dotTask.cancel();
                                    return;
                                }
                                p.getScheduler().run(plugin, dp -> {
                                    dealSkillDamage(p, caster);
                                    p.getWorld().spawnParticle(Particle.SOUL, p.getLocation().add(0, 1, 0), 10, 0.5, 1.0, 0.5, 0.1);
                                }, null);
                            }, 20L, 20L);
                        }, null);
                    }
                }
            });
            
            Bukkit.getGlobalRegionScheduler().runDelayed(plugin, revertTask -> {
                particleTask.cancel();
                Map<Long, Map<Location, org.bukkit.block.data.BlockData>> revertMap = new java.util.HashMap<>();
                for (Map.Entry<Location, org.bukkit.block.data.BlockData> entry : originalBlocks.entrySet()) {
                    long chunkKey = getChunkKey(entry.getKey().getBlockX() >> 4, entry.getKey().getBlockZ() >> 4);
                    revertMap.computeIfAbsent(chunkKey, k -> new java.util.HashMap<>()).put(entry.getKey(), entry.getValue());
                }
                
                for (Map.Entry<Long, Map<Location, org.bukkit.block.data.BlockData>> entry : revertMap.entrySet()) {
                    int chunkX = (int) (entry.getKey() & 4294967295L);
                    int chunkZ = (int) (entry.getKey() >> 32);
                    
                    Bukkit.getRegionScheduler().run(plugin, world, chunkX, chunkZ, rt -> {
                        for (Map.Entry<Location, org.bukkit.block.data.BlockData> blockEntry : entry.getValue().entrySet()) {
                            blockEntry.getKey().getBlock().setBlockData(blockEntry.getValue(), false);
                        }
                    });
                }
                world.playSound(center, Sound.BLOCK_BEACON_DEACTIVATE, 5.0f, 0.5f);
                serverBroadcast(caster, "Ảo thuật Vô Hạn Nguyệt Độc kết thúc");
            }, 2400L);
        }, null);
    }

    
    public void castYasaka(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        if (!plugin.getTransformManager().isSusanooActive(uuid)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn phải bật Susanoo trước!"));
            return;
        }

        long cost = plugin.getConfig().getLong("costs.yasaka", 300000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }

        serverBroadcast(caster, "Yasaka Magatama");
        caster.playSound(caster.getLocation(), Sound.ENTITY_GHAST_SHOOT, 1.0f, 1.0f);
        
        caster.getScheduler().run(plugin, task -> {
            Location eyeLoc = caster.getEyeLocation();
            Vector dir = eyeLoc.getDirection();
            Particle.DustOptions dust = plugin.getTransformManager().getSusanooColor(uuid);
            
            for (int i = -1; i <= 1; i++) {
                double angle = Math.toRadians(i * 15);
                Vector newDir = dir.clone().rotateAroundY(angle);
                LargeFireball fireball = caster.getWorld().spawn(eyeLoc.clone().add(newDir), LargeFireball.class);
                fireball.setShooter(caster);
                fireball.setVelocity(newDir.multiply(2.0));
                fireball.setYield(4.0f);
                
                Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                    if (fireball.isDead() || !fireball.isValid()) {
                        t.cancel();
                        return;
                    }
                    Bukkit.getRegionScheduler().run(plugin, fireball.getLocation(), rt -> {
                        fireball.getWorld().spawnParticle(Particle.DUST, fireball.getLocation(), 10, 0.5, 0.5, 0.5, dust);
                    });
                }, 1L, 1L);
            }
        }, null);
    }
    
    
    public void castIzanagi(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long now = System.currentTimeMillis();
        if (izanagiCooldowns.containsKey(uuid) && now - izanagiCooldowns.get(uuid) < 1800000L) {
            long remaining = (1800000L - (now - izanagiCooldowns.get(uuid))) / 1000;
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cIzanagi đang hồi chiêu! Còn " + remaining + " giây."));
            return;
        }
        
        long cost = plugin.getConfig().getLong("costs.izanagi", 500000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        izanagiActive.put(uuid, true);
        izanagiCooldowns.put(uuid, now);
        serverBroadcast(caster, "Izanagi");
        
        caster.getScheduler().run(plugin, task -> {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&5&lIzanagi đã kích hoạt! Nếu bạn chết trong 30 giây tới, bạn sẽ hồi sinh!"));
            caster.getWorld().playSound(caster.getLocation(), Sound.BLOCK_END_PORTAL_SPAWN, 1.0f, 1.5f);
            caster.getWorld().spawnParticle(Particle.END_ROD, caster.getLocation().add(0, 1, 0), 50, 1.0, 1.0, 1.0, 0.1);
        }, null);
        
        Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> {
            if (izanagiActive.remove(uuid) != null) {
                caster.getScheduler().run(plugin, ct -> {
                    caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&7Izanagi đã hết hiệu lực."));
                }, null);
            }
        }, 600L);
    }
    
    public boolean isIzanagiActive(UUID uuid) {
        return izanagiActive.getOrDefault(uuid, false);
    }
    
    public void triggerIzanagi(Player victim, Entity attacker) {
        UUID uuid = victim.getUniqueId();
        izanagiActive.remove(uuid);
        
        victim.getScheduler().run(plugin, task -> {
            victim.setHealth(victim.getMaxHealth());
            victim.getWorld().spawnParticle(Particle.FLASH, victim.getLocation(), 1);
            victim.getWorld().spawnParticle(Particle.END_ROD, victim.getLocation(), 100, 2.0, 2.0, 2.0, 0.2);
            victim.getWorld().playSound(victim.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.5f, 2.0f);
            
            if (attacker instanceof LivingEntity le) {
                Location behind = le.getLocation().clone().subtract(le.getLocation().getDirection().normalize().multiply(3));
                behind.setY(le.getLocation().getY());
                victim.teleportAsync(behind).thenAccept(success -> {
                    if (success) {
                        victim.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&d&lIzanagi! &fBạn đã viết lại thực tại và hồi sinh!"));
                        victim.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 40, 0));
                    }
                });
            } else {
                victim.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&d&lIzanagi! &fBạn đã viết lại thực tại và hồi sinh!"));
            }
        }, null);
    }
    
    
    public void castIzanami(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        long now = System.currentTimeMillis();
        if (izanamiCooldowns.containsKey(uuid) && now - izanamiCooldowns.get(uuid) < 1800000L) {
            long remaining = (1800000L - (now - izanamiCooldowns.get(uuid))) / 1000;
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cIzanami đang hồi chiêu! Còn " + remaining + " giây."));
            return;
        }
        
        long cost = plugin.getConfig().getLong("costs.izanami", 500000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        caster.getScheduler().run(plugin, task -> {
            RayTraceResult result = caster.getWorld().rayTraceEntities(caster.getEyeLocation(), caster.getLocation().getDirection(), 20.0, e -> e instanceof LivingEntity && !e.equals(caster));
            if (result == null || !(result.getHitEntity() instanceof LivingEntity target)) {
                caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông trúng mục tiêu nào!"));
                plugin.getChakraManager().addChakra(uuid, cost);
                return;
            }
            
            izanamiCooldowns.put(uuid, now);
            serverBroadcast(caster, "Izanami");
            
            final Location lockedPosition = target.getLocation().clone();
            
            caster.getWorld().playSound(caster.getLocation(), Sound.BLOCK_END_PORTAL_SPAWN, 1.0f, 0.5f);
            
            if (target instanceof Player pTarget) {
                pTarget.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&4&lBạn đã rơi vào Izanami! Vòng lặp vô cực..."));
            }
            
            AtomicInteger loops = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, loopTask -> {
                if (!target.isValid() || target.isDead() || loops.incrementAndGet() > 10) {
                    loopTask.cancel();
                    if (target instanceof Player pTarget) {
                        pTarget.getScheduler().run(plugin, pt -> {
                            pTarget.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aIzanami đã kết thúc."));
                        }, null);
                    }
                    return;
                }
                
                target.getScheduler().run(plugin, tt -> {
                    target.teleportAsync(lockedPosition);
                    target.getWorld().spawnParticle(Particle.ENCHANTED_HIT, target.getLocation().add(0, 1, 0), 30, 0.5, 1.0, 0.5, 0.5);
                    target.getWorld().playSound(target.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, 1.0f, 0.5f);
                    
                    if (target instanceof LivingEntity le) {
                        dealSkillDamage(le, caster);
                    }
                    
                    if (target instanceof Player pTarget) {
                        pTarget.showTitle(Title.title(
                            LegacyComponentSerializer.legacyAmpersand().deserialize("&4&l⊙ Izanami ⊙"),
                            LegacyComponentSerializer.legacyAmpersand().deserialize("&7Vòng lặp " + loops.get() + "/10"),
                            Title.Times.times(Duration.ZERO, Duration.ofMillis(2500), Duration.ofMillis(500))
                        ));
                    }
                }, null);
            }, 60L, 60L);
        }, null);
    }
    
    
    public void setHiraishinMark(UUID uuid, Location loc) {
        hiraishinMarks.put(uuid, loc);
    }
    
    public Location getHiraishinMark(UUID uuid) {
        return hiraishinMarks.get(uuid);
    }
    
    public void castHiraishin(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        Location mark = hiraishinMarks.get(uuid);
        if (mark == null) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn chưa đánh dấu Phi Lôi Thần! Hãy ném Kunai Hiraishin trước!"));
            return;
        }
        
        long cost = plugin.getConfig().getLong("costs.hiraishin", 100000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        serverBroadcast(caster, "Hiraishin no Jutsu");
        
        caster.getScheduler().run(plugin, task -> {
            Location from = caster.getLocation();
            from.getWorld().spawnParticle(Particle.FLASH, from, 1);
            from.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, from.clone().add(0, 1, 0), 30, 0.5, 1.0, 0.5, 0.5);
            from.getWorld().playSound(from, Sound.ENTITY_ENDERMAN_TELEPORT, 2.0f, 2.0f);
            
            caster.teleportAsync(mark).thenAccept(success -> {
                if (success) {
                    caster.getScheduler().run(plugin, ct -> {
                        mark.getWorld().spawnParticle(Particle.FLASH, mark, 1);
                        mark.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, mark.clone().add(0, 1, 0), 50, 0.5, 1.0, 0.5, 0.5);
                        mark.getWorld().playSound(mark, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.5f, 2.0f);
                        caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&e⚡ Phi Lôi Thần! Dịch chuyển tức thì!"));
                    }, null);
                }
            });
        }, null);
    }
    
    
    public void castNightGuy(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        int currentGate = activeGates.getOrDefault(uuid, 0);
        if (currentGate < 8) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn phải mở Tử Môn (Cổng 8) trước!"));
            return;
        }
        
        long cost = plugin.getConfig().getLong("costs.nightguy", 1000000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        serverBroadcast(caster, "Yagai! (Dạ Khải)");
        
        caster.getScheduler().run(plugin, task -> {
            caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 2.0f, 0.5f);
            
            Vector dir = caster.getLocation().getDirection().normalize().multiply(3.0);
            dir.setY(0.3);
            caster.setVelocity(dir);
            
            AtomicInteger step = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, dragonTask -> {
                int s = step.getAndIncrement();
                if (s > 40 || !caster.isOnline()) {
                    dragonTask.cancel();
                    
                    caster.getScheduler().run(plugin, ct -> {
                        Location impactLoc = caster.getLocation();
                        
                        impactLoc.getWorld().getNearbyEntities(impactLoc, 10, 10, 10).forEach(e -> {
                            if (e instanceof LivingEntity le && !e.equals(caster)) {
                                le.getScheduler().run(plugin, lt -> {
                                    dealSkillDamage(le, caster);
                                    Vector kb = le.getLocation().toVector().subtract(impactLoc.toVector()).normalize().multiply(5);
                                    kb.setY(2);
                                    le.setVelocity(kb);
                                }, null);
                            }
                        });
                        
                        impactLoc.getWorld().spawnParticle(Particle.EXPLOSION, impactLoc, 10, 3, 3, 3, 0.1);
                        impactLoc.getWorld().spawnParticle(Particle.FLAME, impactLoc, 200, 5, 5, 5, 0.3);
                        impactLoc.getWorld().spawnParticle(Particle.LAVA, impactLoc, 100, 5, 3, 5, 0.1);
                        impactLoc.getWorld().playSound(impactLoc, Sound.ENTITY_GENERIC_EXPLODE, 3.0f, 0.5f);
                        
                        caster.setHealth(1.0);
                        caster.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 600, 255));
                        caster.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 600, 255));
                        caster.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 600, 255));
                        caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&4&lCơ thể bạn đang tan rã... cái giá của Tử Môn."));
                        
                        activeGates.remove(uuid);
                    }, null);
                    return;
                }
                
                caster.getScheduler().run(plugin, ct -> {
                    Location loc = caster.getLocation();
                    Particle.DustOptions redDust = new Particle.DustOptions(org.bukkit.Color.RED, 3.0f);
                    loc.getWorld().spawnParticle(Particle.DUST, loc.clone().add(0, 1, 0), 30, 1.5, 1.5, 1.5, redDust);
                    loc.getWorld().spawnParticle(Particle.FLAME, loc.clone().add(0, 0.5, 0), 20, 1.0, 0.5, 1.0, 0.2);
                    loc.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, loc, 10, 0.5, 0.5, 0.5, 0.1);
                    
                    Vector boost = caster.getLocation().getDirection().normalize().multiply(2.0);
                    boost.setY(0.1);
                    caster.setVelocity(boost);
                }, null);
            }, 1L, 1L);
        }, null);
    }
    
    
    public void castLimbo(Player caster) {
        UUID uuid = caster.getUniqueId();
        if (isOnCooldown(uuid)) return;
        
        removeLimboClones(uuid);
        
        long cost = plugin.getConfig().getLong("costs.limbo", 800000000L);
        if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra!"));
            return;
        }
        
        serverBroadcast(caster, "Limbo: Hengoku");
        
        caster.getScheduler().run(plugin, task -> {
            caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 1.0f, 0.5f);
            
            java.util.List<org.bukkit.entity.ArmorStand> stands = new java.util.ArrayList<>();
            
            for (int i = 0; i < 4; i++) {
                double angle = (Math.PI * 2 / 4) * i;
                Location spawnLoc = caster.getLocation().clone().add(Math.cos(angle) * 3, 0, Math.sin(angle) * 3);
                
                final int index = i;
                Bukkit.getRegionScheduler().run(plugin, spawnLoc, rt -> {
                    org.bukkit.entity.ArmorStand stand = caster.getWorld().spawn(spawnLoc, org.bukkit.entity.ArmorStand.class, s -> {
                        s.setVisible(false);
                        s.setGravity(false);
                        s.setInvulnerable(true);
                        s.setSmall(false);
                        s.setArms(true);
                        s.setBasePlate(false);
                        s.customName(LegacyComponentSerializer.legacyAmpersand().deserialize("&8Limbo #" + (index + 1)));
                        s.setCustomNameVisible(false);
                        
                        s.getEquipment().setItemInMainHand(new org.bukkit.inventory.ItemStack(Material.NETHERITE_SWORD));
                        
                        org.bukkit.NamespacedKey limboKey = new org.bukkit.NamespacedKey(plugin, "limbo_clone");
                        s.getPersistentDataContainer().set(limboKey, org.bukkit.persistence.PersistentDataType.STRING, uuid.toString());
                    });
                    
                    synchronized (stands) {
                        stands.add(stand);
                    }
                });
            }
            
            limboClones.put(uuid, stands);
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&5&l4 cái bóng Limbo đã xuất hiện!"));
            
            AtomicInteger ticks = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, limboTask -> {
                int tick = ticks.incrementAndGet();
                
                if (tick > 1200 || !caster.isOnline()) {
                    limboTask.cancel();
                    removeLimboClones(uuid);
                    caster.getScheduler().run(plugin, ct -> {
                        caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&7Limbo đã biến mất."));
                    }, null);
                    return;
                }
                
                caster.getScheduler().run(plugin, ct -> {
                    java.util.List<org.bukkit.entity.ArmorStand> clones = limboClones.get(uuid);
                    if (clones == null) {
                        limboTask.cancel();
                        return;
                    }
                    
                    Location center = caster.getLocation();
                    
                    for (int i = 0; i < clones.size(); i++) {
                        org.bukkit.entity.ArmorStand stand = clones.get(i);
                        if (stand == null || stand.isDead()) continue;
                        
                        double angle = (Math.PI * 2 / clones.size()) * i + (tick * 0.1);
                        Location orbitLoc = center.clone().add(Math.cos(angle) * 4, 0.5, Math.sin(angle) * 4);
                        orbitLoc.setYaw(center.getYaw());
                        orbitLoc.setPitch(0);
                        
                        stand.teleportAsync(orbitLoc);
                        
                        stand.getWorld().spawnParticle(Particle.SOUL, stand.getLocation().add(0, 1, 0), 3, 0.2, 0.5, 0.2, 0.01);
                        
                        if (tick % 20 == 0) {
                            for (Entity e : stand.getNearbyEntities(5, 5, 5)) {
                                if (e instanceof LivingEntity le && !(e instanceof org.bukkit.entity.ArmorStand) && !e.equals(caster)) {
                                    le.getScheduler().run(plugin, lt -> {
                                        dealSkillDamage(le, caster);
                                        le.getWorld().spawnParticle(Particle.CRIT, le.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.5);
                                        le.getWorld().playSound(le.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.0f, 1.0f);
                                        
                                        Vector kb = le.getLocation().toVector().subtract(stand.getLocation().toVector()).normalize().multiply(1.5);
                                        kb.setY(0.5);
                                        le.setVelocity(kb);
                                    }, null);
                                    break;
                                }
                            }
                        }
                    }
                    
                    for (Player online : Bukkit.getOnlinePlayers()) {
                        if (online.equals(caster)) continue;
                        boolean canSee = plugin.getDojutsuManager().hasRinnegan(online.getUniqueId()) || plugin.getDojutsuManager().hasRinneSharingan(online.getUniqueId());
                        for (org.bukkit.entity.ArmorStand stand : clones) {
                            if (stand == null || stand.isDead()) continue;
                            if (canSee) {
                                online.showEntity(plugin, stand);
                            } else {
                                online.hideEntity(plugin, stand);
                            }
                        }
                    }
                }, null);
            }, 1L, 1L);
        }, null);
    }
    
    private void removeLimboClones(UUID uuid) {
        java.util.List<org.bukkit.entity.ArmorStand> clones = limboClones.remove(uuid);
        if (clones != null) {
            for (org.bukkit.entity.ArmorStand stand : clones) {
                if (stand != null && !stand.isDead()) {
                    stand.getScheduler().run(plugin, t -> {
                        stand.getWorld().spawnParticle(Particle.SMOKE, stand.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.1);
                        stand.remove();
                    }, null);
                }
            }
        }
    }
    
    
    public void castSixPaths(Player player) {
        if (isOnCooldown(player.getUniqueId())) return;
        
        long cost = plugin.getConfig().getLong("costs.sixpaths", 3000000000L);
        if (!plugin.getChakraManager().consumeChakra(player.getUniqueId(), cost)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Không đủ Chakra!"));
            return;
        }
        
        removeSixPaths(player.getUniqueId());
        
        java.util.List<org.bukkit.entity.Entity> paths = new java.util.ArrayList<>();
        Location center = player.getLocation();
        
        String[] pathNames = {"Thiên Đạo", "Tu La Đạo", "Nhân Đạo", "Súc Sanh Đạo", "Ngạ Quỷ Đạo", "Địa Ngục Đạo"};
        
        for (int i = 0; i < 6; i++) {
            double angle = (2 * Math.PI / 6) * i;
            double x = center.getX() + Math.cos(angle) * 3.0;
            double z = center.getZ() + Math.sin(angle) * 3.0;
            Location spawnLoc = new Location(center.getWorld(), x, center.getY(), z);
            
            final int index = i;
            Bukkit.getRegionScheduler().run(plugin, spawnLoc, t -> {
                org.bukkit.entity.Zombie zombie = center.getWorld().spawn(spawnLoc, org.bukkit.entity.Zombie.class, zmb -> {
                    zmb.setCustomNameVisible(true);
                    zmb.customName(Component.text(pathNames[index]).color(net.kyori.adventure.text.format.NamedTextColor.LIGHT_PURPLE));
                    zmb.setBaby(false);
                    zmb.getEquipment().setChestplate(com.naruto.items.ItemManager.createAkatsukiCloak(plugin));
                    zmb.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).setBaseValue(100.0);
                    zmb.setHealth(100.0);
                    zmb.getAttribute(org.bukkit.attribute.Attribute.MOVEMENT_SPEED).setBaseValue(0.3);
                    zmb.getAttribute(org.bukkit.attribute.Attribute.ATTACK_DAMAGE).setBaseValue(15.0);
                    
                    zmb.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(plugin, "naruto_clone"), org.bukkit.persistence.PersistentDataType.STRING, player.getUniqueId().toString());
                    zmb.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(plugin, "six_paths"), org.bukkit.persistence.PersistentDataType.BYTE, (byte)1);
                });
                
                synchronized(paths) {
                    paths.add(zombie);
                }
                zombie.getWorld().spawnParticle(Particle.EXPLOSION, zombie.getLocation(), 1);
                zombie.getWorld().playSound(zombie.getLocation(), Sound.ENTITY_ZOMBIE_VILLAGER_CONVERTED, 1.0f, 0.5f);
            });
        }
        
        sixPathsEntities.put(player.getUniqueId(), paths);
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &dLục Đạo Luân Hồi! Sáu ngả luân hồi đã thức tỉnh."));
        
        Bukkit.getGlobalRegionScheduler().runDelayed(plugin, task -> {
            removeSixPaths(player.getUniqueId());
        }, 1200L);
    }
    
    private void removeSixPaths(UUID uuid) {
        java.util.List<org.bukkit.entity.Entity> paths = sixPathsEntities.remove(uuid);
        if (paths != null) {
            synchronized(paths) {
                for (Entity e : paths) {
                    if (e != null && !e.isDead()) {
                        e.getScheduler().run(plugin, t -> {
                            e.getWorld().spawnParticle(Particle.SMOKE, e.getLocation(), 10, 0.5, 0.5, 0.5, 0.1);
                            e.remove();
                        }, null);
                    }
                }
            }
        }
    }
    
    
    public void castTruthBalls(Player player) {
        
        long cost = plugin.getConfig().getLong("costs.truthballs", 500000000L);
        if (!plugin.getChakraManager().consumeChakra(player.getUniqueId(), cost)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Không đủ Chakra!"));
            return;
        }
        
        removeTruthBalls(player.getUniqueId());
        
        java.util.List<org.bukkit.entity.ArmorStand> balls = new java.util.ArrayList<>();
        Location loc = player.getLocation();
        
        for (int i = 0; i < 6; i++) {
            double angle = (2 * Math.PI / 6) * i;
            double x = loc.getX() + Math.cos(angle) * 2.0;
            double z = loc.getZ() + Math.sin(angle) * 2.0;
            Location spawnLoc = new Location(loc.getWorld(), x, loc.getY() + 1.0, z);
            
            final int index = i;
            Bukkit.getRegionScheduler().run(plugin, spawnLoc, t -> {
                org.bukkit.entity.ArmorStand stand = loc.getWorld().spawn(spawnLoc, org.bukkit.entity.ArmorStand.class, s -> {
                    s.setVisible(false);
                    s.setSmall(true);
                    s.setGravity(false);
                    s.setInvulnerable(true);
                    s.setMarker(true);
                    s.getEquipment().setHelmet(new org.bukkit.inventory.ItemStack(Material.BLACK_CONCRETE));
                    s.getPersistentDataContainer().set(
                        new org.bukkit.NamespacedKey(plugin, "truthball"),
                        org.bukkit.persistence.PersistentDataType.STRING,
                        player.getUniqueId().toString()
                    );
                });
                synchronized (balls) {
                    balls.add(stand);
                }
            });
        }
        
        truthBalls.put(player.getUniqueId(), balls);
        
        final AtomicInteger tick = new AtomicInteger(0);
        Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            if (!player.isOnline() || !truthBalls.containsKey(player.getUniqueId())) {
                task.cancel();
                return;
            }
            java.util.List<org.bukkit.entity.ArmorStand> currentBalls = truthBalls.get(player.getUniqueId());
            if (currentBalls == null || currentBalls.isEmpty()) {
                task.cancel();
                return;
            }
            
            int t = tick.getAndIncrement();
            Location center = player.getLocation();
            synchronized (currentBalls) {
                for (int i = 0; i < currentBalls.size(); i++) {
                    org.bukkit.entity.ArmorStand ball = currentBalls.get(i);
                    if (ball.isDead()) continue;
                    double angle = (2 * Math.PI / currentBalls.size()) * i + (t * 0.1);
                    double bx = center.getX() + Math.cos(angle) * 2.0;
                    double bz = center.getZ() + Math.sin(angle) * 2.0;
                    double by = center.getY() + 1.0 + Math.sin(t * 0.05 + i) * 0.3;
                    Location newLoc = new Location(center.getWorld(), bx, by, bz);
                    ball.getScheduler().run(plugin, bt -> {
                        ball.teleport(newLoc);
                        ball.getWorld().spawnParticle(Particle.SMOKE, newLoc.clone().add(0, 0.5, 0), 2, 0.1, 0.1, 0.1, 0);
                    }, null);
                }
            }
        }, 1, 1);
        
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &5⚫ Cầu Đạo Ngọc đã triệu hồi! 6 quả cầu bao quanh bạn."));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 1.0f, 0.5f);
    }
    
    public void shootTruthBall(Player player) {
        if (isOnCooldown(player.getUniqueId())) return;
        
        java.util.List<org.bukkit.entity.ArmorStand> balls = truthBalls.get(player.getUniqueId());
        if (balls == null || balls.isEmpty()) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Bạn không có Cầu Đạo Ngọc nào!"));
            return;
        }
        
        synchronized (balls) {
            org.bukkit.entity.ArmorStand ball = balls.remove(balls.size() - 1);
            if (balls.isEmpty()) {
                truthBalls.remove(player.getUniqueId());
            }
            
            Vector direction = player.getLocation().getDirection().normalize();
            Location start = player.getEyeLocation();
            
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WITHER_SHOOT, 1.0f, 1.5f);
            
            final AtomicInteger ticks = new AtomicInteger(0);
            AtomicReference<Location> currentLoc = new AtomicReference<>(start.clone());
            
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
                int i = ticks.getAndIncrement();
                if (i > 40) {
                    ball.getScheduler().run(plugin, bt -> ball.remove(), null);
                    task.cancel();
                    return;
                }
                
                Location loc = currentLoc.get().add(direction.clone().multiply(1.5));
                currentLoc.set(loc);
                
                ball.getScheduler().run(plugin, bt -> {
                    ball.teleport(loc);
                    ball.getWorld().spawnParticle(Particle.LARGE_SMOKE, loc, 5, 0.2, 0.2, 0.2, 0);
                    ball.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, loc, 3, 0.1, 0.1, 0.1, 0);
                    
                    for (Entity nearby : ball.getWorld().getNearbyEntities(loc, 1.5, 1.5, 1.5)) {
                        if (nearby instanceof LivingEntity target && !(nearby instanceof org.bukkit.entity.ArmorStand) && !nearby.getUniqueId().equals(player.getUniqueId())) {
                            dealSkillDamage(target, player);
                            target.setVelocity(direction.clone().multiply(1.5).setY(0.5));
                            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &5Cầu Đạo Ngọc trúng mục tiêu!"));
                            ball.remove();
                            task.cancel();
                            return;
                        }
                    }
                }, null);
            }, 1, 1);
        }
    }
    
    public boolean hasTruthBalls(UUID uuid) {
        java.util.List<org.bukkit.entity.ArmorStand> balls = truthBalls.get(uuid);
        return balls != null && !balls.isEmpty();
    }
    
    public void consumeOneTruthBall(UUID uuid) {
        java.util.List<org.bukkit.entity.ArmorStand> balls = truthBalls.get(uuid);
        if (balls != null && !balls.isEmpty()) {
            synchronized (balls) {
                org.bukkit.entity.ArmorStand ball = balls.remove(balls.size() - 1);
                ball.getScheduler().run(plugin, t -> {
                    ball.getWorld().spawnParticle(Particle.EXPLOSION, ball.getLocation(), 5);
                    ball.remove();
                }, null);
                if (balls.isEmpty()) {
                    truthBalls.remove(uuid);
                }
            }
        }
    }
    
    private void removeTruthBalls(UUID uuid) {
        java.util.List<org.bukkit.entity.ArmorStand> balls = truthBalls.remove(uuid);
        if (balls != null) {
            synchronized (balls) {
                for (org.bukkit.entity.ArmorStand stand : balls) {
                    if (stand != null && !stand.isDead()) {
                        stand.getScheduler().run(plugin, t -> stand.remove(), null);
                    }
                }
            }
        }
    }

    
    public void castSandCoffin(Player player) {
        if (isOnCooldown(player.getUniqueId())) return;
        
        long cost = plugin.getConfig().getLong("costs.sandcoffin", 800000000L);
        if (!plugin.getChakraManager().consumeChakra(player.getUniqueId(), cost)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Không đủ Chakra!"));
            return;
        }
        
        Entity targetEntity = null;
        for (Entity e : player.getNearbyEntities(20, 20, 20)) {
            if (e instanceof LivingEntity && !(e instanceof org.bukkit.entity.ArmorStand) && e != player) {
                Vector toEntity = e.getLocation().toVector().subtract(player.getEyeLocation().toVector());
                if (toEntity.normalize().dot(player.getLocation().getDirection()) > 0.8) {
                    targetEntity = e;
                    break;
                }
            }
        }
        
        if (!(targetEntity instanceof Player target)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Không tìm thấy mục tiêu!"));
            return;
        }
        
        sandCoffinTargets.put(player.getUniqueId(), target.getUniqueId());
        
        Location coffinCenter = target.getLocation().clone().add(0, 5, 0);
        target.teleport(coffinCenter);
        
        java.util.List<Location> blockLocs = new java.util.ArrayList<>();
        World world = coffinCenter.getWorld();
        
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && y == 0 && z == 0) continue;
                    Location blockLoc = coffinCenter.clone().add(x, y, z);
                    Bukkit.getRegionScheduler().run(plugin, blockLoc, t -> {
                        if (blockLoc.getBlock().getType() == Material.AIR) {
                            blockLoc.getBlock().setType(Material.YELLOW_CONCRETE);
                        }
                    });
                    blockLocs.add(blockLoc);
                }
            }
        }
        
        sandCoffinBlocks.put(player.getUniqueId(), blockLocs);
        
        target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 200, 0));
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 200, 255));
        target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 200, 128));
        
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &e⏳ Quan Tài Cát! Mục tiêu đã bị nhốt! Dùng /naruto sandcrush để bóp nát!"));
        target.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Bạn bị nhốt trong Quan Tài Cát!"));
        
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_SAND_BREAK, 2.0f, 0.5f);
        
        target.showTitle(Title.title(
            LegacyComponentSerializer.legacyAmpersand().deserialize("&e砂縛柩"),
            LegacyComponentSerializer.legacyAmpersand().deserialize("&7Quan Tài Cát"),
            Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(3), Duration.ofMillis(500))
        ));
        
        Bukkit.getGlobalRegionScheduler().runDelayed(plugin, task -> {
            if (sandCoffinTargets.containsKey(player.getUniqueId())) {
                clearSandCoffin(player.getUniqueId());
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &7Quan Tài Cát đã hết thời gian."));
            }
        }, 200);
    }
    
    public void castSandCrush(Player player) {
        if (!sandCoffinTargets.containsKey(player.getUniqueId())) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Bạn chưa bắt ai trong Quan Tài Cát!"));
            return;
        }
        
        UUID targetUUID = sandCoffinTargets.get(player.getUniqueId());
        Player target = Bukkit.getPlayer(targetUUID);
        
        java.util.List<Location> blocks = sandCoffinBlocks.get(player.getUniqueId());
        if (blocks != null) {
            for (Location loc : blocks) {
                Bukkit.getRegionScheduler().run(plugin, loc, t -> {
                    loc.getBlock().setType(Material.AIR);
                    loc.getWorld().spawnParticle(Particle.BLOCK, loc, 20, 0.5, 0.5, 0.5, Material.YELLOW_CONCRETE.createBlockData());
                });
            }
        }
        
        if (target != null && target.isOnline()) {
            target.getScheduler().run(plugin, t -> {
                double maxHealth = target.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
                double dmg = maxHealth * 0.9;
                dealSkillDamage(target, player);
                target.getWorld().playSound(target.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.5f);
                target.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, target.getLocation(), 3);
                
                target.showTitle(Title.title(
                    LegacyComponentSerializer.legacyAmpersand().deserialize("&c砂瀑送葬"),
                    LegacyComponentSerializer.legacyAmpersand().deserialize("&4Sa Bạo Tống Táng"),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))
                ));
            }, null);
        }
        
        sandCoffinTargets.remove(player.getUniqueId());
        sandCoffinBlocks.remove(player.getUniqueId());
        
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &4💀 Sa Bạo Tống Táng! Bóp nát!"));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WITHER_BREAK_BLOCK, 2.0f, 0.5f);
    }
    
    private void clearSandCoffin(UUID casterUUID) {
        sandCoffinTargets.remove(casterUUID);
        java.util.List<Location> blocks = sandCoffinBlocks.remove(casterUUID);
        if (blocks != null) {
            for (Location loc : blocks) {
                Bukkit.getRegionScheduler().run(plugin, loc, t -> {
                    if (loc.getBlock().getType() == Material.YELLOW_CONCRETE) {
                        loc.getBlock().setType(Material.AIR);
                    }
                });
            }
        }
    }

    
    public void castSummonGamabunta(Player player) {
        if (isOnCooldown(player.getUniqueId())) return;
        
        if (!plugin.getContractManager().hasContract(player.getUniqueId(), "GAMABUNTA")) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Bạn chưa ký Khế Ước Triệu Hồi với Gamabunta!"));
            return;
        }

        
        long cost = plugin.getConfig().getLong("costs.gamabunta", 2000000000L);
        if (!plugin.getChakraManager().consumeChakra(player.getUniqueId(), cost)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Không đủ Chakra!"));
            return;
        }
        
        removeExistingSummon(player.getUniqueId());
        
        Location spawnLoc = player.getLocation().add(player.getLocation().getDirection().multiply(3));
        
        Bukkit.getRegionScheduler().run(plugin, spawnLoc, t -> {
            org.bukkit.entity.Slime slime = player.getWorld().spawn(spawnLoc, org.bukkit.entity.Slime.class, s -> {
                s.setSize(15);
                s.setCustomName("§6🐸 Gamabunta");
                s.setCustomNameVisible(true);
                s.setAI(false);
                s.getPersistentDataContainer().set(
                    new org.bukkit.NamespacedKey(plugin, "summon"),
                    org.bukkit.persistence.PersistentDataType.STRING,
                    player.getUniqueId().toString()
                );
            });
            
            summonedEntities.put(player.getUniqueId(), slime);
            
            final AtomicInteger count = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
                if (!player.isOnline() || slime.isDead() || count.getAndIncrement() >= 20) {
                    slime.getScheduler().run(plugin, st -> slime.remove(), null);
                    summonedEntities.remove(player.getUniqueId());
                    task.cancel();
                    return;
                }
                
                slime.getScheduler().run(plugin, st -> {
                    Location playerLoc = player.getLocation().add(player.getLocation().getDirection().multiply(5));
                    slime.teleport(playerLoc);
                    
                    Location stompLoc = slime.getLocation();
                    stompLoc.getWorld().playSound(stompLoc, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.3f);
                    stompLoc.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, stompLoc, 2);
                    stompLoc.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, stompLoc, 30, 5, 1, 5, 0);
                    
                    screenShake(stompLoc, 15, 0.3, 3);
                    
                    for (Entity nearby : stompLoc.getWorld().getNearbyEntities(stompLoc, 10, 10, 10)) {
                        if (nearby instanceof LivingEntity victim && !(nearby instanceof org.bukkit.entity.ArmorStand) && !nearby.getUniqueId().equals(player.getUniqueId()) && nearby != slime) {
                            dealSkillDamage(victim, player);
                            Vector knockback = victim.getLocation().toVector().subtract(stompLoc.toVector()).normalize().multiply(2).setY(1.5);
                            victim.setVelocity(knockback);
                        }
                    }
                }, null);
            }, 60, 60);
        });
        
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &a🐸 Triệu hồi Gamabunta! Cóc đại nhân sẽ tấn công kẻ thù!"));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 2.0f, 0.5f);
        
        player.showTitle(Title.title(
            LegacyComponentSerializer.legacyAmpersand().deserialize("&6口寄せの術"),
            LegacyComponentSerializer.legacyAmpersand().deserialize("&aTriệu Hồi: Gamabunta"),
            Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))
        ));
    }
    
    public void castSummonGedoMazo(Player player) {
        if (isOnCooldown(player.getUniqueId())) return;
        
        if (!plugin.getContractManager().hasContract(player.getUniqueId(), "GEDOMAZO")) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Bạn chưa ký Khế Ước Triệu Hồi với Ngoại Đạo Ma Tượng!"));
            return;
        }

        
        long cost = plugin.getConfig().getLong("costs.gedomazo", 3000000000L);
        if (!plugin.getChakraManager().consumeChakra(player.getUniqueId(), cost)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Không đủ Chakra!"));
            return;
        }
        
        removeExistingSummon(player.getUniqueId());
        
        Location spawnLoc = player.getLocation().add(player.getLocation().getDirection().multiply(5));
        
        Bukkit.getRegionScheduler().run(plugin, spawnLoc, t -> {
            org.bukkit.entity.Giant giant = player.getWorld().spawn(spawnLoc, org.bukkit.entity.Giant.class, g -> {
                g.setCustomName("§8💀 Gedo Mazo");
                g.setCustomNameVisible(true);
                g.setAI(false);
                g.setInvulnerable(true);
                g.getPersistentDataContainer().set(
                    new org.bukkit.NamespacedKey(plugin, "summon"),
                    org.bukkit.persistence.PersistentDataType.STRING,
                    player.getUniqueId().toString()
                );
            });
            
            summonedEntities.put(player.getUniqueId(), giant);
            
            final AtomicInteger count = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
                if (!player.isOnline() || giant.isDead() || count.getAndIncrement() >= 30) {
                    giant.getScheduler().run(plugin, st -> giant.remove(), null);
                    summonedEntities.remove(player.getUniqueId());
                    task.cancel();
                    return;
                }
                
                giant.getScheduler().run(plugin, st -> {
                    Location mazoLoc = giant.getLocation();
                    mazoLoc.getWorld().spawnParticle(Particle.SCULK_SOUL, mazoLoc.clone().add(0, 5, 0), 15, 3, 3, 3, 0.02);
                    mazoLoc.getWorld().playSound(mazoLoc, Sound.ENTITY_WARDEN_HEARTBEAT, 1.0f, 0.5f);
                    
                    for (Entity nearby : mazoLoc.getWorld().getNearbyEntities(mazoLoc, 15, 15, 15)) {
                        if (nearby instanceof LivingEntity victim && !(nearby instanceof org.bukkit.entity.ArmorStand) && !nearby.getUniqueId().equals(player.getUniqueId()) && nearby != giant) {
                            dealSkillDamage(victim, player);
                            
                            Location victimLoc = victim.getLocation().add(0, 1, 0);
                            Vector dir = mazoLoc.clone().add(0, 5, 0).toVector().subtract(victimLoc.toVector());
                            double dist = dir.length();
                            dir.normalize();
                            for (double d = 0; d < dist; d += 1.0) {
                                Location particleLoc = victimLoc.clone().add(dir.clone().multiply(d));
                                mazoLoc.getWorld().spawnParticle(Particle.SOUL, particleLoc, 1, 0, 0, 0, 0);
                            }
                            
                            if (victim instanceof Player pVictim) {
                                long drainAmount = 200000000L;
                                plugin.getChakraManager().consumeChakra(pVictim.getUniqueId(), drainAmount);
                                plugin.getChakraManager().addChakra(player.getUniqueId(), drainAmount);
                            }
                            
                            player.getScheduler().run(plugin, pt -> {
                                double hp = player.getHealth();
                                double maxHp = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
                                player.setHealth(Math.min(hp + 2.0, maxHp));
                            }, null);
                        }
                    }
                }, null);
            }, 20, 20);
        });
        
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &8💀 Triệu hồi Ngoại Đạo Ma Tượng! Hút hồn kẻ thù!"));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 2.0f, 0.5f);
        
        player.showTitle(Title.title(
            LegacyComponentSerializer.legacyAmpersand().deserialize("&8口寄せの術"),
            LegacyComponentSerializer.legacyAmpersand().deserialize("&8Ngoại Đạo Ma Tượng"),
            Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))
        ));
    }
    
    public void castSummonKatsuyu(Player player) {
        if (isOnCooldown(player.getUniqueId())) return;
        
        if (!plugin.getContractManager().hasContract(player.getUniqueId(), "KATSUYU")) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Bạn chưa ký Khế Ước Triệu Hồi với Katsuyu!"));
            return;
        }
        
        long cost = plugin.getConfig().getLong("costs.katsuyu", 1500000000L);
        if (!plugin.getChakraManager().consumeChakra(player.getUniqueId(), cost)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Không đủ Chakra!"));
            return;
        }
        
        removeExistingSummon(player.getUniqueId());
        
        Location spawnLoc = player.getLocation().add(player.getLocation().getDirection().multiply(3));
        
        Bukkit.getRegionScheduler().run(plugin, spawnLoc, t -> {
            org.bukkit.entity.Slime slime = player.getWorld().spawn(spawnLoc, org.bukkit.entity.Slime.class, s -> {
                s.setSize(10);
                s.setCustomName("§d🐌 Katsuyu");
                s.setCustomNameVisible(true);
                s.setAI(false);
                s.getPersistentDataContainer().set(
                    new org.bukkit.NamespacedKey(plugin, "summon"),
                    org.bukkit.persistence.PersistentDataType.STRING,
                    player.getUniqueId().toString()
                );
            });
            
            summonedEntities.put(player.getUniqueId(), slime);
            
            final AtomicInteger count = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
                if (!player.isOnline() || slime.isDead() || count.getAndIncrement() >= 30) {
                    slime.getScheduler().run(plugin, st -> slime.remove(), null);
                    summonedEntities.remove(player.getUniqueId());
                    task.cancel();
                    return;
                }
                
                slime.getScheduler().run(plugin, st -> {
                    Location playerLoc = player.getLocation().add(player.getLocation().getDirection().multiply(4));
                    slime.teleport(playerLoc);
                    
                    Location katsuyuLoc = slime.getLocation();
                    katsuyuLoc.getWorld().spawnParticle(Particle.HEART, katsuyuLoc.clone().add(0, 3, 0), 10, 2, 2, 2, 0);
                    katsuyuLoc.getWorld().playSound(katsuyuLoc, Sound.ENTITY_PLAYER_BURP, 1.0f, 1.5f);
                    
                    for (Entity nearby : katsuyuLoc.getWorld().getNearbyEntities(katsuyuLoc, 10, 10, 10)) {
                        if (nearby instanceof Player ally && (ally.equals(player) || (plugin.getClanManager().getClan(ally.getUniqueId()) != null && plugin.getClanManager().getClan(ally.getUniqueId()) == plugin.getClanManager().getClan(player.getUniqueId())))) {
                            double maxHealth = ally.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
                            ally.setHealth(Math.min(maxHealth, ally.getHealth() + maxHealth * 0.1));
                            plugin.getChakraManager().addChakra(ally.getUniqueId(), 100_000_000L);
                            ally.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, ally.getLocation().add(0, 1, 0), 10, 0.5, 0.5, 0.5, 0);
                        }
                    }
                }, null);
            }, 20, 20);
        });
        
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &d🐌 Triệu hồi Katsuyu! Hồi phục máu và Chakra cho đồng minh!"));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_SLIME_SQUISH, 2.0f, 0.5f);
    }
    
    public void castSummonManda(Player player) {
        if (isOnCooldown(player.getUniqueId())) return;
        
        if (!plugin.getContractManager().hasContract(player.getUniqueId(), "MANDA")) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Bạn chưa ký Khế Ước Triệu Hồi với Manda!"));
            return;
        }
        
        long cost = plugin.getConfig().getLong("costs.manda", 1800000000L);
        if (!plugin.getChakraManager().consumeChakra(player.getUniqueId(), cost)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Không đủ Chakra!"));
            return;
        }
        
        removeExistingSummon(player.getUniqueId());
        
        Location spawnLoc = player.getLocation().add(player.getLocation().getDirection().multiply(4));
        
        Bukkit.getRegionScheduler().run(plugin, spawnLoc, t -> {
            org.bukkit.entity.EnderDragon dragon = player.getWorld().spawn(spawnLoc, org.bukkit.entity.EnderDragon.class, d -> {
                d.setCustomName("§2🐍 Manda");
                d.setCustomNameVisible(true);
                d.setAI(false);
                d.setPhase(org.bukkit.entity.EnderDragon.Phase.HOVER);
                d.getPersistentDataContainer().set(
                    new org.bukkit.NamespacedKey(plugin, "summon"),
                    org.bukkit.persistence.PersistentDataType.STRING,
                    player.getUniqueId().toString()
                );
            });
            
            summonedEntities.put(player.getUniqueId(), dragon);
            
            final AtomicInteger count = new AtomicInteger(0);
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
                if (!player.isOnline() || dragon.isDead() || count.getAndIncrement() >= 20) {
                    dragon.getScheduler().run(plugin, st -> {
                        dragon.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, dragon.getLocation(), 10, 5, 5, 5, 0);
                        dragon.remove();
                    }, null);
                    summonedEntities.remove(player.getUniqueId());
                    task.cancel();
                    return;
                }
                
                dragon.getScheduler().run(plugin, st -> {
                    Location playerLoc = player.getLocation().add(player.getLocation().getDirection().multiply(5));
                    playerLoc.setY(player.getLocation().getY() + 3);
                    dragon.teleport(playerLoc);
                    
                    Location mandaLoc = dragon.getLocation();
                    mandaLoc.getWorld().spawnParticle(Particle.ENTITY_EFFECT, mandaLoc, 100, 5, 3, 5, 1);
                    mandaLoc.getWorld().playSound(mandaLoc, Sound.ENTITY_ENDER_DRAGON_SHOOT, 1.0f, 1.5f);
                    
                    for (Entity nearby : mandaLoc.getWorld().getNearbyEntities(mandaLoc, 12, 12, 12)) {
                        if (nearby instanceof LivingEntity victim && !(nearby instanceof org.bukkit.entity.ArmorStand) && !nearby.getUniqueId().equals(player.getUniqueId()) && nearby != dragon) {
                            dealSkillDamage(victim, player);
                            victim.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.POISON, 100, 2));
                            victim.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.BLINDNESS, 60, 0));
                            Vector knockback = victim.getLocation().toVector().subtract(mandaLoc.toVector()).normalize().multiply(1.5).setY(0.5);
                            victim.setVelocity(knockback);
                        }
                    }
                }, null);
            }, 30, 30);
        });
        
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &2🐍 Triệu hồi Manda! Xịt khói độc vào kẻ thù!"));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 2.0f, 0.5f);
    }

    
    private void removeExistingSummon(UUID uuid) {
        org.bukkit.entity.Entity old = summonedEntities.remove(uuid);
        if (old != null && !old.isDead()) {
            old.getScheduler().run(plugin, t -> old.remove(), null);
        }
    }

    
    public void castKotoamatsukami(Player player) {
        
        long cost = plugin.getConfig().getLong("costs.kotoamatsukami", 1000000000L);
        if (!plugin.getChakraManager().consumeChakra(player.getUniqueId(), cost)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Không đủ Chakra!"));
            return;
        }
        
        Entity targetEntity = null;
        for (Entity e : player.getNearbyEntities(20, 20, 20)) {
            if (e instanceof Player && e != player) {
                Vector toEntity = e.getLocation().toVector().subtract(player.getEyeLocation().toVector());
                if (toEntity.normalize().dot(player.getLocation().getDirection()) > 0.8) {
                    targetEntity = e;
                    break;
                }
            }
        }
        
        if (!(targetEntity instanceof Player target)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Không tìm thấy mục tiêu!"));
            return;
        }
        
        player.showTitle(Title.title(
            LegacyComponentSerializer.legacyAmpersand().deserialize("&5別天神"),
            LegacyComponentSerializer.legacyAmpersand().deserialize("&dBiệt Thiên Thần"),
            Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))
        ));
        target.showTitle(Title.title(
            LegacyComponentSerializer.legacyAmpersand().deserialize("&5別天神"),
            LegacyComponentSerializer.legacyAmpersand().deserialize("&cTâm trí bạn bị thao túng!"),
            Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))
        ));
        
        target.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 100, 2));
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 1));
        target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100, 2));
        
        target.getScheduler().run(plugin, t -> {
            org.bukkit.inventory.ItemStack held = target.getInventory().getItemInMainHand();
            if (held != null && held.getType() != Material.AIR) {
                target.getWorld().dropItemNaturally(target.getLocation(), held.clone());
                target.getInventory().setItemInMainHand(new org.bukkit.inventory.ItemStack(Material.AIR));
                target.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Vũ khí của bạn bị rơi!"));
            }
        }, null);
        
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ILLUSIONER_CAST_SPELL, 2.0f, 0.5f);
        
        final Player finalTarget = target;
        final AtomicInteger ticks = new AtomicInteger(0);
        Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            if (ticks.getAndIncrement() >= 100 || !finalTarget.isOnline() || !player.isOnline()) {
                task.cancel();
                return;
            }
            
            finalTarget.getScheduler().run(plugin, t -> {
                Vector dir = player.getLocation().toVector().subtract(finalTarget.getLocation().toVector()).normalize().multiply(0.15);
                dir.setY(0);
                finalTarget.setVelocity(dir);
                
                finalTarget.getWorld().spawnParticle(Particle.ENCHANTED_HIT, finalTarget.getLocation().add(0, 2, 0), 5, 0.3, 0.3, 0.3, 0);
            }, null);
        }, 1, 1);
        
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &5🌀 Biệt Thiên Thần! Đã thao túng tâm trí mục tiêu!"));
        target.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Tâm trí bạn bị thao túng bởi " + player.getName() + "!"));
    }
    
    
    public void cleanupPlayer(UUID uuid) {
        restoreDotonWall(uuid);
        lastCastTime.remove(uuid);
        izanagiActive.remove(uuid);
        kamuiReturnLocations.remove(uuid);
        hiraishinMarks.remove(uuid);
        removeLimboClones(uuid);
        removeTruthBalls(uuid);
        clearSandCoffin(uuid);
        removeExistingSummon(uuid);
        removeSixPaths(uuid);
    }
    
    public void cancelAllTasks() {
        for (ScheduledTask task : dotonTasks.values()) {
            if (!task.isCancelled()) {
                task.cancel();
            }
        }
        dotonTasks.clear();
        restoreAllWalls();
    }
    
    public void restoreAllWalls() {
        for (UUID uuid : dotonWalls.keySet()) {
            restoreDotonWall(uuid);
        }
        for (Map.Entry<Location, Material> entry : originalBlocks.entrySet()) {
            if (entry.getKey().getBlock().getType() == Material.RED_CONCRETE) {
                entry.getKey().getBlock().setType(entry.getValue());
            }
        }
        originalBlocks.clear();
    }
}

