package com.myriadthunder.client;

import com.myriadthunder.client.ui.UiSettings;
import com.myriadthunder.core.Codex;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.View;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The corner panel (realm, Qi, foundation, circulation) and the tribulation ring. */
public final class CultivationHud {
	private CultivationHud() {}

	static final int GOLD = 0xFFF2C76B, QI = 0xFF6CD3FF, QI_SPARE = 0xFFB8ECFF, MART = 0xFFFF8A5C, MART_SPARE = 0xFFFFC2A8,
		DIM = 0xFFB0B0B0, WHITE = 0xFFFFFFFF, BACK = 0x90000000, BAR_BACK = 0xFF2A2A35, GREEN = 0xFF7FE07F, RED = 0xFFFF6B6B, PURPLE = 0xFFC9B2FF;

	public static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.hud.isHidden()) return;   // F1 hides the HUD (2.5.0.0)
		View v = ClientState.view;
		if (v == null || v.c == null) return;
		Font f = mc.font;
		Cultivator c = v.c;
		if (!c.created) {
			g.text(f, "Myriad Thunder: press K to begin", 6, 6, GOLD);
			return;
		}
		if (!UiSettings.hudFull) { Chips.draw(g, f, compact(g, f, v, c)); tribulation(g, f); return; }
		int x = 6, w = 132;
		// keep clear of the boss bar during a master fight or a duel
		int y = v.gate != null && v.gateVit < 0 ? 34 : 6;
		boolean qi = !"MARTIAL".equals(c.path), mart = !"CULTIVATOR".equals(c.path);
		// 2.5.1.3: the panel is as wide as its widest line (a long place name, a line of advice), and the advice breaks into lines
		int lim = Math.max(w, Math.min(w + 90, g.guiWidth() - 2 * x - 6));   // never wider than the screen leaves room for
		java.util.List<String> hintLines = v.hint != null ? wrap(f, v.hint, lim, 3) : java.util.List.of();
		String whereT = v.zone != null ? clip(f, V6Client.of(v.zone), lim) : null;
		String realmT = qi ? clip(f, v.realm + (c.r < Data.TRUE_IMMORTAL ? ", " + v.step : ""), lim) : "";
		String martT = mart ? clip(f, v.martial, lim) : "";
		String buffT = clip(f, buffs(c, v, true), lim);
		String needT = qi ? "Qi " + num(c.qi) + " / " + num(Math.max(1e-9, v.need)) + "  +" + num(v.qiRate) + "/s" : "";
		String trainT = mart ? "Training " + num(c.mxp) + " / " + num(Math.max(1e-9, v.mNeed)) + "  +" + num(v.mRate) + "/s" : "";
		String densT = "Qi density x" + String.format("%.2f", v.field) + (v.fieldPhase != null ? " " + v.fieldPhase.charAt(0) + v.fieldPhase.substring(1).toLowerCase() : "")
			+ (v.matMult > 1 ? (v.meditating ? ", mat x" : ", mat (sit) x") + String.format("%.1f", v.matMult) : "");
		int pw = widest(f, w, realmT, martT, needT, trainT, densT, whereT, v.flying ? flying(v, qi) : "", buffT);
		for (String hl : hintLines) pw = Math.max(pw, f.width(hl));
		int lines = 2 + (qi ? 2 : 0) + (mart ? 2 : 0) + 4 + hintLines.size() + (v.flying ? 1 : 0) + (v.zone != null ? 1 : 0) + (v.depleted ? 1 : 0);
		g.fill(x - 3, y - 3, x + pw + 3, y + lines * 11 + 4, BACK);
		Chips.draw(g, f, y + lines * 11 + 4);
		if (qi) {
			g.text(f, realmT, x, y, GOLD); y += 11;
			double need = Math.max(1e-9, v.need);
			bar(g, x, y, w, c.qi / need, QI, QI_SPARE);
			y += 6;
			g.text(f, "Qi " + num(c.qi) + " / " + num(need) + "  +" + num(v.qiRate) + "/s", x, y, DIM); y += 11;
			mini(g, x, y - 2, w, v.found, GOLD);
			y += 3;
		}
		if (mart) {
			g.text(f, martT, x, y, MART); y += 11;
			double need = Math.max(1e-9, v.mNeed);
			bar(g, x, y, w, c.mxp / need, MART, MART_SPARE);
			y += 6;
			g.text(f, "Training " + num(c.mxp) + " / " + num(need) + "  +" + num(v.mRate) + "/s", x, y, DIM); y += 11;
			if (!qi) { mini(g, x, y - 2, w, v.mTemper, GOLD); y += 3; }
		}
		// circulation: the light sweeps, press G as it crosses the gold mark
		y += 2;
		int charges = (int) Math.floor(c.circ);
		g.text(f, (qi ? "Circulate" : "Temper") + " (G)", x, y, charges > 0 ? WHITE : DIM);
		for (int i = 0; i < v.circMax; i++) g.fill(x + 84 + i * 8, y + 1, x + 90 + i * 8, y + 7, i < charges ? GOLD : BAR_BACK);
		y += 11;
		int bx = x, bw = w;
		g.fill(bx, y, bx + bw, y + 6, BAR_BACK);
		int mx = bx + (int) Math.round(ClientState.mark * bw);
		int good = (int) Math.round(Data.ZONE_GOOD * bw), perfect = (int) Math.round(Data.ZONE_PERFECT * bw);
		g.fill(Math.max(bx, mx - good), y + 1, Math.min(bx + bw, mx + good), y + 5, 0xFF4A4060);
		g.fill(Math.max(bx, mx - perfect), y, Math.min(bx + bw, mx + perfect), y + 6, 0xFF8A6A20);
		g.fill(mx, y - 1, mx + 1, y + 7, GOLD);
		if (charges > 0) {
			int lx = bx + (int) Math.round(ClientState.sweep() * bw);
			g.fill(lx - 1, y - 2, lx + 2, y + 8, WHITE);
		}
		if (ClientState.circFlash != null && System.currentTimeMillis() - ClientState.circFlashAt < 900) g.text(f, ClientState.circFlash, x + w - f.width(ClientState.circFlash), y - 11, GOLD);
		y += 10;
		// buffs
		g.text(f, buffT, x, y, c.injuryLeft > 0 ? RED : QI_SPARE); y += 11;
		// the qi of this place
		String dens = "Qi density x" + String.format("%.2f", v.field) + (v.fieldPhase != null ? " " + v.fieldPhase.charAt(0) + v.fieldPhase.substring(1).toLowerCase() : "")
			+ (v.matMult > 1 ? (v.meditating ? ", mat x" : ", mat (sit) x") + String.format("%.1f", v.matMult) : "");
		g.text(f, dens, x, y, v.field >= 2 ? GOLD : v.field >= 1.2 ? QI : DIM); y += 11;
		if (v.depleted) { g.text(f, V6Client.t(com.myriadthunder.core.Lang.NS + "hud.depleted"), x, y, RED); y += 11; }   // 2.4.22
		// where you stand: the piece's own zone, else the court of the sect (O14)
		if (whereT != null) { g.text(f, whereT, x, y, DIM); y += 11; }
		if (v.flying) { g.text(f, v.flightCost <= 0 ? "Flying: effortless" : "Flying: -" + num(v.flightCost) + (qi ? " Qi/s" : " training/s"), x, y, PURPLE); y += 11; }
		for (String hl : hintLines) { g.text(f, hl, x, y, DIM); y += 11; }
		tribulation(g, f);
	}

	/**
	 * 2.5.0.0: the compact HUD, the default. The realm and the qi bar (with its numbers inside it), the circulation bar only
	 * while a charge is ready, the buffs only while there are some, the density of the place only when it is out of the
	 * ordinary, and the advice only in the first hours or when something waits on you. The full HUD (options) shows all of it, always.
	 * Returns the bottom edge of the panel, where the notices go.
	 */
	static int compact(GuiGraphicsExtractor g, Font f, View v, Cultivator c) {
		int x = 6, w = 150;
		int y = v.gate != null && v.gateVit < 0 ? 34 : 6;
		boolean qi = !"MARTIAL".equals(c.path), mart = !"CULTIVATOR".equals(c.path);
		int charges = (int) Math.floor(c.circ);
		boolean flash = ClientState.circFlash != null && System.currentTimeMillis() - ClientState.circFlashAt < 900;
		boolean circ = charges > 0 || flash;
		String buffs = buffs(c, v, false);
		boolean dens = v.field >= 1.2 || v.field < 0.85 || v.matMult > 1;
		boolean urgent = v.hintWait || c.freePts > 0 || c.duelPending > 0 || c.ascendReady || c.waitingPill || (qi && v.canBreak);
		boolean hint = v.hint != null && (c.playSec < 5400 || urgent);
		// 2.5.1.3: the panel is as wide as its widest line (a long place name, a line of advice), and the advice breaks into lines
		int lim = Math.max(w, Math.min(w + 90, g.guiWidth() - 2 * x - 6));
		java.util.List<String> hintLines = hint ? wrap(f, v.hint, lim, 3) : java.util.List.of();
		String whereT = v.zone != null ? clip(f, V6Client.of(v.zone), lim) : null;
		String realmT = qi ? clip(f, v.realm + (c.r < Data.TRUE_IMMORTAL ? ", " + v.step : ""), lim) : "";
		String martT = mart ? clip(f, v.martial, lim) : "";
		int pw = widest(f, w, realmT, martT, buffs.isEmpty() ? "" : clip(f, buffs, lim), dens ? density(v) : "", whereT == null ? "" : whereT, v.flying ? flying(v, qi) : "");
		for (String hl : hintLines) pw = Math.max(pw, f.width(hl));
		int h = (qi ? 23 : 0) + (mart ? (qi ? 21 : 23) : 0) + (circ ? 22 : 0) + (buffs.isEmpty() ? 0 : 11) + (dens ? 11 : 0) + (v.depleted ? 11 : 0)
			+ (v.zone != null ? 11 : 0) + (v.flying ? 11 : 0) + hintLines.size() * 11;
		g.fill(x - 3, y - 3, x + pw + 3, y + h + 1, BACK);
		int bottom = y + h + 1;
		if (qi) {
			g.text(f, realmT, x, y, GOLD); y += 11;
			double need = Math.max(1e-9, v.need);
			textBar(g, f, x, y, w, c.qi / need, QI, QI_SPARE, "Qi " + num(c.qi) + " / " + num(need), "+" + num(v.qiRate) + "/s");
			y += 10;
			mini(g, x, y, w, v.found, GOLD);
			y += 2;
		}
		if (mart) {
			g.text(f, martT, x, y, MART); y += 11;
			double need = Math.max(1e-9, v.mNeed);
			textBar(g, f, x, y, w, c.mxp / need, MART, MART_SPARE, "Training " + num(c.mxp) + " / " + num(need), "+" + num(v.mRate) + "/s");
			y += 10;
			if (!qi) { mini(g, x, y, w, v.mTemper, GOLD); y += 2; }   // a Dual has no tempering bar of its own
		}
		if (circ) {
			y += 2;
			String lab = (qi ? "Circulate" : "Temper") + " (" + CodexPage.keyName(MyriadThunderClient.CIRCULATE) + ")";
			int sx = Math.min(x + w - v.circMax * 8, x + Math.max(84, f.width(lab) + 6));   // the squares follow a long key name, but stay on the panel
			g.text(f, clip(f, lab, sx - x - 4), x, y, charges > 0 ? WHITE : DIM);
			for (int i = 0; i < v.circMax; i++) g.fill(sx + i * 8, y + 1, sx + 6 + i * 8, y + 7, i < charges ? GOLD : BAR_BACK);
			y += 11;
			circBar(g, f, x, y, w, charges);
			y += 9;
		}
		if (!buffs.isEmpty()) { g.text(f, clip(f, buffs, lim), x, y, c.injuryLeft > 0 ? RED : QI_SPARE); y += 11; }
		if (dens) { g.text(f, density(v), x, y, v.field >= 2 ? GOLD : v.field >= 1.2 ? QI : DIM); y += 11; }
		if (v.depleted) { g.text(f, V6Client.t(com.myriadthunder.core.Lang.NS + "hud.depleted"), x, y, RED); y += 11; }
		if (whereT != null) { g.text(f, whereT, x, y, DIM); y += 11; }
		if (v.flying) { g.text(f, flying(v, qi), x, y, PURPLE); y += 11; }
		for (String hl : hintLines) { g.text(f, hl, x, y, DIM); y += 11; }
		return bottom;
	}

	/** A bar with its words inside it: the amounts on the left, the rate on the right when there is room. */
	static void textBar(GuiGraphicsExtractor g, Font f, int x, int y, int w, double frac, int col, int spare, String left, String right) {
		g.fill(x, y, x + w, y + 10, BAR_BACK);
		double f1 = Math.max(0, Math.min(1, frac));
		g.fill(x, y, x + (int) Math.round(w * f1), y + 10, (col & 0x00FFFFFF) | 0xB0000000);
		if (frac > 1) g.fill(x, y, x + (int) Math.round(w * Math.min(1, (frac - 1) / Data.FOUND_CAP)), y + 2, spare);
		g.text(f, left, x + 3, y + 1, WHITE);
		if (f.width(left) + f.width(right) + 12 <= w) g.text(f, right, x + w - 3 - f.width(right), y + 1, WHITE);
	}

	/** The circulation bar: the gold mark, and the light that sweeps while a charge is ready. */
	static void circBar(GuiGraphicsExtractor g, Font f, int bx, int y, int bw, int charges) {
		g.fill(bx, y, bx + bw, y + 6, BAR_BACK);
		int mx = bx + (int) Math.round(ClientState.mark * bw);
		int good = (int) Math.round(Data.ZONE_GOOD * bw), perfect = (int) Math.round(Data.ZONE_PERFECT * bw);
		g.fill(Math.max(bx, mx - good), y + 1, Math.min(bx + bw, mx + good), y + 5, 0xFF4A4060);
		g.fill(Math.max(bx, mx - perfect), y, Math.min(bx + bw, mx + perfect), y + 6, 0xFF8A6A20);
		g.fill(mx, y - 1, mx + 1, y + 7, GOLD);
		if (charges > 0) {
			int lx = bx + (int) Math.round(ClientState.sweep() * bw);
			g.fill(lx - 1, y - 2, lx + 2, y + 8, WHITE);
		}
		if (ClientState.circFlash != null && System.currentTimeMillis() - ClientState.circFlashAt < 900) g.text(f, ClientState.circFlash, bx + bw - f.width(ClientState.circFlash), y - 11, GOLD);
	}

	/** The buffs and the like, in one line; full: also the prompts that are not buffs. */
	static String buffs(Cultivator c, View v, boolean full) {
		StringBuilder b = new StringBuilder();
		if (c.breathLeft > 0) b.append("Breath x3 ").append((int) Math.ceil(c.breathLeft)).append("s  ");
		else if (c.breathCd <= 0 && (full || Codex.state(c, "breath") < Codex.UNDERSTOOD)) b.append("Breath ready (").append(CodexPage.keyName(MyriadThunderClient.BREATH)).append(")  ");
		if (v.meditating) b.append("Meditating x2  ");
		if (c.qiPillLeft > 0) b.append("Pill ").append((int) Math.ceil(c.qiPillLeft / 60)).append("m  ");
		if (c.injuryLeft > 0) b.append("Injured ").append((int) Math.ceil(c.injuryLeft / 60)).append("m");
		if (v.bathing) b.append("  Bath x").append(String.format("%.2f", c.bathMult));
		if (c.blessLeft > 0) b.append("  Blessed");
		String imp = imperial(c);
		if (imp != null) b.append("  ").append(imp);
		return b.toString().trim();
	}

	/** 2.5.1.7: "Imperial Support 12s" while the support is on (D-I8), else null. */
	public static String imperial(Cultivator c) {
		Double left = c.status == null ? null : c.status.get(com.myriadthunder.core.ImperialSupport.KEY);
		if (left == null || left <= 0) return null;
		return V6Client.t(com.myriadthunder.core.ImperialText.NAME) + " " + (int) Math.ceil(left) + "s";
	}

	static String density(View v) {
		return "Qi density x" + String.format("%.2f", v.field) + (v.fieldPhase != null ? " " + v.fieldPhase.charAt(0) + v.fieldPhase.substring(1).toLowerCase() : "")
			+ (v.matMult > 1 ? (v.meditating ? ", mat x" : ", mat (sit) x") + String.format("%.1f", v.matMult) : "");
	}

	static String flying(View v, boolean qi) { return v.flightCost <= 0 ? "Flying: effortless" : "Flying: -" + num(v.flightCost) + (qi ? " Qi/s" : " training/s"); }

	static String clip(Font f, String s, int w) {
		while (s.length() > 3 && f.width(s) > w) s = s.substring(0, s.length() - 4) + "...";
		return s;
	}

	/** The panel's text width: the bars' width, or the widest of its lines if one runs wider (2.5.1.3: the box used to stop at the bars, and a long line spilled out over the world). */
	static int widest(Font f, int min, String... lines) {
		int w = min;
		for (String l : lines) if (l != null) w = Math.max(w, f.width(l));
		return w;
	}

	/** Words broken into at most n lines of at most w pixels; the last line ends in dots when the text runs on (2.5.1.3). */
	static java.util.List<String> wrap(Font f, String s, int w, int n) {
		java.util.List<String> out = new java.util.ArrayList<>();
		String[] words = s.split(" ");
		StringBuilder cur = new StringBuilder();
		int i = 0;
		for (; i < words.length; i++) {
			String t = cur.length() == 0 ? words[i] : cur + " " + words[i];
			if (cur.length() == 0 || f.width(t) <= w) { cur.setLength(0); cur.append(t); continue; }
			if (out.size() == n - 1) break;
			out.add(cur.toString());
			cur.setLength(0);
			cur.append(words[i]);
		}
		if (i < words.length) {
			StringBuilder rest = new StringBuilder(cur);
			for (int k = i; k < words.length; k++) rest.append(' ').append(words[k]);
			out.add(clip(f, rest.toString(), w));
		} else if (cur.length() > 0) out.add(clip(f, cur.toString(), w));
		return out;
	}

	static void tribulation(GuiGraphicsExtractor g, Font f) {
		long now = System.currentTimeMillis();
		int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
		if (ClientState.endAt > 0 && now - ClientState.endAt < 3000) {
			String s = ClientState.endOk ? "The heavens relent. You endure." : "The lightning breaks you.";
			g.centeredText(f, s, cx, cy - 40, ClientState.endOk ? GOLD : RED);
			return;
		}
		if (!ClientState.inTribulation()) return;
		// vitality
		int w = 120;
		g.fill(cx - w / 2 - 1, cy + 30, cx + w / 2 + 1, cy + 37, 0xFF000000);
		g.fill(cx - w / 2, cy + 31, cx - w / 2 + (int) Math.round(w * Math.max(0, Math.min(1, ClientState.tribVit))), cy + 36, PURPLE);
		g.centeredText(f, "Strike " + Math.max(1, ClientState.tribI + 1) + " of " + ClientState.tribN + ". Guard: V or G. Skip: open K", cx, cy + 40, WHITE);
		ring(g, cx, cy, 14, GOLD, 72);
		if (ClientState.warnAt > 0) {
			double p = (now - ClientState.warnAt) / 1000.0 / ClientState.warnSec;
			if (p <= 1.15) {
				double r = 14 + 70 * Math.max(0, 1 - p);
				ring(g, cx, cy, r, ClientState.pressed ? 0xFF808080 : WHITE, 96);
			}
		}
		if (ClientState.hitAt > 0 && now - ClientState.hitAt < 700) {
			String[] q = {"Perfect guard", "Good guard", "Struck"};
			int qi = Math.max(0, Math.min(2, ClientState.hitQuality));
			g.centeredText(f, q[qi], cx, cy - 30, qi == 0 ? GOLD : qi == 1 ? QI : RED);
		}
	}

	static void ring(GuiGraphicsExtractor g, int cx, int cy, double r, int col, int points) {
		for (int i = 0; i < points; i++) {
			double a = 2 * Math.PI * i / points;
			int px = cx + (int) Math.round(Math.cos(a) * r), py = cy + (int) Math.round(Math.sin(a) * r);
			g.fill(px - 1, py - 1, px + 1, py + 1, col);
		}
	}

	static void bar(GuiGraphicsExtractor g, int x, int y, int w, double frac, int col, int spare) {
		g.fill(x, y, x + w, y + 4, BAR_BACK);
		double f1 = Math.max(0, Math.min(1, frac));
		g.fill(x, y, x + (int) Math.round(w * f1), y + 4, col);
		if (frac > 1) g.fill(x, y, x + (int) Math.round(w * Math.min(1, (frac - 1) / Data.FOUND_CAP)), y + 2, spare);
	}

	static void mini(GuiGraphicsExtractor g, int x, int y, int w, double frac, int col) {
		g.fill(x, y, x + w, y + 2, BAR_BACK);
		g.fill(x, y, x + (int) Math.round(w * Math.max(0, Math.min(1, frac))), y + 2, col);
	}

	public static String num(double v) {
		double a = Math.abs(v);
		if (a < 1000) return a < 10 && a != Math.rint(a) ? String.format("%.1f", v) : String.valueOf(Math.round(v));
		String[] u = {"k", "M", "B", "T", "Qa", "Qi"};
		int i = -1;
		while (a >= 1000 && i < u.length - 1) { a /= 1000; v /= 1000; i++; }
		return String.format(a < 10 ? "%.2f%s" : a < 100 ? "%.1f%s" : "%.0f%s", v, u[i]);
	}
}
