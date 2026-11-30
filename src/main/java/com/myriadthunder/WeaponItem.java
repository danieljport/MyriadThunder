package com.myriadthunder;

import com.myriadthunder.core.Data.WeaponKind;
import com.myriadthunder.world.FlyingSwords;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** A cultivator's weapon: sword, sabre, spear or flying sword, in three grades. A flying sword strikes at a distance when used. */
public class WeaponItem extends Item {
	public final WeaponKind kind;
	public final int grade;

	public WeaponItem(Item.Properties p, WeaponKind kind, int grade) {
		super(p);
		this.kind = kind;
		this.grade = grade;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (kind != WeaponKind.FLYING_SWORD) return super.use(level, player, hand);
		if (level.isClientSide()) return InteractionResult.SUCCESS;
		if (player instanceof ServerPlayer sp) FlyingSwords.launch(sp, player.getItemInHand(hand), this);
		return InteractionResult.SUCCESS;
	}
}
