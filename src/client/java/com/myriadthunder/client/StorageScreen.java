package com.myriadthunder.client;

import com.myriadthunder.SpiritStorage;
import com.myriadthunder.core.Gear;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 2.4.32: spiritual storage, a page of 54 places with page buttons; closed places are shaded. Flat colours as the equipment page. */
public final class StorageScreen extends AbstractContainerScreen<SpiritStorage.Menu> {
	static final int SHUT = 0xC0302820;
	Button prev, next;

	public StorageScreen(SpiritStorage.Menu menu, Inventory inv, Component title) {
		super(menu, inv, title, 176, SpiritStorage.Menu.INV + 76);
		inventoryLabelY = SpiritStorage.Menu.INV - 11;
		titleLabelY = 6;
	}

	public static void register() {
		net.minecraft.client.gui.screens.MenuScreens.register(SpiritStorage.MENU, StorageScreen::new);
	}

	@Override
	protected void init() {
		super.init();
		prev = addRenderableWidget(Button.builder(Component.literal("<"), b -> page(0)).bounds(leftPos + imageWidth - 40, topPos + SpiritStorage.Menu.INV - 14, 16, 12).build());
		next = addRenderableWidget(Button.builder(Component.literal(">"), b -> page(1)).bounds(leftPos + imageWidth - 22, topPos + SpiritStorage.Menu.INV - 14, 16, 12).build());
	}

	void page(int id) {
		if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
		super.extractBackground(g, mouseX, mouseY, partial);
		int x = leftPos, y = topPos;
		g.fill(x - 1, y - 1, x + imageWidth + 1, y + imageHeight + 1, GearScreen.EDGE);
		g.fill(x, y, x + imageWidth, y + imageHeight, GearScreen.PANEL);
		for (int r = 0; r < 6; r++) for (int c = 0; c < 9; c++) {
			int k = c + r * 9;
			if (!menu.slots.get(k).isActive()) continue;
			GearScreen.slot(g, x + 8 + c * 18, y + SpiritStorage.Menu.TOP + r * 18, GearScreen.SLOT_EDGE);
		}
		int inv = SpiritStorage.Menu.INV;
		for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) GearScreen.slot(g, x + 8 + c * 18, y + inv + r * 18, GearScreen.SLOT_EDGE);
		for (int c = 0; c < 9; c++) GearScreen.slot(g, x + 8 + c * 18, y + inv + 58, GearScreen.SLOT_EDGE);
		String places = V6Client.t("myriadthunder.storage.places", menu.data.get(1));
		g.text(font, places, x + imageWidth - 8 - font.width(places), y + 6, GearScreen.DIM, false);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
		int pages = menu.pages();
		prev.visible = next.visible = pages > 1;
		prev.active = menu.data.get(0) > 0;
		next.active = menu.data.get(0) < pages - 1;
		super.extractRenderState(g, mouseX, mouseY, partial);
		// closed places: shaded over what they hold
		for (int k = 0; k < Gear.PAGE; k++) {
			if (!menu.slots.get(k).isActive() || menu.open(k)) continue;
			int sx = leftPos + 8 + (k % 9) * 18, sy = topPos + SpiritStorage.Menu.TOP + (k / 9) * 18;
			g.fill(sx, sy, sx + 16, sy + 16, SHUT);
		}
		if (pages > 1) {
			String p = V6Client.t("myriadthunder.storage.page", menu.data.get(0) + 1, pages);
			g.text(font, p, leftPos + imageWidth - 44 - font.width(p), topPos + SpiritStorage.Menu.INV - 11, GearScreen.DIM, false);
		}
		extractTooltip(g, mouseX, mouseY);
	}
}
