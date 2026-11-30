package com.myriadthunder.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.myriadthunder.core.ForgeText;
import com.myriadthunder.core.Forging;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * 2.4.30: the forge screen. Keep the heat in the gold band with the bellows, strike five times as the hammer's mark
 * crosses the gold, then quench at a cherry red. Played here; each strike's quality goes to the server, which keeps the
 * session and makes the piece. Flat colours, no texture.
 */
public final class ForgeScreen extends net.minecraft.client.gui.screens.Screen {
	static final String P = ForgeText.P;
	static final int PANEL = 0xF0201A16, EDGE = 0xFF8C6B3E, TRACK = 0xFF14110F, GOLD = 0xFFE8B74A, HEAT = 0xFFFF7A2E, MARK = 0xFFF2F2F2, DIM = 0xFFA89880;

	final int diff;
	final boolean thermal;
	final long born = System.nanoTime();
	double heat = 0.45;
	int strikes;
	long lastStrike, quenchFrom = -1;
	boolean sent;
	int px, py, pw = 260, ph = 168;
	Button bellows, strike;

	public ForgeScreen(int diff, boolean thermal) {
		super(Component.literal(V6Client.t(P + "title")));
		this.diff = diff;
		this.thermal = thermal;
	}

	@Override protected void init() {
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		bellows = addRenderableWidget(Button.builder(Component.literal(V6Client.t(P + "screen.bellows")), b -> bellows()).bounds(px + 10, py + ph - 28, 110, 20).build());
		strike = addRenderableWidget(Button.builder(Component.literal(V6Client.t(P + "screen.strike")), b -> press()).bounds(px + pw - 130, py + ph - 28, 120, 20).build());
	}

	double secs() { return (System.nanoTime() - born) / 1e9; }

	/** The hammer's mark, 0 to 1 and back, as a triangle wave. */
	double markPos() {
		double ph = (secs() / Forging.SWEEP_S[diff]) % 1;
		return ph < 0.5 ? ph * 2 : 2 - ph * 2;
	}

	double glow() { return quenchFrom < 0 ? 1 : Math.max(0, 1 - (System.nanoTime() - quenchFrom) / 1e9 / Forging.QUENCH_S); }

	boolean hot() { return Math.abs(heat - Forging.BAND_MID) <= Forging.band(diff, thermal); }

	void bellows() { if (quenchFrom < 0) heat = Math.min(1, heat + Forging.BELLOWS); }

	void press() {
		if (sent) return;
		long now = System.nanoTime();
		if (quenchFrom < 0) {
			if (now - lastStrike < 350_000_000L) return;
			lastStrike = now;
			double q = Forging.strike(diff, Math.abs(markPos() - 0.5) * 2, hot());
			ClientState.send("forge", "strike", q);
			if (++strikes >= Forging.STRIKES) {
				quenchFrom = now;
				strike.setMessage(Component.literal(V6Client.t(P + "screen.quench")));
				bellows.active = false;
			}
		} else quench(Forging.quench(glow()));
	}

	void quench(double q) {
		if (sent) return;
		sent = true;
		ClientState.send("forge", "quench", q);
		minecraft.gui.setScreen(null);
	}

	@Override public void tick() {
		if (quenchFrom < 0) heat = Math.max(0, heat - Forging.HEAT_FALL * (thermal ? Forging.THERMAL_FALL : 1) / 20);
		else if (glow() <= 0) quench(0);
	}

	@Override public boolean keyPressed(KeyEvent e) {
		if (e.key() == InputConstants.KEY_SPACE) { press(); return true; }
		if (e.key() == InputConstants.KEY_B) { bellows(); return true; }
		return super.keyPressed(e);
	}

	@Override public void onClose() { minecraft.gui.setScreen(null); }

	@Override public void removed() {
		// leaving early: the strikes not made count as nothing, and the server still makes the piece
		if (!sent) { sent = true; ClientState.send("forge", "cancel", 0); }
	}

	@Override public boolean isPauseScreen() { return false; }

	@Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, EDGE);
		g.fill(px, py, px + pw, py + ph, PANEL);
		g.text(font, V6Client.t(P + "title"), px + 10, py + 8, GOLD, false);
		var help = font.split(Component.literal(V6Client.t(P + "screen.help")), pw - 20);
		int y = py + 20;
		for (var l : help) { g.text(font, l, px + 10, y, DIM, false); y += 9; }
		int bx = px + 10, bw = pw - 20;
		// heat
		y = py + 64;
		g.text(font, V6Client.t(P + "screen.heat"), bx, y - 10, DIM, false);
		g.fill(bx, y, bx + bw, y + 8, TRACK);
		double half = Forging.band(diff, thermal);
		g.fill(bx + (int) (bw * (Forging.BAND_MID - half)), y, bx + (int) (bw * Math.min(1, Forging.BAND_MID + half)), y + 8, 0x80E8B74A);
		g.fill(bx, y + 2, bx + (int) (bw * heat), y + 6, hot() ? HEAT : 0xFF8A4A2A);
		// hammer, or the glow at the quench
		y = py + 94;
		if (quenchFrom < 0) {
			g.text(font, V6Client.t(P + "screen.hammer") + "  " + V6Client.t(P + "screen.strikes", Math.min(Forging.STRIKES, strikes + 1), Forging.STRIKES), bx, y - 10, DIM, false);
			g.fill(bx, y, bx + bw, y + 10, TRACK);
			double m = Forging.MARK[diff] / 2;
			g.fill(bx + (int) (bw * (0.5 - m)), y, bx + (int) (bw * (0.5 + m)), y + 10, GOLD);
			int mx = bx + (int) (bw * markPos());
			g.fill(mx - 1, y - 2, mx + 2, y + 12, MARK);
		} else {
			double gl = glow();
			g.text(font, V6Client.t(P + "screen.quenching"), bx, y - 10, DIM, false);
			int r = (int) (80 + 175 * Math.min(1, gl * 1.6)), gg = (int) (20 + 235 * Math.max(0, gl - 0.45) / 0.55), b = (int) (20 + 200 * Math.max(0, gl - 0.75) / 0.25);
			g.fill(bx, y, bx + bw, y + 10, 0xFF000000 | (Math.min(255, r) << 16) | (Math.min(255, gg) << 8) | Math.min(255, b));
			int tx = bx + (int) (bw * (1 - 0.45));
			g.fill(tx - 1, y - 2, tx + 2, y + 12, GOLD);
			int gx = bx + (int) (bw * (1 - gl));
			g.fill(gx - 1, y - 2, gx + 1, y + 12, MARK);
		}
		super.extractRenderState(g, mouseX, mouseY, a);
	}
}
