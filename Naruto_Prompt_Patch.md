# Naruto Prompt Patch (Merged Changes)

## 1. Folia Scheduler

Replace scheduler section with the Folia-safe version:
- Use GlobalRegionScheduler, RegionScheduler, player.getScheduler().run(...)
- Do not use player.getScheduler().runAtFixedRate(...)
- Store all ScheduledTask instances and cancel them on quit/disable.

## 2. Knockback Handling

Replace EntityKnockbackByEntityEvent with:
- EntityKnockbackEvent when available
- Fallback to EntityDamageByEntityEvent + velocity reset

## 3. Doton Wall

Store original blocks:
```java
Map<Location, Material> originalBlocks
```

Restore blocks on:
- timeout
- /naruto stop
- player quit
- plugin disable

## 4. Amaterasu

Do not rely only on fire ticks.

Add:
- SOUL_FIRE_FLAME
- SMOKE
- periodic damage
- continuous fire refresh

## 5. Sharingan / Byakugan Scan

Use 5 tick interval instead of 1 tick.

## 6. BossBar

Clamp progress:
```java
progress = Math.max(0.0, Math.min(1.0, progress));
```

## 7. onDisable()

Must:
1. Cancel all ScheduledTasks
2. Remove BossBars
3. Clear state maps
4. Stop particle loops
5. Restore Doton blocks
