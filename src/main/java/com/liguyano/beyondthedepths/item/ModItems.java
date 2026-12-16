package com.liguyano.beyondthedepths.item;
import com.liguyano.beyondthedepths.BeyondTheDepths;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
public final class ModItems {
 public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(BeyondTheDepths.MOD_ID);
 public static final DeferredItem<Item> ZOMBIE_ARM = ITEMS.registerSimpleItem("zombie_arm", p -> p.stacksTo(64));
 private ModItems() {}
}
