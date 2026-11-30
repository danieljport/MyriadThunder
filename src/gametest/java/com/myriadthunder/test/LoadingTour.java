package com.myriadthunder.test;

import com.myriadthunder.client.loading.LoadingArt;
import com.myriadthunder.client.loading.ThunderBackdrop;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.chat.Component;

/**
 * The loading animation in a real client (MT_TEST=loading): the title screen and a menu behind the scene, the world
 * loading screen at fixed moments (fade from black, the first strike, calm, a later strike), a message screen, a
 * resource reload, then a real world created and left, so the game's own path through the screens is walked once.
 */
final class LoadingTour {
	private LoadingTour() {}

	static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

	static void run(ClientGameTestContext ctx) {
		String size = System.getenv("MT_LOADING_WINDOW");   // such as 1920x1080 (the display must be at least that large)
		if (size != null && size.matches("\\d+x\\d+")) {
			int w = Integer.parseInt(size.substring(0, size.indexOf('x'))), h = Integer.parseInt(size.substring(size.indexOf('x') + 1));
			ctx.runOnClient(mc -> mc.getWindow().setWindowed(w, h));
		}
		ctx.waitTicks(40);
		// the pictures decode on their own thread: give them time on a slow machine
		for (int i = 0; i < 600 && !"ready".equals(LoadingArt.stateName()); i++) ctx.waitTicks(2);
		check("ready".equals(LoadingArt.stateName()), "the loading art is ready (state " + LoadingArt.stateName() + ")");
		check(ctx.computeOnClient(mc -> mc.gui.screen() instanceof TitleScreen), "the test starts on the title screen");
		int plain0 = ThunderBackdrop.plainFrames;
		ThunderBackdrop.freeze = 3.4f;
		ctx.waitTicks(10);
		check(ThunderBackdrop.plainFrames > plain0, "the title screen draws the scene");
		ctx.takeScreenshot("loading-01-title-screen");

		ctx.setScreen(() -> new OptionsScreen(new TitleScreen(), net.minecraft.client.Minecraft.getInstance().options));
		ctx.waitTicks(10);
		ctx.takeScreenshot("loading-02-options-menu");

		// the world loading screen, frozen at chosen moments
		int full0 = ThunderBackdrop.fullFrames;
		LevelLoadTracker tracker = new LevelLoadTracker();
		ctx.setScreen(() -> new LevelLoadingScreen(tracker, LevelLoadingScreen.Reason.OTHER));
		float[] times = {0.45f, 1.21f, 1.6f, 3.4f, 8.3f, 14.0f};
		String[] names = {"03-fade-in", "04-first-strike", "05-after-strike", "06-calm", "07-later", "08-late"};
		for (int i = 0; i < times.length; i++) {
			ThunderBackdrop.freeze = times[i];
			ctx.waitTicks(6);
			ctx.takeScreenshot("loading-" + names[i]);
		}
		check(ThunderBackdrop.fullFrames > full0, "the world loading screen draws the animation");

		// a portal's loading screen is left to the game
		int full1 = ThunderBackdrop.fullFrames;
		ctx.setScreen(() -> new LevelLoadingScreen(tracker, LevelLoadingScreen.Reason.NETHER_PORTAL));
		ctx.waitTicks(6);
		check(ThunderBackdrop.fullFrames == full1, "a portal's loading screen stays the game's own");

		ThunderBackdrop.freeze = 5.6f;
		ctx.setScreen(() -> new GenericMessageScreen(Component.literal("Saving world")));
		ctx.waitTicks(6);
		ctx.takeScreenshot("loading-09-message-screen");

		// a resource reload: the overlay over the title screen
		ThunderBackdrop.freeze = -1f;
		ctx.setScreen(TitleScreen::new);
		ctx.waitTicks(40);
		int full2 = ThunderBackdrop.fullFrames;
		ctx.runOnClient(mc -> mc.reloadResourcePacks());
		ctx.waitTicks(4);
		ctx.takeScreenshot("loading-10-reload-overlay");
		for (int i = 0; i < 1200 && ctx.computeOnClient(mc -> mc.gui.overlay() != null); i++) ctx.waitTicks(2);
		check(ctx.computeOnClient(mc -> mc.gui.overlay() == null), "the reload overlay removes itself");
		check(ThunderBackdrop.fullFrames > full2, "the reload overlay draws the animation");
		check("ready".equals(LoadingArt.stateName()), "the art survives a resource reload");
		ctx.waitTicks(10);
		ctx.takeScreenshot("loading-11-title-after-reload");

		// a real world: the game's own way through the loading screens, in and out
		int full3 = ThunderBackdrop.fullFrames;
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			ctx.waitTicks(40);
			check(ThunderBackdrop.fullFrames > full3, "creating a world showed the animation");
			ctx.takeScreenshot("loading-12-in-world");
		}
		ctx.waitTicks(20);
		check("ready".equals(LoadingArt.stateName()), "the art is still ready at the end");
		ctx.takeScreenshot("loading-13-title-at-end");
	}
}
