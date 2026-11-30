package com.myriadthunder.core;

/** 2.4.26: the text of the great bath (a pool with a herb infuser on its rim). */
public final class BathText {
	private BathText() {}

	public static final String P = Lang.NS + "bath.";

	static void init() {
		Lang.def(P + "begin", "Begin your cultivation first (press K).");
		Lang.def(P + "no_pool", "The infuser needs a pool of still water beside it, from %s to %s blocks of water, at its own level or a block below.");
		Lang.def(P + "steeped", "The great bath steeps: body training x%s for %s min of soaking. Keep still in the pool.");
		Lang.def(P + "state", "A great bath of %s blocks: x%s, %s min of soaking left. Keep still in the pool to train.");
		Lang.def(P + "plain", "A great bath of %s blocks. The water is plain: steep spirit herbs in the infuser.");
	}
}
