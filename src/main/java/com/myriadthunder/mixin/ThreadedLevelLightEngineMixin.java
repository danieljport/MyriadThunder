package com.myriadthunder.mixin;

import com.myriadthunder.world.Blueprint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets the world builder hand the light engine a whole slice of changed blocks at once.
 *
 * The game queues one task, and wakes one worker thread, for every block whose light changes. Laying a chunk of
 * a sect changes thousands, and that waking was two fifths of the cost of building. While a batch is open the
 * positions are only noted; when it closes they go to the light thread as a single task that checks each of
 * them, exactly as the game would have, one after another.
 *
 * This mixin is optional (its config is not required). If another mod replaces the light engine and it cannot
 * be applied, or only half of it takes, {@link Blueprint.LightBatch} is simply not there or reports that it
 * does not work, and blocks are lit one at a time as before.
 */
@Mixin(ThreadedLevelLightEngine.class)
abstract class ThreadedLevelLightEngineMixin extends LevelLightEngine implements Blueprint.LightBatch {
	@Unique private long[] myriadthunder$buf = new long[1024];
	@Unique private int myriadthunder$n;
	@Unique private boolean myriadthunder$open;
	@Unique private long[] myriadthunder$flush;
	@Unique private int myriadthunder$flushN;
	/** The thread whose single task is being handed over (2.4.8: two threads closing batches, or a thread lighting one block, took each other's list and its length). */
	@Unique private Thread myriadthunder$owner;

	private ThreadedLevelLightEngineMixin(LightChunkGetter getter, boolean block, boolean sky) { super(getter, block, sky); }

	@Inject(method = "checkBlock", at = @At("HEAD"), cancellable = true, require = 0)
	private void myriadthunder$note(BlockPos pos, CallbackInfo ci) {
		if (!myriadthunder$open) return;
		synchronized (this) {
			if (!myriadthunder$open) return;
			if (myriadthunder$n == myriadthunder$buf.length) myriadthunder$buf = java.util.Arrays.copyOf(myriadthunder$buf, myriadthunder$n * 2);
			myriadthunder$buf[myriadthunder$n++] = pos.asLong();
		}
		ci.cancel();
	}

	@ModifyArg(method = "checkBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ThreadedLevelLightEngine;addTask(IILnet/minecraft/server/level/ThreadedLevelLightEngine$TaskType;Ljava/lang/Runnable;)V"), index = 3, require = 0)
	private Runnable myriadthunder$carry(Runnable one) {
		long[] ps;
		int n;
		synchronized (this) {
			if (myriadthunder$owner != Thread.currentThread() || myriadthunder$flush == null) return one;
			ps = myriadthunder$flush;
			n = myriadthunder$flushN;
			myriadthunder$flush = null;
		}
		return () -> {
			BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
			for (int i = 0; i < n; i++) super.checkBlock(p.set(ps[i]));
		};
	}

	@Override
	public void myriadthunder$begin() { myriadthunder$open = true; }

	@Override
	public synchronized int myriadthunder$noted() { return myriadthunder$n; }

	@Override
	public synchronized boolean myriadthunder$end() {
		myriadthunder$open = false;
		int n = myriadthunder$n;
		if (n == 0) return true;
		myriadthunder$n = 0;
		long[] ps = java.util.Arrays.copyOf(myriadthunder$buf, n);
		myriadthunder$flush = ps;
		myriadthunder$flushN = n;
		myriadthunder$owner = Thread.currentThread();
		((ThreadedLevelLightEngine) (Object) this).checkBlock(BlockPos.of(ps[0]));
		myriadthunder$owner = null;
		if (myriadthunder$flush == null) return true;
		// the single task was not taken up (the engine is not the one this was written for): light them one by one
		myriadthunder$flush = null;
		for (int i = 1; i < n; i++) ((ThreadedLevelLightEngine) (Object) this).checkBlock(BlockPos.of(ps[i]));
		return false;
	}
}
