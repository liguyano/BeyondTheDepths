package com.liguyano.beyondthedepths.loot;
import com.liguyano.beyondthedepths.item.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
public final class MobDrops {
 private static final float ZOMBIE_ARM_CHANCE = 0.02f;
 private MobDrops() {}
 public static void onLivingDrops(LivingDropsEvent event) {
  var mob = event.getEntity();
  if (mob.getType() != EntityType.ZOMBIE || !(mob.level() instanceof ServerLevel level)) return;
  if (!(event.getSource().getEntity() instanceof Player)) return;
  if (mob.getRandom().nextFloat() >= ZOMBIE_ARM_CHANCE) return;
  event.getDrops().add(new ItemEntity(level, mob.getX(), mob.getY(), mob.getZ(), new ItemStack(ModItems.ZOMBIE_ARM.get())));
 }
}
