package dev.tizu.hexcessible;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

@SuppressWarnings("FieldMayBeFinal")
@Mod(Hexcessible.MODID)
public class Hexcessible {
    public static final String MODID = "hexcessible";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static HexcessibleConfig cfg = HexcessibleConfig.get();

    public Hexcessible(FMLJavaModLoadingContext context) {

        /*
        IEventBus modEventBus = context.getModEventBus();
        modEventBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(this);
        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
         */
    }

    public static HexcessibleConfig cfg() {
        return cfg;
    }

    // to be honest, this method looks like very dangerous...
    public static String getAsset(String path) {
        try (var resStream = Hexcessible.class.getResourceAsStream(path)) {
            if (resStream == null) throw new NullPointerException("cannot get asset resource: " + path);
            try (var scanner = new Scanner(
                    resStream,
                    StandardCharsets.UTF_8).useDelimiter("\\A")) {
                return scanner.next();
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
        // Because we don't have a forge version for these addons, so we will never enable this :(
        // maybe i will port more hex addons to forge
    }

    // we may not need these methods
    /*
    private void commonSetup(final FMLCommonSetupEvent event) {
        // common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");
    }


    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            // Some client setup code
            LOGGER.info("HELLO FROM CLIENT SETUP");
            LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
        }
    }
    */
}
