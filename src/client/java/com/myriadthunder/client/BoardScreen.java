package com.myriadthunder.client;

import com.myriadthunder.core.View;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * The sect's mission board (2.4.17): the day's postings pinned as notes on a board, the rest of the answers as
 * buttons below. The board and the notes are Sonnet's art (textures/gui/mission_board.png, mission_note_0 to 2 by
 * rank band); until they exist, plain wood and paper are drawn.
 */
public final class BoardScreen extends net.minecraft.client.gui.screens.Screen {
	static final String P = com.myriadthunder.core.Lang.NS + "mis.";
	static final int NOTE_W = 120, NOTE_MAX = 58, NOTE_MIN = 28, GAP = 5;
	static final int INK = 0xFF2A2018, INK_DIM = 0xFF6A5E50, PAPER = 0xFFE9DFC0, PAPER_DIM = 0xFFB8AE94, WOOD = 0xF0402A18, FRAME = 0xFF7A5630;
	static final int[] RIBBON = {0xFF9A8A70, 0xFF4E7FB8, 0xFFD8A830};

	final View.TalkV talk;
	final List<int[]> notes = new ArrayList<>();          // {x, y, opt index}
	final List<List<FormattedCharSequence>> text = new ArrayList<>();
	int panelX, panelY, panelW, panelH, textY, noteW = NOTE_W, noteH = NOTE_MAX;
	Identifier board, note[] = new Identifier[3];

	public BoardScreen(View.TalkV talk) {
		super(Component.literal(talk.title == null ? "" : V6Client.of(talk.title)));
		this.talk = talk;
	}

	@Override protected void init() {
		board = tex("mission_board");
		for (int b = 0; b < 3; b++) note[b] = tex("mission_note_" + b);
		panelW = Math.min(width - 16, 600);
		panelX = (width - panelW) / 2;
		text.clear();
		int th = 0;
		for (String s : talk.lines) {
			List<FormattedCharSequence> ls = font.split(Component.literal(V6Client.of(s)), panelW - 28);
			text.add(ls);
			th += ls.size() * 10 + 3;
		}
		int pinned = 0, others = 0;
		for (View.OptV o : talk.opts) if (o.note >= 0) pinned++; else others++;
		// as many columns as fit, and notes as tall as the screen allows
		int cols = Math.max(1, Math.min(5, (panelW - 28 + GAP) / (NOTE_W + GAP)));
		int room = height - 16 - (34 + th + 6) - others * 22 - 10;
		// a small screen: more, narrower columns before the notes grow too short
		while (cols < 5 && (pinned + cols - 1) / cols * (NOTE_MIN + 12 + GAP) > room && (panelW - 28) / (cols + 1) >= 88) cols++;
		noteW = (panelW - 28 - (cols - 1) * GAP) / cols;
		int rows = (pinned + cols - 1) / cols;
		noteH = rows == 0 ? NOTE_MAX : Math.max(NOTE_MIN, Math.min(NOTE_MAX, room / rows - GAP));
		panelH = Math.min(height - 16, 34 + th + 6 + rows * (noteH + GAP) + others * 22 + 10);
		panelY = Math.max(8, (height - panelH) / 2);
		textY = panelY + 30;
		int ny = textY + th + 6, i = 0;
		notes.clear();
		for (int idx = 0; idx < talk.opts.size(); idx++) {
			View.OptV o = talk.opts.get(idx);
			if (o.note < 0) continue;
			int x = panelX + 14 + (i % cols) * (noteW + GAP), y = ny + (i / cols) * (noteH + GAP);
			notes.add(new int[]{x, y, idx});
			final int k = idx;
			Button b = Button.builder(Component.empty(), z -> ClientState.send("talk", "", k)).bounds(x, y, noteW, noteH).build();
			b.active = o.active;
			if (o.tip != null) b.setTooltip(Tooltip.create(Component.literal(V6Client.of(o.tip))));
			addRenderableWidget(b);
			i++;
		}
		int y = Math.min(ny + rows * (noteH + GAP) + 2, panelY + panelH - others * 22 - 6);
		for (int idx = 0; idx < talk.opts.size(); idx++) {
			View.OptV o = talk.opts.get(idx);
			if (o.note >= 0) continue;
			final int k = idx;
			Button b = Button.builder(Component.literal(V6Client.of(o.label)), z -> ClientState.send("talk", "", k)).bounds(panelX + 14, y, panelW - 28, 20).build();
			b.active = o.active;
			if (o.tip != null) b.setTooltip(Tooltip.create(Component.literal(V6Client.of(o.tip))));
			addRenderableWidget(b);
			y += 22;
		}
	}

	static Identifier tex(String name) {
		Identifier id = V6Client.tex(name);
		return V6Client.exists(id) ? id : null;
	}

	@Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (board != null) g.blit(RenderPipelines.GUI_TEXTURED, board, panelX, panelY, 0, 0, panelW, panelH, 256, 192, 256, 192);
		else { g.fill(panelX, panelY, panelX + panelW, panelY + panelH, WOOD); g.outline(panelX, panelY, panelW, panelH, FRAME); g.outline(panelX + 3, panelY + 3, panelW - 6, panelH - 6, FRAME); }
		g.text(font, Component.literal(talk.title == null ? "" : V6Client.of(talk.title)).getVisualOrderText(), panelX + 14, panelY + 9, CultivationScreen.HEAD);
		if (talk.sub != null) g.text(font, Component.literal(V6Client.of(talk.sub)).getVisualOrderText(), panelX + 14, panelY + 19, CultivationScreen.DIM);
		int y = textY;
		for (List<FormattedCharSequence> ls : text) {
			for (FormattedCharSequence l : ls) { g.text(font, l, panelX + 14, y, CultivationScreen.TEXT); y += 10; }
			y += 3;
		}
		super.extractRenderState(g, mouseX, mouseY, a);
		// the notes, over their buttons
		for (int[] n : notes) {
			View.OptV o = talk.opts.get(n[2]);
			int x = n[0], ny = n[1], band = Math.max(0, Math.min(2, o.note));
			boolean hover = mouseX >= x && mouseX < x + noteW && mouseY >= ny && mouseY < ny + noteH;
			if (note[band] != null) g.blit(RenderPipelines.GUI_TEXTURED, note[band], x, ny, 0, 0, noteW, noteH, 96, 64, 96, 64, o.active ? 0xFFFFFFFF : 0xFF909090);
			else {
				g.fill(x, ny, x + noteW, ny + noteH, o.active ? PAPER : PAPER_DIM);
				g.fill(x, ny, x + 4, ny + noteH, RIBBON[band]);
				g.fill(x + noteW / 2 - 2, ny + 1, x + noteW / 2 + 2, ny + 4, 0xFFB03020);   // the pin
			}
			if (hover && o.active) g.outline(x - 1, ny - 1, noteW + 2, noteH + 2, 0xFFF2C76B);
			String label = V6Client.of(o.label);
			int cut = label.lastIndexOf(" (+");
			String head = cut > 0 ? label.substring(0, cut) : label, pay = cut > 0 ? label.substring(cut + 2, label.length() - 1) : "";
			int ink = o.active ? INK : INK_DIM, gold = o.active ? 0xFF5A3A10 : INK_DIM, rib = o.active ? RIBBON[band] : 0xFF8A2A20;
			String payLine = V6Client.t(P + "note.pay", pay), bandLine = band > 0 ? V6Client.t(P + "note.band." + band) : null;
			if (noteH < 44) {
				// compact: the kind (two short lines if there is room), then the pay and the rank on one line
				int cy = ny + 4, lines = noteH >= 33 ? 2 : 1;
				for (FormattedCharSequence l : font.split(Component.literal(head), noteW - 12)) { if (lines-- <= 0) break; g.text(font, l, x + 7, cy, ink, false); cy += 9; }
				payLine = pay;
				g.text(font, Component.literal(payLine).getVisualOrderText(), x + 7, ny + noteH - 11, gold, false);
				if (bandLine != null && font.width(payLine) + font.width(bandLine) + 18 < noteW) g.text(font, Component.literal(bandLine).getVisualOrderText(), x + noteW - 5 - font.width(bandLine), ny + noteH - 11, rib, false);
				continue;
			}
			int ty = ny + 8, lines = noteH >= 50 ? 2 : 1;
			for (FormattedCharSequence l : font.split(Component.literal(head), noteW - 12)) { if (lines-- <= 0) break; g.text(font, l, x + 8, ty, ink, false); ty += 10; }
			g.text(font, Component.literal(payLine).getVisualOrderText(), x + 8, ny + noteH - 22, gold, false);
			if (bandLine != null) g.text(font, Component.literal(bandLine).getVisualOrderText(), x + 8, ny + noteH - 12, rib, false);
		}
	}

	@Override public boolean isPauseScreen() { return false; }
}
