package bms.farming;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Applies owner-selected switches to native CustomCrops settings. No ticking tasks. */
public final class BMSFarmingFeatures extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {
    private static final String[] FEATURES={"sprinklers","greenhouse","crows","scarecrows","soil-surveyor","seasonal-death","fertilizer-icons"};
    private static final Map<String,String> SHOP_FEATURES=Map.of("sprinkler_1","sprinklers","sprinkler_2","sprinklers","sprinkler_3","sprinklers","greenhouse_glass","greenhouse","scarecrow","scarecrows","soil_surveyor","soil-surveyor");
    private static final Map<String,String> SHOP_IDS=Map.of("sprinkler_1","customcrops:sprinkler_1_item","sprinkler_2","customcrops:sprinkler_2_item","sprinkler_3","customcrops:sprinkler_3_item","greenhouse_glass","customcrops:greenhouse_glass","scarecrow","customcrops:scarecrow","soil_surveyor","customcrops:soil_surveyor");
    private static final Map<String,String> VANILLA=Map.of("quality","lapis_lazuli","soil_retain","clay_ball","speed_grow","sugar","variation","amethyst_shard","yield_increase","bone_meal");
    private Path plugins;
    private String backupStamp;
    private boolean ready;

    @Override public void onLoad(){
        plugins=getDataFolder().toPath().toAbsolutePath().getParent();
        saveDefaultConfig();reloadConfig();
        try { applySettings(); ready=true; }
        catch(Exception ex){getLogger().log(java.util.logging.Level.SEVERE,"Could not apply farming settings; existing files were retained where validation failed.",ex);}
    }
    @Override public void onEnable(){
        Objects.requireNonNull(getCommand("bmsfarming")).setExecutor(this);
        getCommand("bmsfarming").setTabCompleter(this);
        if(!ready){getLogger().severe("Use /bmsfarming reload after fixing the reported configuration error.");return;}
        registerItemsAdderEvent();
        try { if(syncShopIcons()) reloadShop(); }
        catch(Exception ex){getLogger().warning("Shop icons will be synchronized when ItemsAdder finishes loading: "+ex.getMessage());}
        getLogger().info("Farming feature switches ready. Native CustomCrops handles all growth and watering; no polling tasks added.");
    }
    private boolean feature(String id){return getConfig().getBoolean("enabled",true)&&getConfig().getBoolean("features."+id+".enabled",true);}
    private YamlConfiguration load(String relative)throws IOException{
        Path path=plugins.resolve(relative).normalize();if(!path.startsWith(plugins))throw new IOException("Invalid integration path");
        if(!Files.isRegularFile(path))throw new IOException("Missing integration file: "+relative);
        YamlConfiguration data=new YamlConfiguration();try{data.load(path.toFile());}catch(Exception ex){throw new IOException("Invalid YAML: "+relative,ex);}return data;
    }
    private boolean save(String relative,YamlConfiguration data)throws IOException{
        Path target=plugins.resolve(relative);String desired=data.saveToString();
        YamlConfiguration current=load(relative);if(current.saveToString().equals(desired))return false;
        Path backup=getDataFolder().toPath().resolve("backups").resolve(backupStamp).resolve(relative);Files.createDirectories(backup.getParent());
        if(!Files.exists(backup))Files.copy(target,backup);
        Path temporary=target.resolveSibling(target.getFileName()+".bms-tmp");Files.writeString(temporary,desired);
        try{Files.move(temporary,target,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException ex){Files.move(temporary,target,StandardCopyOption.REPLACE_EXISTING);}return true;
    }
    private static int clamp(int n,int min,int max){return Math.max(min,Math.min(max,n));}
    private boolean applySettings()throws IOException{
        backupStamp=LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"));
        String main="CustomCrops/config.yml",cropFile="CustomCrops/contents/crops/playbox.yml",sprinklerFile="CustomCrops/contents/sprinklers/bms.yml",potFile="CustomCrops/contents/pots/playbox.yml",fertFile="ItemsAdder/contents/playbox_custom_crops/configs/bms_fertilizers.yml",shopFile="PixelProfiler/shops/market/farming_equipment.yml";
        // Validate the whole managed integration before writing any changes.
        YamlConfiguration nativeMain=load(main),crops=load(cropFile),sprinklers=load(sprinklerFile),pots=load(potFile),fertilizers=load(fertFile),shop=load(shopFile);
        if(crops.getKeys(false).size()!=12||!pots.contains("playbox_pot")||sprinklers.getKeys(false).size()!=3)throw new IOException("Expected the existing 12 Playbox crops, one Playbox pot, and three sprinkler definitions");
        for(String crop:crops.getKeys(false))if(!crops.contains(crop+".death-conditions.bms_out_of_season")||!crops.contains(crop+".death-conditions.bms_crow_attack"))throw new IOException("Missing managed crop rules: "+crop);
        for(String family:VANILLA.keySet())for(int tier=1;tier<=3;tier++)if(!fertilizers.contains("items."+family+"_"+tier))throw new IOException("Missing existing fertilizer: "+family+"_"+tier);
        nativeMain.set("mechanics.greenhouse.enable",feature("greenhouse"));nativeMain.set("mechanics.greenhouse.range",clamp(getConfig().getInt("greenhouse.height-range",5),1,32));
        nativeMain.set("mechanics.scarecrow.enable",feature("scarecrows"));nativeMain.set("mechanics.scarecrow.range",clamp(getConfig().getInt("scarecrows.range",7),1,16));nativeMain.set("mechanics.scarecrow.protect-chunk",getConfig().getBoolean("scarecrows.protect-chunk",false));
        double chance=Math.max(0.0,Math.min(1.0,getConfig().getDouble("crows.attack-chance",0.005)));
        for(String crop:crops.getKeys(false)){
            String root=crop+".death-conditions.";
            crops.set(root+"bms_out_of_season.conditions.bms_feature.value",feature("seasonal-death")?1.0:0.0);
            crops.set(root+"bms_out_of_season.delay",clamp(getConfig().getInt("seasonal-death.delay-ticks",0),0,72000));
            crops.set(root+"bms_crow_attack.conditions.bms_feature.value",feature("crows")?1.0:0.0);
            crops.set(root+"bms_crow_attack.conditions.attack.value.chance",chance);
        }
        for(String sprinkler:sprinklers.getKeys(false)){
            for(String kind:List.of("tick","place","use"))sprinklers.set(sprinkler+".requirements."+kind+".bms_feature.value",feature("sprinklers")?1.0:0.0);
            sprinklers.set(sprinkler+".storage",clamp(getConfig().getInt("sprinklers.storage."+sprinkler,8),1,1024));
            sprinklers.set(sprinkler+".fill-method.method_1.amount",clamp(getConfig().getInt("sprinklers.refill-per-water-bucket",8),1,1024));
        }
        pots.set("playbox_pot.events.interact.bms_soil_surveyor.chance",feature("soil-surveyor")?1.0:0.0);
        // Retain item IDs, material, prices, lore, cached model IDs, recipes and fertilizer mechanics.
        for(String family:VANILLA.keySet())for(int tier=1;tier<=3;tier++){
            String id=family+"_"+tier,resource="items."+id+".resource.";
            if(feature("fertilizer-icons")){
                fertilizers.set(resource+"generate",false);fertilizers.set(resource+"textures",null);fertilizers.set(resource+"model_path","bms_fertilizers/"+id);
            }else{
                fertilizers.set(resource+"generate",true);fertilizers.set(resource+"model_path",null);fertilizers.set(resource+"textures",List.of("minecraft:item/"+VANILLA.get(family)));
            }
        }
        for(String key:SHOP_IDS.keySet()){
            String root="items."+key;boolean enabled=getConfig().getBoolean("shop.enabled",true)&&feature(SHOP_FEATURES.get(key));
            shop.set(root+".left_click_requirement.requirements.feature.input",enabled?"1":"0");
            int price=clamp(getConfig().getInt("shop.prices."+key,500),1,100000000);
            shop.set(root+".left_click_requirement.requirements.money.output",String.valueOf(price));
            shop.set(root+".left_click_commands",List.of("[console] eco take %player_name% "+price,"[console] iagive %player_name% "+SHOP_IDS.get(key)+" 1 silent","[sound] ENTITY_EXPERIENCE_ORB_PICKUP 1 1"));
            List<String> lore=shop.getStringList(root+".lore");for(int i=0;i<lore.size();i++)if(lore.get(i).startsWith("&7Price:"))lore.set(i,"&7Price: &6$"+String.format(Locale.US,"%,d",price));
            lore.removeIf(line->line.equals("&cCurrently disabled by the server owner."));if(!enabled)lore.add("&cCurrently disabled by the server owner.");shop.set(root+".lore",lore);
        }
        save(main,nativeMain);save(cropFile,crops);save(sprinklerFile,sprinklers);save(potFile,pots);boolean iconsChanged=save(fertFile,fertilizers);save(shopFile,shop);return iconsChanged;
    }
    private void registerItemsAdderEvent(){
        Plugin ia=Bukkit.getPluginManager().getPlugin("ItemsAdder");if(ia==null)return;
        try{
            @SuppressWarnings("unchecked") Class<? extends Event> event=(Class<? extends Event>)ia.getClass().getClassLoader().loadClass("dev.lone.itemsadder.api.Events.ItemsAdderLoadDataEvent");
            Bukkit.getPluginManager().registerEvent(event,this,EventPriority.MONITOR,(listener,e)->{try{if(syncShopIcons())reloadShop();}catch(Exception ex){getLogger().log(java.util.logging.Level.SEVERE,"Could not synchronize farming shop icons",ex);}},this);
        }catch(Exception ex){getLogger().warning("ItemsAdder event integration unavailable: "+ex.getMessage());}
    }
    private ItemStack customItem(String id)throws ReflectiveOperationException{
        Plugin ia=Bukkit.getPluginManager().getPlugin("ItemsAdder");if(ia==null)return null;
        Class<?> stack=ia.getClass().getClassLoader().loadClass("dev.lone.itemsadder.api.CustomStack");Object custom=stack.getMethod("getInstance",String.class).invoke(null,id);return custom==null?null:((ItemStack)stack.getMethod("getItemStack").invoke(custom)).clone();
    }
    private boolean syncShopIcons()throws Exception{
        backupStamp=LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"));String path="PixelProfiler/shops/market/farming_equipment.yml";YamlConfiguration menu=load(path);int loaded=0;
        for(String key:SHOP_IDS.keySet()){
            ItemStack item=customItem(SHOP_IDS.get(key));String root="items."+key;
            boolean available=item!=null&&getConfig().getBoolean("shop.enabled",true)&&feature(SHOP_FEATURES.get(key));
            menu.set(root+".left_click_requirement.requirements.feature.input",available?"1":"0");
            if(item==null)continue;loaded++;menu.set(root+".material",item.getType().name());ItemMeta meta=item.getItemMeta();menu.set(root+".custom-model-data",meta!=null&&meta.hasCustomModelData()?meta.getCustomModelData():null);
        }
        boolean changed=save(path,menu);if(loaded==6)getLogger().info("Farming equipment: all 6 exact item templates available; shop icons synchronized.");return changed;
    }
    private void reloadShop(){Plugin pp=Bukkit.getPluginManager().getPlugin("PixelProfiler");if(pp!=null&&pp.isEnabled())try{pp.getClass().getMethod("reloadShop").invoke(pp);}catch(Exception ex){getLogger().warning("Reload PixelProfiler shops to refresh farming equipment: "+ex.getMessage());}}
    private void selfTest(CommandSender sender)throws Exception{
        YamlConfiguration crops=load("CustomCrops/contents/crops/playbox.yml"),sprinklers=load("CustomCrops/contents/sprinklers/bms.yml"),pots=load("CustomCrops/contents/pots/playbox.yml");
        if(crops.getKeys(false).size()!=12)throw new IllegalStateException("Expected 12 crops");
        for(String crop:crops.getKeys(false)){
            String root=crop+".death-conditions.";
            if(crops.getDouble(root+"bms_crow_attack.conditions.bms_feature.value")!=(feature("crows")?1:0))throw new IllegalStateException("Crow switch mismatch: "+crop);
            if(crops.getDouble(root+"bms_out_of_season.conditions.bms_feature.value")!=(feature("seasonal-death")?1:0))throw new IllegalStateException("Seasonal switch mismatch: "+crop);
        }
        if(pots.getBoolean("playbox_pot.fertilized-pots.enable"))throw new IllegalStateException("Playbox pot appearance must stay unchanged");
        for(String key:sprinklers.getKeys(false))if(sprinklers.getDouble(key+".requirements.tick.bms_feature.value")!=(feature("sprinklers")?1:0))throw new IllegalStateException("Sprinkler switch mismatch");
        int loaded=0;for(String id:SHOP_IDS.values()){if(customItem(id)==null)throw new IllegalStateException("Missing native item "+id);loaded++;}
        for(String family:VANILLA.keySet())for(int tier=1;tier<=3;tier++)if(customItem("playbox_custom_crops:"+family+"_"+tier)==null)throw new IllegalStateException("Missing fertilizer item");
        sender.sendMessage("BMS farming self-test PASS: 12 crop rules; 3 pausable sprinklers; "+loaded+" equipment items; 15 existing fertilizer IDs; unchanged pot appearance; configured switches match native files.");
    }
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){
        if(!sender.hasPermission("bmsfarming.admin")){sender.sendMessage("You do not have permission.");return true;}
        String sub=args.length==0?"status":args[0].toLowerCase(Locale.ROOT);
        try{
            if(sub.equals("reload")){
                reloadConfig();boolean icons=applySettings();ready=true;syncShopIcons();
                if(icons)Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"iazip");else Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"ccrops reload");
                reloadShop();sender.sendMessage("Farming settings applied. "+(icons?"Fertilizer icons changed: resource pack rebuild started; players need the updated pack.":"Native mechanics reloaded; disabled features retain their definitions and placed objects."));
            }else if(sub.equals("selftest"))selfTest(sender);
            else{sender.sendMessage("BMS farming: master="+getConfig().getBoolean("enabled",true));for(String feature:FEATURES)sender.sendMessage(feature+": "+feature(feature));sender.sendMessage("Edit plugins/BMSFarmingFeatures/config.yml, then /bmsfarming reload.");}
        }catch(Exception ex){getLogger().log(java.util.logging.Level.SEVERE,"Farming operation failed",ex);sender.sendMessage("Farming operation failed: "+ex.getMessage());}return true;
    }
    @Override public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args){return args.length==1?List.of("status","reload","selftest").stream().filter(s->s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList():List.of();}
}
