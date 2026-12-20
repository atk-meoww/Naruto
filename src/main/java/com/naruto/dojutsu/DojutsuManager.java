package com.naruto.dojutsu;

import com.naruto.NarutoPlugin;
import com.naruto.chakra.ChakraManager;
import com.naruto.clan.ClanManager;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DojutsuManager {

    public enum Dojutsu {
        NONE, SHARINGAN, MANGEKYOU, BYAKUGAN, RINNEGAN, TENSEIGAN, JOUGAN, KETSURYUGAN, RINNESHARINGAN
    }

    private static class LookStreak {
        UUID targetUUID;
        int tickCount;

        LookStreak(UUID targetUUID, int tickCount) {
            this.targetUUID = targetUUID;
            this.tickCount = tickCount;
        }
    }

    private final NarutoPlugin plugin;
    private final Map<UUID, Dojutsu> activeDojutsu = new ConcurrentHashMap<>();
    private final Map<UUID, LookStreak> lookStreaks = new ConcurrentHashMap<>();
    private final Map<UUID, ScheduledTask> amaterasuTasks = new ConcurrentHashMap<>();
    private final Map<UUID, ScheduledTask> tenseiganDrainTasks = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> jouganCritical = new ConcurrentHashMap<>();
    private ScheduledTask lookDetectionTask;
    private ScheduledTask jouganVisionTask;

    private final double sharinganDodgeChance;
    private final int byakuganRange;
    private final int lookDetectionInterval;
    private final int genjutsuStareTicks;
    private final int genjutsuDuration;
    private final int amaterasuTickInterval;
    private final long amaterasuCost;

    private final Random random = new Random();

    public DojutsuManager(NarutoPlugin plugin) {
        this.plugin = plugin;
        this.sharinganDodgeChance = plugin.getConfig().getDouble("dojutsu.sharingan-dodge-chance", 0.2);
        this.byakuganRange = plugin.getConfig().getInt("dojutsu.byakugan-range", 40);
        this.lookDetectionInterval = plugin.getConfig().getInt("dojutsu.look-detection-interval", 5);
        this.genjutsuStareTicks = plugin.getConfig().getInt("dojutsu.genjutsu-stare-ticks", 60);
        this.genjutsuDuration = plugin.getConfig().getInt("dojutsu.genjutsu-duration", 100);
        this.amaterasuTickInterval = plugin.getConfig().getInt("jutsu.amaterasu-tick-interval", 10);
        this.amaterasuCost = plugin.getConfig().getLong("costs.amaterasu", 500L);
    }

    public void setDojutsu(Player player, Dojutsu dojutsu) {
        Dojutsu old = activeDojutsu.get(player.getUniqueId());
        activeDojutsu.put(player.getUniqueId(), dojutsu);
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&6[Naruto] &fDojutsu: &e" + dojutsu.name()));
        
        if (old == Dojutsu.TENSEIGAN && dojutsu != Dojutsu.TENSEIGAN) {
            player.setAllowFlight(false);
            player.setFlying(false);
            ScheduledTask task = tenseiganDrainTasks.remove(player.getUniqueId());
            if (task != null) task.cancel();
        }
        
        if (dojutsu == Dojutsu.NONE) {
            lookStreaks.remove(player.getUniqueId());
        } else if (dojutsu == Dojutsu.TENSEIGAN) {
            player.setAllowFlight(true);
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&a[Tenseigan] Bạn đã kích hoạt chế độ bay vĩnh viễn!"));
            
            ScheduledTask drain = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                player.getScheduler().run(plugin, pTask -> {
                    if (player.isFlying()) {
                        player.getWorld().spawnParticle(Particle.GLOW, player.getLocation().add(0, 1, 0), 10, 0.5, 0.5, 0.5, 0.05);
                    }
                }, null);
            }, 20L, 20L);
            tenseiganDrainTasks.put(player.getUniqueId(), drain);
        }
    }

    public Dojutsu getDojutsu(UUID uuid) {
        return activeDojutsu.getOrDefault(uuid, Dojutsu.NONE);
    }

    public boolean hasSharingan(UUID uuid) {
        Dojutsu d = activeDojutsu.get(uuid);
        return d == Dojutsu.SHARINGAN || d == Dojutsu.MANGEKYOU || d == Dojutsu.RINNEGAN || d == Dojutsu.RINNESHARINGAN;
    }

    public boolean hasMangekyou(UUID uuid) {
        Dojutsu d = activeDojutsu.get(uuid);
        return d == Dojutsu.MANGEKYOU || d == Dojutsu.RINNEGAN || d == Dojutsu.RINNESHARINGAN;
    }

    public boolean hasByakugan(UUID uuid) {
        Dojutsu d = activeDojutsu.get(uuid);
        return d == Dojutsu.BYAKUGAN || d == Dojutsu.TENSEIGAN || d == Dojutsu.RINNESHARINGAN;
    }

    public boolean hasRinnegan(UUID uuid) {
        Dojutsu d = activeDojutsu.get(uuid);
        return d == Dojutsu.RINNEGAN || d == Dojutsu.RINNESHARINGAN;
    }
    
    public boolean hasRinneSharingan(UUID uuid) {
        return activeDojutsu.get(uuid) == Dojutsu.RINNESHARINGAN;
    }

    public boolean hasTenseigan(UUID uuid) {
        Dojutsu d = activeDojutsu.get(uuid);
        return d == Dojutsu.TENSEIGAN || d == Dojutsu.RINNESHARINGAN;
    }

    public boolean hasJougan(UUID uuid) {
        Dojutsu d = activeDojutsu.get(uuid);
        return d == Dojutsu.JOUGAN || d == Dojutsu.RINNESHARINGAN;
    }

    public boolean hasKetsuryugan(UUID uuid) {
        Dojutsu d = activeDojutsu.get(uuid);
        return d == Dojutsu.KETSURYUGAN || d == Dojutsu.RINNESHARINGAN;
    }
    
    public void setJouganCritical(UUID uuid, boolean value) {
        jouganCritical.put(uuid, value);
    }

    public boolean isDojutsuActive(UUID uuid) {
        Dojutsu d = getDojutsu(uuid);
        return d != null && d != Dojutsu.NONE;
    }

    public void startLookDetectionLoop() {
        lookDetectionTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!NarutoPlugin.isNaruto(player)) continue;
                
                if (!isDojutsuActive(player.getUniqueId())) continue;

                player.getScheduler().run(plugin, t -> {
                    if (hasSharingan(player.getUniqueId())) {
                        handleSharinganLook(player);
                    }
                    if (hasByakugan(player.getUniqueId())) {
                        handleByakuganLook(player);
                    }
                }, null);
            }
        }, 1L, lookDetectionInterval);
        
        jouganVisionTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (NarutoPlugin.isNaruto(player) && hasJougan(player.getUniqueId())) {
                    player.getScheduler().run(plugin, pTask -> {
                        for (Entity e : player.getNearbyEntities(30, 30, 30)) {
                            if (e instanceof LivingEntity le && !e.equals(player)) {
                                if (le.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
                                    le.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 60, 0));
                                    player.getWorld().spawnParticle(Particle.END_ROD, le.getLocation().add(0, 1, 0), 2, 0.2, 0.5, 0.2, 0);
                                }
                            }
                        }
                    }, null);
                }
            }
        }, 40L, 20L);
    }

    private void handleSharinganLook(Player caster) {
        Location eyeLoc = caster.getEyeLocation();
        Vector direction = eyeLoc.getDirection();
        RayTraceResult result = caster.getWorld().rayTraceEntities(eyeLoc, direction, 50, 1.0, e -> e instanceof Player && e != caster);
        
        if (result != null && result.getHitEntity() instanceof Player target) {
            RayTraceResult blockResult = caster.getWorld().rayTraceBlocks(eyeLoc, direction, caster.getLocation().distance(target.getLocation()), FluidCollisionMode.NEVER, true);
            if (blockResult == null || blockResult.getHitBlock() == null) {
                target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 10, 0, false, false, false));
            }
            
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, lookDetectionInterval + 5, 255, false, false, false));
            caster.playSound(caster.getLocation(), Sound.ENTITY_ENDERMAN_STARE, 0.5f, 1.0f);
            target.playSound(target.getLocation(), Sound.ENTITY_ENDERMAN_STARE, 0.5f, 1.0f);
            
            LookStreak streak = lookStreaks.get(caster.getUniqueId());
            if (streak != null && streak.targetUUID.equals(target.getUniqueId())) {
                streak.tickCount += lookDetectionInterval;
                if (streak.tickCount >= genjutsuStareTicks) {
                    triggerGenjutsu(caster, target);
                }
            } else {
                lookStreaks.put(caster.getUniqueId(), new LookStreak(target.getUniqueId(), lookDetectionInterval));
            }
        } else {
            lookStreaks.remove(caster.getUniqueId());
        }
    }

    private void handleByakuganLook(Player caster) {
        int range = byakuganRange;
        ClanManager.Clan clan = plugin.getClanManager().getClan(caster.getUniqueId());
        if (clan == ClanManager.Clan.YAMANAKA) {
            range += range / 2;
        }

        for (Entity entity : caster.getNearbyEntities(range, range, range)) {
            if (entity instanceof LivingEntity livingEntity) {
                livingEntity.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, lookDetectionInterval + 5, 0, false, false, false));
            }
        }

        RayTraceResult result = caster.getWorld().rayTraceEntities(caster.getEyeLocation(), caster.getEyeLocation().getDirection(), range, 1.0, e -> e instanceof Player && e != caster);
        if (result != null && result.getHitEntity() instanceof Player target) {
            long chakra = plugin.getChakraManager().getChakra(target.getUniqueId());
            long maxChakra = plugin.getChakraManager().getMaxChakra(target.getUniqueId());
            caster.sendActionBar(LegacyComponentSerializer.legacyAmpersand().deserialize("&3[Byakugan] &f" + target.getName() + ": &a" + chakra + " &f/ &a" + maxChakra + " &fChakra"));
        }
    }

    private void triggerGenjutsu(Player caster, Player victim) {
        lookStreaks.remove(caster.getUniqueId());
        
        Title title = Title.title(
            Component.text("幻術"),
            Component.text("Bạn đã bị ảo thuật"),
            Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(2000), Duration.ofMillis(500))
        );
        victim.showTitle(title);
        
        victim.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, genjutsuDuration, 1, false, false, false));
        victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, genjutsuDuration, 255, false, false, false));
        victim.playSound(victim.getLocation(), Sound.ENTITY_ENDERMAN_STARE, 2.0f, 0.5f);
        
        victim.getWorld().spawnParticle(Particle.WITCH, victim.getLocation().add(0, 1, 0), 50, 0.5, 1.0, 0.5, 0.1);
        victim.getWorld().spawnParticle(Particle.PORTAL, victim.getLocation().add(0, 1, 0), 50, 0.5, 1.0, 0.5, 0.1);
    }

    public void castAmaterasu(Player caster) {
        if (!hasMangekyou(caster.getUniqueId())) {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Yêu cầu Mangekyou Sharingan!"));
            return;
        }

        if (!plugin.getChakraManager().consumeChakra(caster.getUniqueId(), amaterasuCost)) {
            return;
        }

        Title title = Title.title(
            Component.text("天照"),
            Component.text("Amaterasu — Lửa Đen"),
            Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1500), Duration.ofMillis(500))
        );
        caster.showTitle(title);
        caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_WITHER_SPAWN, 3.0f, 1.0f);
        
        caster.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, caster.getLocation(), 100, 1.0, 1.0, 1.0, 0.1);
        caster.getWorld().spawnParticle(Particle.SMOKE, caster.getLocation(), 100, 1.0, 1.0, 1.0, 0.1);
        
        screenShake(caster.getLocation(), 20.0, 0.5, 5);

        RayTraceResult result = caster.getWorld().rayTraceEntities(caster.getEyeLocation(), caster.getEyeLocation().getDirection(), 50, 1.0, e -> e instanceof LivingEntity && e != caster);
        if (result != null && result.getHitEntity() instanceof LivingEntity target) {
            ScheduledTask task = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
                if (target.isDead() || !target.isValid()) {
                    t.cancel();
                    amaterasuTasks.remove(caster.getUniqueId());
                    return;
                }
                
                target.getScheduler().run(plugin, st -> {
                    target.setFireTicks(200);
                    plugin.getJutsuManager().dealSkillDamage(target, caster);
                    target.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, target.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.05);
                    target.getWorld().spawnParticle(Particle.SMOKE, target.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.05);
                }, null);
            }, 1L, amaterasuTickInterval);
            
            stopAmaterasu(caster.getUniqueId());
            amaterasuTasks.put(caster.getUniqueId(), task);
        } else {
            caster.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Không tìm thấy mục tiêu!"));
        }
    }

    public void stopAmaterasu(UUID casterUUID) {
        ScheduledTask task = amaterasuTasks.remove(casterUUID);
        if (task != null) {
            task.cancel();
        }
    }

    public void handleDodge(EntityDamageByEntityEvent event, Player victim) {
        if (hasSharingan(victim.getUniqueId())) {
            if (random.nextDouble() < sharinganDodgeChance) {
                event.setCancelled(true);
                victim.playSound(victim.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
                victim.getWorld().spawnParticle(Particle.SWEEP_ATTACK, victim.getLocation().add(0, 1, 0), 1);
                victim.sendActionBar(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Sharingan] &fNé đòn!"));
            }
        }
    }
    
    public void handleCombatAttacker(EntityDamageByEntityEvent event, Player attacker, LivingEntity victim) {
        if (hasJougan(attacker.getUniqueId()) && jouganCritical.getOrDefault(attacker.getUniqueId(), false)) {
            event.setDamage(event.getDamage() * 3.0);
            victim.getWorld().spawnParticle(Particle.ENCHANTED_HIT, victim.getLocation().add(0, 1, 0), 50, 0.5, 1.0, 0.5, 0.5);
            attacker.playSound(attacker.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.0f, 1.0f);
            attacker.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&b[Jougan] Đòn đánh chí mạng xuyên phá!"));
            jouganCritical.put(attacker.getUniqueId(), false);
        }
        
        if (hasKetsuryugan(attacker.getUniqueId())) {
            double healAmount = event.getDamage() * 0.2;
            double maxHealth = attacker.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
            attacker.setHealth(Math.min(maxHealth, attacker.getHealth() + healAmount));
            attacker.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, attacker.getLocation().add(0, 1, 0), 5, 0.3, 0.5, 0.3, 0.1);
        }
    }

    public void cleanupPlayer(UUID uuid) {
        activeDojutsu.remove(uuid);
        lookStreaks.remove(uuid);
        stopAmaterasu(uuid);
        jouganCritical.remove(uuid);
        ScheduledTask drain = tenseiganDrainTasks.remove(uuid);
        if (drain != null) drain.cancel();
    }

    public void cancelAllTasks() {
        if (lookDetectionTask != null) {
            lookDetectionTask.cancel();
        }
        if (jouganVisionTask != null) {
            jouganVisionTask.cancel();
        }
        for (ScheduledTask task : amaterasuTasks.values()) {
            task.cancel();
        }
        amaterasuTasks.clear();
        for (ScheduledTask task : tenseiganDrainTasks.values()) {
            task.cancel();
        }
        tenseiganDrainTasks.clear();
    }

    private void screenShake(Location loc, double radius, double strength, int times) {
        for (int i = 0; i < times; i++) {
            Bukkit.getGlobalRegionScheduler().runDelayed(plugin, task -> {
                for (Entity entity : loc.getWorld().getNearbyEntities(loc, radius, radius, radius)) {
                    if (entity instanceof Player p) {
                        p.getScheduler().run(plugin, t -> {
                            double dx = (random.nextDouble() - 0.5) * strength;
                            double dz = (random.nextDouble() - 0.5) * strength;
                            p.setVelocity(p.getVelocity().add(new Vector(dx, 0.05, dz)));
                        }, null);
                    }
                }
            }, i * 3L + 1L);
        }
    }
}
