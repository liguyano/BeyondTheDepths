package com.liguyano.beyondthedepths;
import com.liguyano.beyondthedepths.item.ModItems;
import com.liguyano.beyondthedepths.loot.MobDrops;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.world.item.CreativeModeTabs;

@Mod(BeyondTheDepths.MOD_ID)
public class BeyondTheDepths {
 public static final String MOD_ID = "beyondthedepths";
 public BeyondTheDepths(IEventBus bus) {
  ModItems.ITEMS.register(bus);
  bus.addListener(this::addCreative);
  NeoForge.EVENT_BUS.addListener(MobDrops::onLivingDrops);
 }
 private void addCreative(BuildCreativeModeTabContentsEvent event) {
  if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(ModItems.ZOMBIE_ARM.get());
 }
}
