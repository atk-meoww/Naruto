package com.naruto.listeners;

import com.naruto.NarutoPlugin;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.Sound;
import org.bukkit.Particle;
import org.bukkit.util.Vector;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.Projectile;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.entity.Mob;
import com.naruto.items.ItemManager;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.Location;

public class NarutoListener implements Listener {
    private final NarutoPlugin plugin;
    private final Map<UUID, Long> kawarimiCooldowns = new ConcurrentHashMap<>();

    public NarutoListener(NarutoPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player victim) {
            plugin.getDojutsuManager().handleDodge(event, victim);
            if (event.isCancelled()) return;
            if (plugin.getTransformManager().isGodMode(victim.getUniqueId())) {
                event.setCancelled(true);
                return;
            }
            
            if (plugin.getJutsuManager().hasTruthBalls(victim.getUniqueId())) {
                plugin.getJutsuManager().consumeOneTruthBall(victim.getUniqueId());
                event.setCancelled(true);
                victim.getWorld().playSound(victim.getLocation(), Sound.ITEM_SHIELD_BLOCK, 1.0f, 0.5f);
                victim.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&8[&6Lục Đạo&8] &fCầu Đạo Ngọc đã chặn sát thương!"));
                return;
            }
            
            if (NarutoPlugin.isNaruto(victim)) {
                if (victim.getHealth() - event.getFinalDamage() <= 6.0) {
                    long lastKawarimi = kawarimiCooldowns.getOrDefault(victim.getUniqueId(), 0L);
                    if (System.currentTimeMillis() - lastKawarimi >= 60000L) {
                        long cost = 50_000_000L;
                        if (plugin.getChakraManager().hasChakra(victim.getUniqueId(), cost)) {
                            plugin.getChakraManager().consumeChakra(victim.getUniqueId(), cost);
                            kawarimiCooldowns.put(victim.getUniqueId(), System.currentTimeMillis());
                            event.setCancelled(true);
                            
                            victim.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, victim.getLocation().add(0, 1, 0), 50, 0.5, 0.5, 0.5, 0.05);
                            victim.getWorld().playSound(victim.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
                            victim.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&a&lThuật Thế Thân!"));
                            
                            if (event.getDamager() instanceof LivingEntity attacker) {
                                org.bukkit.Location behind = attacker.getLocation().clone().subtract(attacker.getLocation().getDirection().normalize().multiply(2));
                                behind.setY(attacker.getLocation().getY());
                                victim.teleportAsync(behind);
                            }
                            return;
                        }
                    }
                }
            }
            
            if (plugin.getClanManager().isSabaku(victim.getUniqueId())) {
                double reduction = plugin.getConfig().getDouble("clans.sabaku-damage-reduction", 0.2);
                double newDamage = event.getDamage() * (1.0 - reduction);
                event.setDamage(newDamage);
                
                if (ThreadLocalRandom.current().nextDouble() < 0.3) {
                    victim.getWorld().spawnParticle(Particle.BLOCK, victim.getLocation().add(0, 1, 0), 10, 0.3, 0.3, 0.3, org.bukkit.Material.SAND.createBlockData());
                    victim.getWorld().playSound(victim.getLocation(), Sound.BLOCK_SAND_HIT, 1.0f, 1.0f);
                }
            }
            
            if (victim.getPersistentDataContainer().has(new NamespacedKey(plugin, "gunbai_block_time"), PersistentDataType.LONG)) {
                long blockTime = victim.getPersistentDataContainer().get(new NamespacedKey(plugin, "gunbai_block_time"), PersistentDataType.LONG);
                if (System.currentTimeMillis() - blockTime < 2000L) {
                    event.setCancelled(true);
                    victim.getWorld().playSound(victim.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1.0f, 0.5f);
                    victim.getWorld().spawnParticle(Particle.EXPLOSION, victim.getLocation().add(0, 1, 0), 1);
                    
                    if (event.getDamager() instanceof LivingEntity attacker) {
                        attacker.damage(event.getDamage(), victim);
                        Vector knockback = attacker.getLocation().toVector().subtract(victim.getLocation().toVector()).normalize().multiply(1.5).setY(0.5);
                        attacker.setVelocity(attacker.getVelocity().add(knockback));
                        victim.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&a💨 Phản đòn thành công!"));
                        attacker.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c💨 Sát thương bị Quạt Ba Tiêu bật ngược lại!"));
                    }
                    return;
                }
            }
        }

        if (event.getDamager() instanceof Player attacker && event.getEntity() instanceof LivingEntity victim) {
            String attackerUUID = attacker.getUniqueId().toString();
            NamespacedKey cloneKey = new NamespacedKey(plugin, "naruto_clone");
            
            attacker.getWorld().getNearbyEntities(attacker.getLocation(), 30.0, 30.0, 30.0).forEach(e -> {
                if (e instanceof Mob mob) {
                    if (mob.getPersistentDataContainer().has(cloneKey, PersistentDataType.STRING)) {
                        String ownerUUID = mob.getPersistentDataContainer().get(cloneKey, PersistentDataType.STRING);
                        if (attackerUUID.equals(ownerUUID)) {
                            mob.setTarget(victim);
                        }
                    }
                }
            });
        }
        
        if (event.getDamager() instanceof Player attacker && event.getEntity() instanceof LivingEntity victim) {
            plugin.getDojutsuManager().handleCombatAttacker(event, attacker, victim);
            
            ItemStack weapon = attacker.getInventory().getItemInMainHand();
            if (weapon != null && weapon.hasItemMeta()) {
                NamespacedKey key = new NamespacedKey(plugin, ItemManager.KEY_WEAPON);
                String weaponType = weapon.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
                if ("SAMEHADA".equals(weaponType)) {
                    long amount = 50_000_000L;
                    plugin.getChakraManager().addChakra(attacker.getUniqueId(), amount);
                    attacker.getWorld().spawnParticle(Particle.SOUL, victim.getLocation(), 15, 0.5, 1.0, 0.5, 0.1);
                    attacker.playSound(attacker.getLocation(), Sound.ENTITY_WITCH_DRINK, 1.0f, 1.0f);
                    
                    if (victim instanceof Player pVictim && NarutoPlugin.isNaruto(pVictim)) {
                        plugin.getChakraManager().consumeChakra(pVictim.getUniqueId(), amount);
                        pVictim.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cBạn bị Samehada hút mất 50 Triệu Chakra!"));
                    }
                } else if ("KUBIKIRIBOCHO".equals(weaponType)) {
                    if (weapon.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable damageable) {
                        int currentDamage = damageable.getDamage();
                        if (currentDamage > 0) {
                            damageable.setDamage(Math.max(0, currentDamage - 5));
                            weapon.setItemMeta(damageable);
                        }
                    }
                    victim.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.POISON, 60, 1));
                    attacker.getWorld().spawnParticle(Particle.BLOCK, victim.getLocation().add(0, 1, 0), 10, 0.2, 0.2, 0.2, org.bukkit.Material.REDSTONE_BLOCK.createBlockData());
                    attacker.playSound(attacker.getLocation(), Sound.ENTITY_PLAYER_HURT, 1.0f, 0.5f);
                } else if ("KUSANAGI".equals(weaponType)) {
                    if (ThreadLocalRandom.current().nextDouble() < 0.3) {
                        victim.getWorld().strikeLightningEffect(victim.getLocation());
                        victim.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS, 40, 4));
                        attacker.playSound(attacker.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 1.0f, 2.0f);
                        victim.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&b⚡ Bạn bị tê liệt bởi dòng điện Chidori!"));
                    }
                }
            }
            
            if (plugin.getTransformManager().isBaryon(attacker.getUniqueId()) && event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
                if (victim instanceof Player pVictim && NarutoPlugin.isNaruto(pVictim)) {
                    long drain = plugin.getConfig().getLong("baryon-chakra-drain", 100);
                    plugin.getChakraManager().consumeChakra(pVictim.getUniqueId(), drain);
                }
                int amplifier = plugin.getConfig().getInt("baryon-wither-amplifier", 2);
                int duration = plugin.getConfig().getInt("baryon-wither-duration", 100);
                victim.addPotionEffect(new org.bukkit.potion.PotionEffect(PotionEffectType.WITHER, duration, amplifier));
                
                victim.getScheduler().run(plugin, task -> {
                    double rx = (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.5;
                    double ry = (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.5;
                    double rz = (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.5;
                    victim.setVelocity(victim.getVelocity().add(new Vector(rx, ry, rz)));
                }, null);
            }

            if (plugin.getTransformManager().isSusanooActive(attacker.getUniqueId()) && event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
                double radius = plugin.getConfig().getDouble("susanoo-aoe-radius", 5.0);
                double damage = plugin.getConfig().getDouble("susanoo-aoe-damage", 10.0);
                for (Entity e : victim.getNearbyEntities(radius, radius, radius)) {
                    if (e instanceof LivingEntity le && !e.equals(attacker)) {
                        le.getScheduler().run(plugin, task -> {
                            plugin.getJutsuManager().dealSkillDamage(le, attacker);
                            Vector kb = le.getLocation().toVector().subtract(victim.getLocation().toVector()).normalize().multiply(1.5);
                            le.setVelocity(le.getVelocity().add(kb));
                        }, null);
                    }
                }
                victim.getWorld().playSound(victim.getLocation(), Sound.ENTITY_IRON_GOLEM_HURT, 1.0f, 1.0f);
                victim.getWorld().spawnParticle(Particle.SOUL, victim.getLocation(), 20, 0.5, 0.5, 0.5, 0.1);
            }

            if (plugin.getClanManager().getClan(attacker.getUniqueId()) == com.naruto.clan.ClanManager.Clan.AKIMICHI && event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
                double bonus = plugin.getConfig().getDouble("akimichi-melee-bonus", 0.15);
                event.setDamage(event.getDamage() * (1 + bonus));
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (plugin.getTransformManager().isGodMode(player.getUniqueId())) {
                event.setCancelled(true);
                return;
            }
            if (plugin.getTransformManager().isSusanooActive(player.getUniqueId())) {
                double reduction = plugin.getConfig().getDouble("susanoo-damage-reduction", 0.5);
                event.setDamage(event.getDamage() * (1 - reduction));
            }
            if ((plugin.getTransformManager().isKurama(player.getUniqueId()) || plugin.getTransformManager().isBaryon(player.getUniqueId())) && event.getCause() == EntityDamageEvent.DamageCause.FALL) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onKnockback(EntityKnockbackEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (plugin.getTransformManager().isGodMode(player.getUniqueId()) || plugin.getTransformManager().isBaryon(player.getUniqueId())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onPotionEffect(EntityPotionEffectEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (plugin.getTransformManager().isBaryon(player.getUniqueId())) {
                if (event.getNewEffect() != null && event.getNewEffect().getType().equals(PotionEffectType.SLOWNESS)) {
                    event.setCancelled(true);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (event.getEntity().getPersistentDataContainer().has(new NamespacedKey(plugin, "naruto_clone"), PersistentDataType.STRING)) {
            event.setCancelled(false);
        }
    }

    @EventHandler
    public void onEntityTarget(EntityTargetEvent event) {
        if (event.getEntity() instanceof Mob mob && event.getTarget() instanceof Player target) {
            NamespacedKey cloneKey = new NamespacedKey(plugin, "naruto_clone");
            if (mob.getPersistentDataContainer().has(cloneKey, PersistentDataType.STRING)) {
                String ownerUUID = mob.getPersistentDataContainer().get(cloneKey, PersistentDataType.STRING);
                if (target.getUniqueId().toString().equals(ownerUUID)) {
                    event.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (NarutoPlugin.isNaruto(player)) {
            player.getScheduler().run(plugin, t -> {
                plugin.getChakraManager().initPlayer(player.getUniqueId());
                plugin.getRankManager().initPlayer(player);
            }, null);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        
        plugin.getChakraManager().cleanupPlayer(uuid);
        plugin.getClanManager().cleanupPlayer(player);
        plugin.getDojutsuManager().cleanupPlayer(uuid);
        plugin.getJutsuManager().cleanupPlayer(uuid);
        plugin.getTransformManager().cleanupPlayer(uuid);
        plugin.getRankManager().cleanupPlayer(player);
    }
    
    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        Projectile proj = event.getEntity();
        if (proj instanceof Snowball && proj.getShooter() instanceof Player shooter) {
            ItemStack item = shooter.getInventory().getItemInMainHand();
            if (item != null && item.hasItemMeta()) {
                NamespacedKey key = new NamespacedKey(plugin, ItemManager.KEY_WEAPON);
                String weaponType = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
                if ("KUNAI".equals(weaponType)) {
                    NamespacedKey kunaiKey = new NamespacedKey(plugin, "kunai_bomb");
                    proj.getPersistentDataContainer().set(kunaiKey, PersistentDataType.BYTE, (byte) 1);
                }
            }
        }
    }
    
    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        Projectile proj = event.getEntity();
        NamespacedKey kunaiKey = new NamespacedKey(plugin, "kunai_bomb");
        if (proj.getPersistentDataContainer().has(kunaiKey, PersistentDataType.BYTE)) {
            proj.getWorld().createExplosion(proj.getLocation(), 2.5F, false, false, proj.getShooter() instanceof Entity e ? e : null);
        }
        
        NamespacedKey hiraishinKey = new NamespacedKey(plugin, "hiraishin_kunai");
        if (proj.getPersistentDataContainer().has(hiraishinKey, PersistentDataType.BYTE)) {
            if (proj.getShooter() instanceof Player shooter) {
                Location markLoc = proj.getLocation();
                plugin.getJutsuManager().setHiraishinMark(shooter.getUniqueId(), markLoc);
                
                shooter.getScheduler().run(plugin, t -> {
                    shooter.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&e⚡ Dấu ấn Phi Lôi Thần đã được đặt!"));
                    shooter.playSound(shooter.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 1.0f, 2.0f);
                }, null);
                
                AtomicInteger ticks = new AtomicInteger(0);
                org.bukkit.Bukkit.getRegionScheduler().runAtFixedRate(plugin, markLoc, markTask -> {
                    if (ticks.incrementAndGet() > 6000) {
                        markTask.cancel();
                        return;
                    }
                    markLoc.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, markLoc.clone().add(0, 0.5, 0), 5, 0.2, 0.3, 0.2, 0.01);
                }, 1L, 20L);
            }
        }
    }
    
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDamageIzanagi(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!plugin.getJutsuManager().isIzanagiActive(player.getUniqueId())) return;
        
        if (player.getHealth() - event.getFinalDamage() <= 0) {
            event.setCancelled(true);
            
            Entity attacker = null;
            if (event instanceof EntityDamageByEntityEvent edbe) {
                attacker = edbe.getDamager();
            }
            
            plugin.getJutsuManager().triggerIzanagi(player, attacker);
        }
    }

    @EventHandler
    public void onHiraishinLaunch(ProjectileLaunchEvent event) {
        Projectile proj = event.getEntity();
        if (proj instanceof Snowball && proj.getShooter() instanceof Player shooter) {
            ItemStack item = shooter.getInventory().getItemInMainHand();
            if (item != null && item.hasItemMeta()) {
                NamespacedKey key = new NamespacedKey(plugin, ItemManager.KEY_WEAPON);
                String weaponType = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
                if ("HIRAISHIN".equals(weaponType)) {
                    NamespacedKey hiraishinKey = new NamespacedKey(plugin, "hiraishin_kunai");
                    proj.getPersistentDataContainer().set(hiraishinKey, PersistentDataType.BYTE, (byte) 1);
                }
            }
        }
    }
    
    @EventHandler
    public void onPlayerInteract(org.bukkit.event.player.PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getAction() == org.bukkit.event.block.Action.RIGHT_CLICK_AIR || event.getAction() == org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
            ItemStack item = player.getInventory().getItemInMainHand();
            if (item != null && item.hasItemMeta()) {
                NamespacedKey key = new NamespacedKey(plugin, ItemManager.KEY_WEAPON);
                String weaponType = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
                if ("GUNBAI".equals(weaponType)) {
                    long cost = 50_000_000L;
                    if (plugin.getChakraManager().consumeChakra(player.getUniqueId(), cost)) {
                        player.getPersistentDataContainer().set(new NamespacedKey(plugin, "gunbai_block_time"), PersistentDataType.LONG, System.currentTimeMillis());
                        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&b[Gunbai] &fĐã giương Quạt Ba Tiêu! (Phản đòn trong 2 giây)"));
                        player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_IRON, 1.0f, 1.5f);
                        
                        player.getWorld().spawnParticle(Particle.SWEEP_ATTACK, player.getLocation().add(0, 1, 0), 3, 0.5, 0.5, 0.5, 0);
                    } else {
                        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&cKhông đủ Chakra để giương quạt!"));
                    }
                }
            }
            
            if (item != null && item.hasItemMeta()) {
                NamespacedKey contractKey = new NamespacedKey(plugin, ItemManager.KEY_CONTRACT);
                if (item.getItemMeta().getPersistentDataContainer().has(contractKey, PersistentDataType.STRING)) {
                    String summonType = item.getItemMeta().getPersistentDataContainer().get(contractKey, PersistentDataType.STRING);
                    if (summonType != null) {
                        event.setCancelled(true);
                        
                        if (plugin.getContractManager().hasContract(player.getUniqueId(), summonType)) {
                            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Bạn đã ký khế ước với loài linh thú này rồi!"));
                            return;
                        }
                        
                        double maxHealth = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
                        double cost = maxHealth * 0.5;
                        
                        if (player.getHealth() <= cost) {
                            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&c[Naruto] Bạn không đủ lượng máu để ký khế ước!"));
                            return;
                        }
                        
                        player.setHealth(player.getHealth() - cost);
                        player.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, player.getLocation().add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0.1);
                        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_HURT, 1.0f, 0.5f);
                        
                        item.setAmount(item.getAmount() - 1);
                        
                        plugin.getContractManager().signContract(player, summonType);
                        
                        player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1, 0), 50, 0.5, 0.5, 0.5, 1);
                        player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.0f);
                    }
                }
            }
        }
    }
}
