package com.myriadthunder.client;

import com.myriadthunder.core.GearText;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** 2.4.29: Light Streak to typed coordinates: east (x) and south (z), then go. */
public final class StreakScreen extends net.minecraft.client.gui.screens.Screen {
	static final String S = GearText.S;
	final net.minecraft.client.gui.screens.Screen back;
	EditBox x, z;
	Button go;
	int px, py, pw = 220, ph = 104;

	public StreakScreen(net.minecraft.client.gui.screens.Screen back) {
		super(Component.literal(V6Client.t(S + "title")));
		this.back = back;
	}

	@Override protected void init() {
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		var me = minecraft.player;
		x = box(px + 10, me == null ? "" : String.valueOf((int) Math.floor(me.getX())), S + "x");
		z = box(px + pw / 2 + 5, me == null ? "" : String.valueOf((int) Math.floor(me.getZ())), S + "z");
		go = addRenderableWidget(Button.builder(Component.literal(V6Client.t(S + "go")), b -> {
			ClientState.send("streak", x.getValue().trim() + "," + z.getValue().trim(), 0);
			onClose();
		}).bounds(px + 10, py + ph - 28, pw - 20, 20).build());
		setInitialFocus(x);
		check();
	}

	EditBox box(int bx, String value, String hint) {
		EditBox b = new EditBox(font, bx, py + 46, pw / 2 - 15, 18, Component.literal(V6Client.t(hint)));
		b.setMaxLength(9);
		b.setValue(value);
		b.setHint(Component.literal(V6Client.t(hint)));
		b.setResponder(s -> check());
		return addRenderableWidget(b);
	}

	void check() {
		if (go != null) go.active = num(x.getValue()) && num(z.getValue());
	}

	static boolean num(String s) {
		try { Integer.parseInt(s.trim()); return true; } catch (NumberFormatException e) { return false; }
	}

	@Override public void onClose() { minecraft.gui.setScreen(null); }

	@Override public boolean isPauseScreen() { return false; }

	@Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.fill(px, py, px + pw, py + ph, 0xE0101018);
		g.outline(px, py, pw, ph, 0xFF6A5A30);
		g.text(font, V6Client.t(S + "title"), px + 10, py + 8, CultivationScreen.HEAD, false);
		g.text(font, V6Client.t(S + "x"), px + 10, py + 34, CultivationScreen.DIM, false);
		g.text(font, V6Client.t(S + "z"), px + pw / 2 + 5, py + 34, CultivationScreen.DIM, false);
		super.extractRenderState(g, mouseX, mouseY, a);
	}
}
