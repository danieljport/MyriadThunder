package com.myriadthunder.client;

import com.myriadthunder.SpiritGear;
import com.myriadthunder.core.Gear;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 2.4.29: the equipment page (a container screen): four armour slots, two rings, a pendant, a belt clasp, a soul artifact and the charging slot. Drawn in flat colours, no texture. */
public final class GearScreen extends AbstractContainerScreen<SpiritGear.Menu> {
	static final int PANEL = 0xFF2A2420, EDGE = 0xFF8C6B3E, SLOT = 0xFF14110F, SLOT_EDGE = 0xFF5A4630, LABEL = 0xFFE8D7B0, DIM = 0xFFA89880;

	public GearScreen(SpiritGear.Menu menu, Inventory inv, Component title) {
		super(menu, inv, title, 176, 166);
		inventoryLabelY = 73;
		inventoryLabelX = 30;   // clear of the feet slot
		titleLabelX = 98;       // beside the rings, clear of the slots
		titleLabelY = 10;
	}

	public static void register() {
		net.minecraft.client.gui.screens.MenuScreens.register(SpiritGear.MENU, GearScreen::new);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
		super.extractBackground(g, mouseX, mouseY, partial);
		int x = leftPos, y = topPos;
		g.fill(x - 1, y - 1, x + imageWidth + 1, y + imageHeight + 1, EDGE);
		g.fill(x, y, x + imageWidth, y + imageHeight, PANEL);
		for (int i = 0; i < Gear.N; i++) slot(g, x + SpiritGear.Menu.AT[i][0], y + SpiritGear.Menu.AT[i][1], i == Gear.CHARGE ? 0xFF3E6A8A : SLOT_EDGE);
		for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) slot(g, x + 8 + c * 18, y + 84 + r * 18, SLOT_EDGE);
		for (int c = 0; c < 9; c++) slot(g, x + 8 + c * 18, y + 142, SLOT_EDGE);
		// names beside the slots
		g.text(font, V6Client.t("myriadthunder.gear.slot.soul"), x + 100, y + 30, DIM, false);
		g.text(font, V6Client.t("myriadthunder.gear.slot.charge"), x + 104, y + 66, DIM, false);
		g.text(font, V6Client.t("myriadthunder.gear.slot.look"), x + 136, y + 48, DIM, false);
		String st = V6Client.t("myriadthunder.gear.slot.storage");
		g.text(font, st, x + 78 - font.width(st), y + 66, DIM, false);
	}

	static void slot(GuiGraphicsExtractor g, int x, int y, int edge) {
		g.fill(x - 1, y - 1, x + 17, y + 17, edge);
		g.fill(x, y, x + 16, y + 16, SLOT);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
		super.extractRenderState(g, mouseX, mouseY, partial);
		// what the worn pieces give, from the slots as the client sees them (the same rules as the server's)
		java.util.List<Gear.Piece> pieces = new java.util.ArrayList<>();
		for (int i = 0; i < Gear.CHARGE; i++) {
			var st = menu.slots.get(i).getItem();
			var q = SpiritGear.qi(st);
			if (q != null) pieces.add(new Gear.Piece(Gear.SLOTS[i], SpiritGear.grade(st), q.current() > 0));
		}
		if (minecraft.player != null) {
			var robe = minecraft.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
			var rq = SpiritGear.qi(robe);
			if (rq != null && SpiritGear.robeGrade(robe) > 0) pieces.add(new Gear.Piece("robe", SpiritGear.robeGrade(robe), rq.current() > 0));
		}
		Gear.Bonus b = Gear.sum(pieces);
		String line = V6Client.t("myriadthunder.gear.worn", pct(b.armour()), pct(b.regen()), pct(b.ease()), Math.round(b.health()));
		var lines = font.split(net.minecraft.network.chat.Component.literal(line), imageWidth);
		int ty = Math.max(2, topPos - 3 - lines.size() * 10);
		for (var l : lines) { g.text(font, l, leftPos, ty, LABEL, true); ty += 10; }
		extractTooltip(g, mouseX, mouseY);
	}

	static String pct(double v) { return Math.round(v * 100) + "%"; }
}
