package rtgpworldtree;

import java.io.File;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

/**
 * RTGP-WorldTree（RTGP-世界树 / RTGP-WT）—— RTGP-SkyRailway 的联动 mod：
 * 每张存档只生成一棵参天世界树（离世界出生点一定距离，方向由世界种子决定）。
 */
@Mod(modid = RTGPWorldTree.MODID,
     name = RTGPWorldTree.NAME,
     version = RTGPWorldTree.VERSION,
     dependencies = "required-after:forge@[14.23.5.2847,);required-after:rtg@[0.6.6,);")
public class RTGPWorldTree {

    public static final String MODID = "rtgpworldtree";
    public static final String NAME = "RTGP-WorldTree";
    public static final String VERSION = "0.1.1";

    /** 世界树离世界出生点的距离（格）。 */
    public static int distance = 2000;
    /** 世界树高度（方块）。 */
    public static int height = 260;
    /** 树冠里撒萤石「光果」。 */
    public static boolean glowFruit = true;
    /** 总开关。 */
    public static boolean enabled = true;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {

        final Configuration cfg = new Configuration(new File(event.getModConfigurationDirectory(), "rtgwt.cfg"));
        cfg.load();
        distance = cfg.getInt("distance", "worldtree", distance, 200, 100000, "Distance from world spawn to the World Tree (blocks).");
        height = cfg.getInt("height", "worldtree", height, 60, 400, "World Tree height (blocks); clamped to the world height.");
        glowFruit = cfg.getBoolean("glowFruit", "worldtree", glowFruit, "Sprinkle glowstone 'fruit' in the canopy.");
        enabled = cfg.getBoolean("enabled", "worldtree", enabled, "Enable the World Tree.");
        if (cfg.hasChanged()) {
            cfg.save();
        }

        if (enabled) {
            GameRegistry.registerWorldGenerator(new WorldTreeGenerator(), 0);
        }
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandRTGWT());
    }
}
