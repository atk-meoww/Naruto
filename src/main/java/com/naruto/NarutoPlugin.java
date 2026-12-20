package com.naruto;

import com.naruto.chakra.ChakraManager;
import com.naruto.clan.ClanManager;
import com.naruto.dojutsu.DojutsuManager;
import com.naruto.jutsu.ContractManager;
import com.naruto.jutsu.JutsuManager;
import com.naruto.transform.TransformManager;
import com.naruto.menu.NarutoMenu;
import com.naruto.rank.RankManager;
import com.naruto.commands.NarutoCommand;
import com.naruto.listeners.NarutoListener;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Set;

public class NarutoPlugin extends JavaPlugin {
    private static NarutoPlugin instance;
    public static final Set<String> NARUTO_PLAYERS = Set.of("dieuanhcuti", "hanmeomeoz");
    
    private ChakraManager chakraManager;
    private ClanManager clanManager;
    private DojutsuManager dojutsuManager;
    private JutsuManager jutsuManager;
    private TransformManager transformManager;
    private ContractManager contractManager;
    private RankManager rankManager;
    private NarutoMenu narutoMenu;
    
    public static boolean isNaruto(Player player) {
        return NARUTO_PLAYERS.contains(player.getName().toLowerCase());
    }
    
    public static NarutoPlugin getInstance() { 
        return instance; 
    }
    
    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        
        org.bukkit.Bukkit.getGlobalRegionScheduler().execute(this, () -> {
            org.bukkit.WorldCreator wc = new org.bukkit.WorldCreator("kamui");
            wc.environment(org.bukkit.World.Environment.NORMAL);
            wc.generator(new com.naruto.generator.KamuiChunkGenerator());
            org.bukkit.World kamuiWorld = wc.createWorld();
            if (kamuiWorld != null) {
                kamuiWorld.setGameRule(org.bukkit.GameRule.DO_DAYLIGHT_CYCLE, false);
                kamuiWorld.setGameRule(org.bukkit.GameRule.DO_MOB_SPAWNING, false);
                kamuiWorld.setGameRule(org.bukkit.GameRule.DO_WEATHER_CYCLE, false);
                kamuiWorld.setTime(18000);
            }
            
            org.bukkit.WorldCreator twc = new org.bukkit.WorldCreator("tsukuyomi");
            twc.environment(org.bukkit.World.Environment.NORMAL);
            twc.generator(new com.naruto.generator.TsukuyomiChunkGenerator());
            org.bukkit.World tsukuyomiWorld = twc.createWorld();
            if (tsukuyomiWorld != null) {
                tsukuyomiWorld.setGameRule(org.bukkit.GameRule.DO_DAYLIGHT_CYCLE, false);
                tsukuyomiWorld.setGameRule(org.bukkit.GameRule.DO_MOB_SPAWNING, false);
                tsukuyomiWorld.setGameRule(org.bukkit.GameRule.DO_WEATHER_CYCLE, false);
                tsukuyomiWorld.setTime(18000);
            }
        });
        
        chakraManager = new ChakraManager(this);
        clanManager = new ClanManager(this);
        dojutsuManager = new DojutsuManager(this);
        jutsuManager = new JutsuManager(this);
        transformManager = new TransformManager(this);
        contractManager = new ContractManager(this);
        rankManager = new RankManager(this);
        narutoMenu = new NarutoMenu(this);
        
        getServer().getPluginManager().registerEvents(narutoMenu, this);
        getServer().getPluginManager().registerEvents(new NarutoListener(this), this);
        if (getCommand("naruto") != null) {
            NarutoCommand cmd = new NarutoCommand(this);
            getCommand("naruto").setExecutor(cmd);
            getCommand("naruto").setTabCompleter(cmd);
        }
        
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isNaruto(player)) {
                player.getScheduler().run(this, t -> {
                    chakraManager.initPlayer(player.getUniqueId());
                    rankManager.initPlayer(player);
                }, null);
            }
        }
        
        chakraManager.startRegenLoop();
        dojutsuManager.startLookDetectionLoop();
        
        org.bukkit.command.ConsoleCommandSender console = Bukkit.getConsoleSender();
        console.sendMessage("§8=========================================================");
        console.sendMessage("§6   _   __                     __        ");
        console.sendMessage("§6  / | / /___ ________  __  __/ /_____   ");
        console.sendMessage("§e /  |/ / __ `/ ___/ / / / / / __/ __ \\  ");
        console.sendMessage("§e/ /|  / /_/ / /  / /_/ / / / /_/ /_/ /  ");
        console.sendMessage("§e/_/ |_/\\__,_/_/   \\__,_/ /_/\\__/\\____/  ");
        console.sendMessage("");
        console.sendMessage("      §f✧ §bNaruto Plugin - Version " + getDescription().getVersion() + " §f✧");
        console.sendMessage("             §fMade with §c❤ §fby §e§latk_meow");
        console.sendMessage("");
        console.sendMessage(" §8[§a+§8] §aSuccessfully Enabled");
        console.sendMessage("§8=========================================================");
    }
    
    @Override
    public void onDisable() {
        if (chakraManager != null) chakraManager.cancelAllTasks();
        if (dojutsuManager != null) dojutsuManager.cancelAllTasks();
        if (transformManager != null) transformManager.cancelAllTasks();
        if (jutsuManager != null) jutsuManager.cancelAllTasks();
        
        if (jutsuManager != null) jutsuManager.restoreAllWalls();
        
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (chakraManager != null) chakraManager.cleanupPlayer(player.getUniqueId());
            if (clanManager != null) clanManager.cleanupPlayer(player);
        }
        
        instance = null;
        org.bukkit.command.ConsoleCommandSender console = Bukkit.getConsoleSender();
        console.sendMessage("§8=========================================================");
        console.sendMessage("      §f✧ §bNaruto Plugin - Version " + getDescription().getVersion() + " §f✧");
        console.sendMessage("             §fMade with §c❤ §fby §e§latk_meow");
        console.sendMessage("");
        console.sendMessage(" §8[§c-§8] §cSuccessfully Disabled");
        console.sendMessage("§8=========================================================");
    }

    public ChakraManager getChakraManager() { return chakraManager; }
    public ClanManager getClanManager() { return clanManager; }
    public DojutsuManager getDojutsuManager() { return dojutsuManager; }
    public JutsuManager getJutsuManager() { return jutsuManager; }
    public TransformManager getTransformManager() { return transformManager; }
    public ContractManager getContractManager() { return contractManager; }
    public RankManager getRankManager() { return rankManager; }
    public NarutoMenu getNarutoMenu() { return narutoMenu; }
}
