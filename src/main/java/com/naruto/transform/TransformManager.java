package com.naruto.transform;

import com.naruto.NarutoPlugin;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TransformManager {

    public enum Transform {
        NONE, KURAMA, BARYON, CURSE_MARK_1, CURSE_MARK_2
    }

    private final NarutoPlugin plugin;

    private final Map<UUID, Transform> currentTransform = new ConcurrentHashMap<>();
    private final Map<UUID, ScheduledTask> kuramaTasks = new ConcurrentHashMap<>();
    private final Map<UUID, ScheduledTask> baryonTasks = new ConcurrentHashMap<>();
    private final Map<UUID, ScheduledTask> susanooTasks = new ConcurrentHashMap<>();
    private final Map<UUID, ScheduledTask> auraTasks = new ConcurrentHashMap<>();
    private final Map<UUID, ScheduledTask> susanooSoundTasks = new ConcurrentHashMap<>();
    private final Set<UUID> susanooActive = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Particle.DustOptions> susanooColors = new ConcurrentHashMap<>();
    private final Set<UUID> godModePlayers = ConcurrentHashMap.newKeySet();

    private final org.bukkit.NamespacedKey SUSANOO_KB_KEY;

    private final long kuramaCost;
    private final long baryonCost;
    private final long susanooCost;
    private final int kuramaDuration;
    private final int baryonDuration;
    private final int susanooDuration;

    private final int kuramaStrength;
    private final int kuramaSpeed;
    private final int kuramaResistance;
    private final int kuramaJump;
    private final int kuramaRegen;

    private final int baryonStrength;
    private final int baryonSpeed;
    private final int baryonResistance;
    private final int baryonJump;

    private final int susanooStrength;

    public TransformManager(NarutoPlugin plugin) {
        this.plugin = plugin;
        this.kuramaCost = plugin.getConfig().getLong("costs.kurama", 5000000000L);
        this.baryonCost = plugin.getConfig().getLong("costs.baryon", 8000000000L);
        this.susanooCost = plugin.getConfig().getLong("costs.susanoo", 2000000000L);
        
        this.kuramaDuration = plugin.getConfig().getInt("durations.kurama", 60);
        this.baryonDuration = plugin.getConfig().getInt("durations.baryon", 30);
        this.susanooDuration = plugin.getConfig().getInt("durations.susanoo", 45);

        this.kuramaStrength = plugin.getConfig().getInt("effects.kurama-strength", 4);
        this.kuramaSpeed = plugin.getConfig().getInt("effects.kurama-speed", 4);
        this.kuramaResistance = plugin.getConfig().getInt("effects.kurama-resistance", 4);
        this.kuramaJump = plugin.getConfig().getInt("effects.kurama-jump", 2);
        this.kuramaRegen = plugin.getConfig().getInt("effects.kurama-regen", 1);

        this.baryonStrength = plugin.getConfig().getInt("effects.baryon-strength", 9);
        this.baryonSpeed = plugin.getConfig().getInt("effects.baryon-speed", 9);
        this.baryonResistance = plugin.getConfig().getInt("effects.baryon-resistance", 9);
        this.baryonJump = plugin.getConfig().getInt("effects.baryon-jump", 4);

        this.susanooStrength = plugin.getConfig().getInt("effects.susanoo-strength", 4);
        this.SUSANOO_KB_KEY = new org.bukkit.NamespacedKey(plugin, "susanoo_kb");
    }

    public Transform getTransform(UUID uuid) {
        return currentTransform.getOrDefault(uuid, Transform.NONE);
    }

    public boolean isKurama(UUID uuid) {
        return getTransform(uuid) == Transform.KURAMA;
    }

    public boolean isBaryon(UUID uuid) {
        return getTransform(uuid) == Transform.BARYON;
    }

    public boolean isCurseMark1(UUID uuid) {
        return getTransform(uuid) == Transform.CURSE_MARK_1;
    }
    
    public boolean isCurseMark2(UUID uuid) {
        return getTransform(uuid) == Transform.CURSE_MARK_2;
    }

    public boolean isSusanooActive(UUID uuid) {
        return susanooActive.contains(uuid);
    }
    
    public Particle.DustOptions getSusanooColor(UUID uuid) {
        return susanooColors.getOrDefault(uuid, new Particle.DustOptions(org.bukkit.Color.PURPLE, 1.5f));
    }

    public boolean isGodMode(UUID uuid) {
        return godModePlayers.contains(uuid);
    }

    public void activateKurama(Player player) {
        UUID uuid = player.getUniqueId();
        if (isKurama(uuid)) {
            deactivateKurama(player);
            return;
        }
        if (isBaryon(uuid)) {
            deactivateBaryon(player);
        }

        if (!plugin.getChakraManager().consumeChakra(uuid, kuramaCost)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra để kích hoạt Kurama Mode."));
            return;
        }

        player.showTitle(Title.title(
                Component.text("九喇嘛モード"),
                Component.text("Kurama Chakra Mode")
        ));
        player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 3.0f, 1.0f);
        screenShake(player.getLocation(), 20, 0.2, 3);

        int durationTicks = kuramaDuration * 20;
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, durationTicks, kuramaStrength, true, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, durationTicks, kuramaSpeed, true, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, durationTicks, kuramaResistance, true, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, durationTicks, kuramaJump, true, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, durationTicks, 0, true, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, durationTicks, kuramaRegen, true, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, durationTicks, 0, true, false));

        currentTransform.put(uuid, Transform.KURAMA);

        ScheduledTask auraTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
            player.getScheduler().run(plugin, t2 -> {
                Location loc = player.getLocation();
                spawnRing(loc, Particle.FLAME, 1.5, 8, null);
                spawnRing(loc, Particle.END_ROD, 1.0, 6, null);
                spawnRing(loc, Particle.DUST, 2.0, 10, new Particle.DustOptions(Color.fromRGB(255, 170, 0), 1.5f));
            }, null);
        }, 1L, 5L);
        cancelTask(auraTasks, uuid);
        auraTasks.put(uuid, auraTask);

        ScheduledTask timeoutTask = Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> {
            player.getScheduler().run(plugin, t2 -> {
                deactivateKurama(player);
            }, null);
        }, durationTicks);
        cancelTask(kuramaTasks, uuid);
        kuramaTasks.put(uuid, timeoutTask);
    }

    public void activateCurseMark(Player player) {
        UUID uuid = player.getUniqueId();
        Transform current = getTransform(uuid);
        
        if (current == Transform.NONE) {
            long cost = 100_000_000L;
            if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ Chakra để kích hoạt Nguyền Ấn!"));
                return;
            }
            
            deactivateAll(player);
            currentTransform.put(uuid, Transform.CURSE_MARK_1);
            
            player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 999999, 1));
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 999999, 1));
            
            player.getWorld().spawnParticle(Particle.SQUID_INK, player.getLocation().add(0, 1, 0), 50, 0.5, 0.5, 0.5, 0.1);
            player.playSound(player.getLocation(), Sound.ENTITY_WARDEN_ROAR, 1.0f, 1.5f);
            
            player.showTitle(Title.title(
                Component.text("Nguyền Ấn").color(net.kyori.adventure.text.format.NamedTextColor.DARK_PURPLE),
                Component.text("Trạng Thái 1").color(net.kyori.adventure.text.format.NamedTextColor.GRAY)
            ));
            
            ScheduledTask drain = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
                if (!player.isOnline() || getTransform(uuid) != Transform.CURSE_MARK_1) {
                    task.cancel();
                    return;
                }
                player.getScheduler().run(plugin, t -> {
                    player.getWorld().spawnParticle(Particle.ASH, player.getLocation().add(0, 1, 0), 10, 0.3, 0.5, 0.3, 0);
                    if (!plugin.getChakraManager().consumeChakra(uuid, 50_000_000L)) {
                        deactivateAll(player);
                        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn đã kiệt sức và mất Nguyền Ấn!"));
                    }
                }, null);
            }, 20L, 20L);
            kuramaTasks.put(uuid, drain);
            
        } else if (current == Transform.CURSE_MARK_1) {
            long cost = 200_000_000L;
            if (!plugin.getChakraManager().consumeChakra(uuid, cost)) {
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ Chakra để lên Trạng Thái 2!"));
                return;
            }
            
            deactivateAll(player);
            currentTransform.put(uuid, Transform.CURSE_MARK_2);
            
            player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 999999, 3));
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 999999, 2));
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 999999, 1));
            player.setAllowFlight(true);
            player.setFlying(true);
            
            player.getWorld().spawnParticle(Particle.LARGE_SMOKE, player.getLocation().add(0, 1, 0), 100, 0.5, 0.5, 0.5, 0.1);
            player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 1.0f);
            
            player.showTitle(Title.title(
                Component.text("Nguyền Ấn").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED),
                Component.text("Trạng Thái 2").color(net.kyori.adventure.text.format.NamedTextColor.GRAY)
            ));
            
            ScheduledTask drain = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
                if (!player.isOnline() || getTransform(uuid) != Transform.CURSE_MARK_2) {
                    player.getScheduler().run(plugin, t -> {
                        if (player.getGameMode() == org.bukkit.GameMode.SURVIVAL) {
                            player.setAllowFlight(false);
                            player.setFlying(false);
                        }
                    }, null);
                    task.cancel();
                    return;
                }
                player.getScheduler().run(plugin, t -> {
                    player.getWorld().spawnParticle(Particle.SQUID_INK, player.getLocation().add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0);
                    player.damage(2.0);
                    if (!plugin.getChakraManager().consumeChakra(uuid, 150_000_000L) || player.getHealth() <= 4.0) {
                        deactivateAll(player);
                        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn đã kiệt sức và mất Nguyền Ấn!"));
                    }
                }, null);
            }, 20L, 20L);
            kuramaTasks.put(uuid, drain);
            
        } else if (current == Transform.CURSE_MARK_2) {
            deactivateAll(player);
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&d[Naruto] &fĐã hủy Nguyền Ấn."));
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&d[Naruto] &fÄ ã hủy Nguyá» n Ấn."));
        }
    }

    public void deactivateAll(Player player) {
        UUID uuid = player.getUniqueId();
        
        if (isKurama(uuid)) deactivateKurama(player);
        if (isBaryon(uuid)) deactivateBaryon(player);
        if (isSusanooActive(uuid)) deactivateSusanoo(player);
        if (isGodMode(uuid)) toggleGodMode(player);
        
        player.removePotionEffect(PotionEffectType.STRENGTH);
        player.removePotionEffect(PotionEffectType.SPEED);
        player.removePotionEffect(PotionEffectType.RESISTANCE);
        player.removePotionEffect(PotionEffectType.JUMP_BOOST);
        player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        player.removePotionEffect(PotionEffectType.REGENERATION);
        player.removePotionEffect(PotionEffectType.GLOWING);

        if (player.getGameMode() == org.bukkit.GameMode.SURVIVAL) {
            player.setAllowFlight(false);
            player.setFlying(false);
        }

        cancelTask(auraTasks, uuid);
        cancelTask(kuramaTasks, uuid);
        cancelTask(baryonTasks, uuid);
        cancelTask(susanooTasks, uuid);
        cancelTask(susanooSoundTasks, uuid);
        
        currentTransform.put(uuid, Transform.NONE);
        susanooActive.remove(uuid);
    }

    public void deactivateKurama(Player player) {
        UUID uuid = player.getUniqueId();
        player.removePotionEffect(PotionEffectType.STRENGTH);
        player.removePotionEffect(PotionEffectType.SPEED);
        player.removePotionEffect(PotionEffectType.RESISTANCE);
        player.removePotionEffect(PotionEffectType.JUMP_BOOST);
        player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        player.removePotionEffect(PotionEffectType.REGENERATION);
        player.removePotionEffect(PotionEffectType.GLOWING);

        cancelTask(auraTasks, uuid);
        cancelTask(kuramaTasks, uuid);
        
        if (currentTransform.get(uuid) == Transform.KURAMA) {
            currentTransform.put(uuid, Transform.NONE);
        }

        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &fKurama Mode đã tắt."));
    }

    public void activateBaryon(Player player) {
        UUID uuid = player.getUniqueId();
        if (isBaryon(uuid)) {
            deactivateBaryon(player);
            return;
        }
        if (isKurama(uuid)) {
            deactivateKurama(player);
        }
        if (isSusanooActive(uuid)) {
            deactivateSusanoo(player);
        }

        if (!plugin.getChakraManager().consumeChakra(uuid, baryonCost)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra để kích hoạt Baryon Mode."));
            return;
        }

        player.showTitle(Title.title(
                Component.text("重粒子モード"),
                Component.text("Baryon Mode")
        ));
        player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 4.0f, 1.0f);
        screenShake(player.getLocation(), 30, 0.3, 4);

        serverBroadcast(player, "Baryon Mode");

        int durationTicks = baryonDuration * 20;
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, durationTicks, baryonStrength, true, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, durationTicks, baryonSpeed, true, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, durationTicks, baryonResistance, true, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, durationTicks, baryonJump, true, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, durationTicks, 0, true, false));

        currentTransform.put(uuid, Transform.BARYON);

        ScheduledTask auraTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
            player.getScheduler().run(plugin, t2 -> {
                Location loc = player.getLocation();
                spawnRing(loc, Particle.FLAME, 2.0, 12, null);
                spawnRing(loc, Particle.SOUL_FIRE_FLAME, 1.5, 10, null);
                spawnRing(loc, Particle.END_ROD, 2.5, 8, null);
                spawnRing(loc, Particle.DUST, 3.0, 12, new Particle.DustOptions(Color.fromRGB(255, 60, 0), 2.0f));
            }, null);
        }, 1L, 3L);
        cancelTask(auraTasks, uuid);
        auraTasks.put(uuid, auraTask);

        ScheduledTask timeoutTask = Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> {
            player.getScheduler().run(plugin, t2 -> {
                deactivateBaryon(player);
            }, null);
        }, durationTicks);
        cancelTask(baryonTasks, uuid);
        baryonTasks.put(uuid, timeoutTask);
    }

    public void deactivateBaryon(Player player) {
        UUID uuid = player.getUniqueId();
        player.removePotionEffect(PotionEffectType.STRENGTH);
        player.removePotionEffect(PotionEffectType.SPEED);
        player.removePotionEffect(PotionEffectType.RESISTANCE);
        player.removePotionEffect(PotionEffectType.JUMP_BOOST);
        player.removePotionEffect(PotionEffectType.GLOWING);

        cancelTask(auraTasks, uuid);
        cancelTask(baryonTasks, uuid);

        if (currentTransform.get(uuid) == Transform.BARYON) {
            currentTransform.put(uuid, Transform.NONE);
        }

        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &fBaryon Mode đã tắt."));
    }

    public void activateSusanoo(Player player) {
        UUID uuid = player.getUniqueId();
        
        if (plugin.getDojutsuManager() == null || !plugin.getDojutsuManager().hasMangekyou(uuid)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn cần có Mangekyou Sharingan để sử dụng Susanoo!"));
            return;
        }

        if (isSusanooActive(uuid)) {
            deactivateSusanoo(player);
            return;
        }

        if (!plugin.getChakraManager().consumeChakra(uuid, susanooCost)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ chakra để kích hoạt Susanoo."));
            return;
        }

        player.showTitle(Title.title(
                Component.text("須佐能乎"),
                Component.text("Susanoo")
        ));
        player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 3.0f, 1.0f);
        serverBroadcast(player, "Susanoo");

        int durationTicks = susanooDuration * 20;
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, durationTicks, susanooStrength, true, false));

        AttributeModifier mod = new AttributeModifier(SUSANOO_KB_KEY, 1.0, AttributeModifier.Operation.ADD_NUMBER);
        try {
            if (player.getAttribute(Attribute.KNOCKBACK_RESISTANCE) != null) {
                player.getAttribute(Attribute.KNOCKBACK_RESISTANCE).addModifier(mod);
            }
        } catch (Exception ignored) {}

        susanooActive.add(uuid);
        
        org.bukkit.Color[] colors = {org.bukkit.Color.RED, org.bukkit.Color.PURPLE, org.bukkit.Color.TEAL, org.bukkit.Color.BLUE, org.bukkit.Color.GREEN};
        org.bukkit.Color color = colors[java.util.concurrent.ThreadLocalRandom.current().nextInt(colors.length)];
        Particle.DustOptions dust = new Particle.DustOptions(color, 2.0f);
        susanooColors.put(uuid, dust);

        ScheduledTask auraTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
            player.getScheduler().run(plugin, t2 -> {
                Location loc = player.getLocation();
                World world = loc.getWorld();
                
                for (double y = 0; y <= 3; y += 0.5) {
                    for (int i = 0; i < 360; i += 30) {
                        double rad = Math.toRadians(i);
                        double radius = 1.5 + (y * 0.2);
                        double x = Math.cos(rad) * radius;
                        double z = Math.sin(rad) * radius;
                        world.spawnParticle(Particle.DUST, loc.clone().add(x, y, z), 1, 0, 0, 0, dust);
                    }
                }
            }, null);
        }, 1L, 2L);
        cancelTask(auraTasks, uuid);
        auraTasks.put(uuid, auraTask);

        ScheduledTask soundTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
            player.getScheduler().run(plugin, t2 -> {
                player.playSound(player.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 2.0f, 1.0f);
            }, null);
        }, 1L, 100L);
        cancelTask(susanooSoundTasks, uuid);
        susanooSoundTasks.put(uuid, soundTask);

        ScheduledTask timeoutTask = Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> {
            player.getScheduler().run(plugin, t2 -> {
                deactivateSusanoo(player);
            }, null);
        }, durationTicks);
        cancelTask(susanooTasks, uuid);
        susanooTasks.put(uuid, timeoutTask);
    }

    public void deactivateSusanoo(Player player) {
        UUID uuid = player.getUniqueId();
        player.removePotionEffect(PotionEffectType.STRENGTH);

        if (player.getAttribute(Attribute.KNOCKBACK_RESISTANCE) != null) {
            player.getAttribute(Attribute.KNOCKBACK_RESISTANCE).getModifiers().stream()
                .filter(m -> m.getKey().equals(SUSANOO_KB_KEY))
                .forEach(m -> player.getAttribute(Attribute.KNOCKBACK_RESISTANCE).removeModifier(m));
        }

        susanooActive.remove(uuid);
        susanooColors.remove(uuid);

        cancelTask(auraTasks, uuid);
        cancelTask(susanooSoundTasks, uuid);
        cancelTask(susanooTasks, uuid);

        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &fSusanoo đã tắt."));
    }

    public void toggleGodMode(Player player) {
        UUID uuid = player.getUniqueId();
        if (godModePlayers.contains(uuid)) {
            godModePlayers.remove(uuid);
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &fGod Mode đã tắt."));
            plugin.getChakraManager().showBossBar(player);
        } else {
            godModePlayers.add(uuid);
            player.showTitle(Title.title(
                    Component.text("神"),
                    Component.text("God Mode — Bất Tử")
            ));
            player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 2.0f, 1.0f);
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &fGod Mode đã bật."));
            plugin.getChakraManager().showBossBar(player);
        }
    }

    public void cleanupPlayer(UUID uuid) {
        cancelTask(kuramaTasks, uuid);
        cancelTask(baryonTasks, uuid);
        cancelTask(susanooTasks, uuid);
        cancelTask(auraTasks, uuid);
        cancelTask(susanooSoundTasks, uuid);

        currentTransform.remove(uuid);
        susanooActive.remove(uuid);
        godModePlayers.remove(uuid);
    }

    public void cancelAllTasks() {
        for (ScheduledTask task : kuramaTasks.values()) {
            task.cancel();
        }
        kuramaTasks.clear();
        for (ScheduledTask task : baryonTasks.values()) {
            task.cancel();
        }
        baryonTasks.clear();
        for (ScheduledTask task : susanooTasks.values()) {
            task.cancel();
        }
        susanooTasks.clear();
        for (ScheduledTask task : auraTasks.values()) {
            task.cancel();
        }
        auraTasks.clear();
        for (ScheduledTask task : susanooSoundTasks.values()) {
            task.cancel();
        }
        susanooSoundTasks.clear();
    }

    private void cancelTask(Map<UUID, ScheduledTask> map, UUID uuid) {
        ScheduledTask task = map.remove(uuid);
        if (task != null) {
            task.cancel();
        }
    }

    private void spawnRing(Location center, Particle particle, double radius, int points, Object data) {
        World world = center.getWorld();
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            double x = center.getX() + radius * Math.cos(angle);
            double z = center.getZ() + radius * Math.sin(angle);
            Location particleLoc = new Location(world, x, center.getY(), z);
            if (data != null) {
                world.spawnParticle(particle, particleLoc, 1, 0, 0, 0, 0, data);
            } else {
                world.spawnParticle(particle, particleLoc, 1, 0, 0, 0, 0);
            }
        }
    }

    private void screenShake(Location loc, double radius, double strength, int times) {
        for (int i = 0; i < times; i++) {
            Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> {
                for (Player nearby : loc.getWorld().getPlayers()) {
                    if (nearby.getLocation().distance(loc) <= radius) {
                        nearby.getScheduler().run(plugin, t2 -> {
                            double dx = (Math.random() - 0.5) * strength;
                            double dz = (Math.random() - 0.5) * strength;
                            nearby.setVelocity(nearby.getVelocity().add(new org.bukkit.util.Vector(dx, 0.05, dz)));
                        }, null);
                    }
                }
            }, 1L + i * 3L);
        }
    }

    private void serverBroadcast(Player caster, String skillName) {
        String rankStr = plugin.getRankManager().getRank(caster.getUniqueId()).name();
        Component msg = LegacyComponentSerializer.legacyAmpersand().deserialize(
                "&6[" + rankStr + "] &f" + caster.getName() + " &7đã sử dụng &e" + skillName);
        Bukkit.broadcast(msg);
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 2.0f, 1.0f);
        }
    }
}
