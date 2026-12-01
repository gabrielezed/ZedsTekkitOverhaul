package zed.tekkitoverhaul;

import java.util.Map;
import java.util.Random;
import net.minecraft.src.BaseMod;
import net.minecraft.src.Block;
import net.minecraft.src.Entity;
import net.minecraft.src.GuiScreen;
import zed.tekkitoverhaul.survival.weather.client.JetpackWeatherStatus;
import net.minecraft.src.IBlockAccess;
import net.minecraft.src.KeyBinding;
import net.minecraft.src.ModLoader;
import net.minecraft.src.Render;
import net.minecraft.src.RenderBlocks;
import net.minecraft.src.World;
import net.minecraft.src.forge.MinecraftForge;
import net.minecraft.client.Minecraft;
import zed.tekkitoverhaul.config.ZtoConfig;
import zed.tekkitoverhaul.config.ZtoConfigLoader;
import zed.tekkitoverhaul.crafting.AdvancedCraftingRegistry;
import zed.tekkitoverhaul.crafting.CraftingUx;
import zed.tekkitoverhaul.creative.CreativeInventoryHook;
import zed.tekkitoverhaul.devbridge.DevBridge;
import zed.tekkitoverhaul.devbridge.MobEquipmentFixture;
import zed.tekkitoverhaul.client.BuildWatermark;
import zed.tekkitoverhaul.distillation.DistillationRegistry;
import zed.tekkitoverhaul.distillation.RenderDistillationBlock;
import zed.tekkitoverhaul.distillation.client.DistillateBucketTextures;
import zed.tekkitoverhaul.distillation.client.DistillationSounds;
import zed.tekkitoverhaul.emc.EmcIntegration;
import zed.tekkitoverhaul.emc.EnderPearlScarcity;
import zed.tekkitoverhaul.equipment.MobEquipmentHooks;
import zed.tekkitoverhaul.equipment.RenderMobEquipment;
import zed.tekkitoverhaul.fluids.PetroleumFluids;
import zed.tekkitoverhaul.fluids.client.RenderPetroleum;
import zed.tekkitoverhaul.integration.ee2.EE2FuelIntegration;
import zed.tekkitoverhaul.integration.inventory.DragDistributionIntegration;
import zed.tekkitoverhaul.power.AlchemicalPowerRegistry;
import zed.tekkitoverhaul.hopper.HopperRegistry;
import zed.tekkitoverhaul.exploration.underwater.UnderwaterRegistry;
import zed.tekkitoverhaul.exploration.expedition.ExpeditionRegistry;
import zed.tekkitoverhaul.exploration.expedition.EntityExpeditionBoat;
import zed.tekkitoverhaul.exploration.expedition.RenderExpeditionBoat;
import zed.tekkitoverhaul.exploration.motorboat.MotorboatRegistry;
import zed.tekkitoverhaul.exploration.abyssal.AbyssalRegistry;
import zed.tekkitoverhaul.exploration.abyssal.AbyssalWaterFaces;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.AbyssalWorldgen;
import zed.tekkitoverhaul.exploration.abyssal.worldgen.ObservatorySites;
import zed.tekkitoverhaul.exploration.abyssal.guardian.GuardianEncounters;
import zed.tekkitoverhaul.exploration.abyssal.guardian.client.GuardianWorldTick;
import zed.tekkitoverhaul.exploration.abyssal.guardian.client.RenderAbyssalGuardian;
import zed.tekkitoverhaul.exploration.abyssal.guardian.client.RenderAbyssalEnderkin;
import zed.tekkitoverhaul.exploration.abyssal.guardian.client.RenderAbyssalCustodian;
import zed.tekkitoverhaul.exploration.abyssal.guardian.client.RenderDiver;
import zed.tekkitoverhaul.exploration.abyssal.RenderMarineOrganism;
import zed.tekkitoverhaul.exploration.motorboat.client.MotorboatClient;
import zed.tekkitoverhaul.hopper.RenderHopper;
import zed.tekkitoverhaul.lunar.client.LocalLunarCalendar;
import zed.tekkitoverhaul.assault.SiegeDirector;
import zed.tekkitoverhaul.survival.BedRespawn;
import zed.tekkitoverhaul.survival.aerial.AerialPredators;
import zed.tekkitoverhaul.survival.aerial.EntityAerialPredator;
import zed.tekkitoverhaul.survival.aerial.client.RenderMagpie;
import zed.tekkitoverhaul.survival.aerial.client.AerialSoundRegistration;
import zed.tekkitoverhaul.survival.aerial.client.RenderAerialPredator;
import zed.tekkitoverhaul.survival.tactical.TacticalHostiles;
import zed.tekkitoverhaul.survival.tactical.client.TacticalHostileRenderers;
import zed.tekkitoverhaul.survival.tactical.client.ThiefCompass;

/** ModLoader 1.2.5 entry point: bootstrap and callbacks only. */
public class mod_ZedsTekkitOverhaul extends BaseMod {
    private ZtoConfig settings;

    public ZtoConfig settings() { return settings; }

    private static final LocalLunarCalendar LUNAR = new LocalLunarCalendar();

    public static zed.tekkitoverhaul.lunar.LunarService lunarService(net.minecraft.src.World world) {
        return LUNAR.service(world);
    }

    private final EE2FuelIntegration ee2Fuels = new EE2FuelIntegration();
    private final EmcIntegration emc = new EmcIntegration();
    private final CreativeInventoryHook creativeInventory = new CreativeInventoryHook();
    private final CraftingUx craftingUx = new CraftingUx();
    private final ThiefCompass thiefCompass = new ThiefCompass();
    private int petroleumModel;

    @Override
    public String getVersion() { return BuildVersion.VERSION; }

    @Override
    public String getPriorities() { return "after:mod_IC2;after:mod_BuildCraftTransport;after:mod_BuildCraftEnergy"; }

    @Override
    public void generateSurface(World world, Random random, int blockX, int blockZ) {
        ObservatorySites.populate(world, blockX >> 4, blockZ >> 4);
    }

    @Override
    public void load() {
        settings = ZtoConfigLoader.load(ModLoader.getMinecraftInstance().mcDataDir.toPath().resolve("config"),
                HopperRegistry.hasAssets(), ModLoader.getLogger());
        TacticalHostiles.register();
        AerialPredators.register();
        zed.tekkitoverhaul.assault.SiegeDirector.registerSiteInfantry();
        EntityAerialPredator.configureChickenHunting(settings.fuglChickenHunting);
        AerialSoundRegistration.register(ModLoader.getMinecraftInstance().sndManager);
        AdvancedCraftingRegistry.register(settings);
        MinecraftForge.registerEntityLivingHandler(new MobEquipmentHooks());
        EnderPearlScarcity.register();
        if (settings.disableNightSkipping) MinecraftForge.registerSleepHandler(new BedRespawn());
        petroleumModel = ModLoader.getUniqueBlockModelID(this, false);
        PetroleumFluids.setRenderType(petroleumModel);
        DistillationRegistry.register(settings, this);
        DistillationSounds.register(ModLoader.getMinecraftInstance());
        ModLoader.setInGameHook(this, true, false); // EE2 EMC registration runs on the first eligible tick.
        ModLoader.setInGUIHook(this, true, false);
        System.out.println("[ZTO] v" + getVersion() + " loaded");
    }

    @Override
    public void modsLoaded() {
        emc.protectBeforeFirstWorld();
        cpw.mods.fml.common.FMLCommonHandler.instance().registerTickHandler(
                new BuildWatermark(ModLoader.getMinecraftInstance()));
        LUNAR.register(this, settings.lunarDebugKey, settings.lunarVerboseLogging,
                new SiegeDirector(settings.playerAssault, settings.assaultSpawnBudget, settings.assaultWaveInterval,
                        settings.assaultActiveCap, settings.assaultOuterRadius, settings.lunarPatrols,
                        settings.lunarOutdoorLightPressure, settings.experimentalEnderkinEncounters),
                settings.experimentalSiteSieges, settings.siteSiegeStructuralBreaching,
                settings.survivalDebugHud, settings.survivalDebugHudKey, settings.survivalDebugLogCapacity,
                settings.experimentalTerritorialThreat, settings.territorialHostileCapBonusPercent,
                settings.naturalEnderkinSpawning, settings.naturalAerialEncounters, settings.aerialEncounterCooldownSeconds,
                settings.electricJetpackWeather, settings.lunarAerialEncounters, settings.forestMagpies);
        DragDistributionIntegration.register();
        zed.tekkitoverhaul.integration.inventory.FurnaceFuelTransfer.register();
        ee2Fuels.onModsLoaded();
        AlchemicalPowerRegistry.register(settings);
        HopperRegistry.register(this, settings);
        TacticalHostiles.registerEggs(settings);
        AerialPredators.registerEgg(settings.aerialPredatorEgg);
        AerialPredators.registerSkelebirdEgg(settings.skelebirdEgg);
        AerialPredators.registerMagpieEgg(settings.magpieEgg);
        UnderwaterRegistry.register(settings);
        MotorboatRegistry.register(settings);
        ExpeditionRegistry.register(settings);
        AbyssalRegistry.register(settings, ModLoader.getUniqueBlockModelID(this, false));
        AbyssalWorldgen.register(settings.abyssalId("biome.abyssalTrench"));
        ObservatorySites.register();
        AbyssalWaterFaces.register();
        GuardianEncounters.register();
        zed.tekkitoverhaul.survival.CreatureEggs.register(settings.abyssalId("item.creatureEgg"));
        GuardianWorldTick.register(ModLoader.getMinecraftInstance());
        MotorboatClient.register(ModLoader.getMinecraftInstance());
        if (settings.creativeInventoryBackport) creativeInventory.register(this);
        DevBridge.startIfEnabled(getVersion(), LUNAR);
    }

    @Override
    public void keyboardEvent(KeyBinding key) {
        creativeInventory.onKeyPressed(key);
        LUNAR.onKeyPressed(key);
    }

    @Override
    public void registerAnimation(Minecraft minecraft) {
        RenderPetroleum.preloadTextures();
        DistillationRegistry.preloadTextures();
        DistillateBucketTextures.register();
        MotorboatClient.registerTextures();
        zed.tekkitoverhaul.exploration.expedition.ExpeditionItemModels.register();
    }

    @Override
    public void addRenderer(Map<Class<? extends Entity>, Render> renderers) {
        RenderMobEquipment.register(renderers);
        TacticalHostileRenderers.register(renderers);
        RenderAerialPredator.register(renderers);
        RenderMagpie.register(renderers);
        MotorboatClient.registerRenderer(renderers);
        renderers.put(EntityExpeditionBoat.class, new RenderExpeditionBoat());
        RenderAbyssalGuardian.register(renderers);
        RenderDiver.register(renderers);
        RenderAbyssalEnderkin.register(renderers);
        RenderAbyssalCustodian.register(renderers);
    }

    @Override
    public boolean renderWorldBlock(RenderBlocks renderer, IBlockAccess world, int x, int y, int z,
                                    Block block, int modelId) {
        if (HopperRegistry.block != null && modelId == HopperRegistry.model)
            return RenderHopper.render(renderer, world, x, y, z, block);
        if (modelId == DistillationRegistry.vesselModel())
            return RenderDistillationBlock.renderWorld(renderer, world, x, y, z, block);
        if (AbyssalRegistry.isMarineOrganism(block))
            return RenderMarineOrganism.render(renderer, world, block, x, y, z);
        return modelId == petroleumModel && RenderPetroleum.render(renderer, world, x, y, z, block);
    }

    @Override
    public void renderInvBlock(RenderBlocks renderer, Block block, int metadata, int modelId) {
        if (modelId == DistillationRegistry.vesselModel())
            RenderDistillationBlock.renderItem(renderer, block, metadata);
    }

    @Override
    public int addFuel(int id, int metadata) { return ee2Fuels.getBurnTime(id, metadata); }

    @Override
    public boolean onTickInGame(float partialTick, Minecraft minecraft) {
        emc.onGameTick(minecraft.mcDataDir, settings.emcProfile);
        zed.tekkitoverhaul.hopper.dev.HopperAcceptance.tick(minecraft);
        MobEquipmentFixture.tick(minecraft);
        thiefCompass.tick(minecraft);
        return true;
    }

    @Override
    public boolean onTickInGUI(float partialTick, Minecraft minecraft, GuiScreen screen) {
        zed.tekkitoverhaul.exploration.expedition.ExpeditionIc2Screens.tick(screen);
        craftingUx.tick(minecraft, screen, settings.partialRecipeFill, settings.craftingUxShortcut);
        DragDistributionIntegration.renderPreview(minecraft, minecraft.currentScreen);
        JetpackWeatherStatus.drawInventory(minecraft, screen);
        return true;
    }
}
