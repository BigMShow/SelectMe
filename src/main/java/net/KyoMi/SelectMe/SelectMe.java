package net.KyoMi.SelectMe;

import net.KyoMi.SelectMe.item.ModItems;
import net.KyoMi.SelectMe.menu.ModMenus;
import net.KyoMi.SelectMe.network.SelectPaintingPayload;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(SelectMe.MOD_ID)
public class SelectMe {
    // Define mod id in a common place for everything to reference
    public static final String MOD_ID = "selectme";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public SelectMe(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (ExampleMod) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);

        // Регистрируем предметы
        ModItems.register(modEventBus);
        // Регистрируем ГУИ
        ModMenus.MENU_TYPES.register(modEventBus);

        // Регистрируем компоненты данных
        ModDataComponents.DATA_COMPONENT_TYPES.register(modEventBus);

        // ЯВНАЯ РЕГИСТРАЦИЯ СЕТЕВОГО ПАКЕТА:
        modEventBus.addListener(this::registerPayloads);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    // МЕТОД ДЛЯ РЕГИСТРАЦИИ ПАКЕТА
    private void registerPayloads(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                SelectPaintingPayload.TYPE,
                SelectPaintingPayload.STREAM_CODEC,
                SelectPaintingPayload::handle
        );
    }

    private void commonSetup(FMLCommonSetupEvent event) {

    }

    // Добавление предметов в креативный таб
    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        // Добавление в редстоун вкладку
        if(event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.SELECTPAINTING);
        }
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {

    }
}
