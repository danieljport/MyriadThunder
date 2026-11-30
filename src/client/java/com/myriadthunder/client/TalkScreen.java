package com.myriadthunder.client;

import com.myriadthunder.core.View;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** A conversation with someone in the world: what they say, and what you can answer. */
public final class TalkScreen extends net.minecraft.client.gui.screens.Screen {
	final View.TalkV talk;
	final List<List<FormattedCharSequence>> text = new ArrayList<>();
	int panelX, panelY, panelW, panelH, textY;

	public TalkScreen(View.TalkV talk) {
		super(Component.literal(talk.title == null ? "" : V6Client.of(talk.title)));
		this.talk = talk;
	}

	@Override protected void init() {
		panelW = Math.min(width - 16, 380);
		panelX = (width - panelW) / 2;
		text.clear();
		int th = 0;
		for (String s : talk.lines) {
			List<FormattedCharSequence> ls = font.split(Component.literal(V6Client.of(s)), panelW - 20);
			text.add(ls);
			th += ls.size() * 10 + 4;
		}
		int n = talk.opts.size();
		panelH = Math.min(height - 16, 34 + th + n * 22 + 8);
		panelY = Math.max(8, (height - panelH) / 2);
		textY = panelY + 30;
		int y = Math.min(textY + th + 4, panelY + panelH - n * 22 - 4);
		for (int i = 0; i < n; i++) {
			View.OptV o = talk.opts.get(i);
			final int idx = i;
			Button b = Button.builder(Component.literal(V6Client.of(o.label)), x -> ClientState.send("talk", "", idx)).bounds(panelX + 10, y, panelW - 20, 20).build();
			b.active = o.active;
			if (o.tip != null) b.setTooltip(Tooltip.create(Component.literal(V6Client.of(o.tip))));
			addRenderableWidget(b);
			y += 22;
		}
	}

	@Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xE0101018);
		g.outline(panelX, panelY, panelW, panelH, 0xFF6A5A30);
		g.text(font, Component.literal(talk.title == null ? "" : V6Client.of(talk.title)).getVisualOrderText(), panelX + 10, panelY + 8, CultivationScreen.HEAD);
		if (talk.sub != null) g.text(font, Component.literal(V6Client.of(talk.sub)).getVisualOrderText(), panelX + 10, panelY + 18, CultivationScreen.DIM);
		int y = textY;
		for (List<FormattedCharSequence> ls : text) {
			for (FormattedCharSequence l : ls) { g.text(font, l, panelX + 10, y, CultivationScreen.TEXT); y += 10; }
			y += 4;
		}
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	@Override public boolean isPauseScreen() { return false; }
}
