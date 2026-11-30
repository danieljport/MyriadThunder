package com.myriadthunder.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * 2.5.1.11 (F5): a place an effect is drawn at: a fixed point, or a creature followed as it moves (at a height that is a
 * fraction of its own, plus an offset). A creature that has gone stays where it was last seen.
 */
public final class FxPos {
	final int entity;
	final float yFrac;
	double x, y, z;   // the fixed point, or the offset from the followed creature
	private double lx, ly, lz;
	private boolean seen;

	private FxPos(int entity, float yFrac, double x, double y, double z) { this.entity = entity; this.yFrac = yFrac; this.x = x; this.y = y; this.z = z; }

	public static FxPos at(double x, double y, double z) { return new FxPos(-1, 0, x, y, z); }
	public static FxPos at(Vec3 v) { return new FxPos(-1, 0, v.x, v.y, v.z); }
	/** Follow e at yFrac of its height, offset by dx, dy, dz. */
	public static FxPos on(Entity e, float yFrac, double dx, double dy, double dz) {
		FxPos p = new FxPos(e == null ? -1 : e.getId(), yFrac, dx, dy, dz);
		if (e != null) { p.lx = e.getX() + dx; p.ly = e.getY() + e.getBbHeight() * yFrac + dy; p.lz = e.getZ() + dz; p.seen = true; }
		else { p.lx = dx; p.ly = dy; p.lz = dz; }
		return p;
	}

	/** Where it is now; out receives x, y, z. */
	public void resolve(float partial, double[] out) {
		if (entity >= 0) {
			Minecraft mc = Minecraft.getInstance();
			Entity e = mc.level == null ? null : mc.level.getEntity(entity);
			if (e != null && e.isAlive()) {
				Vec3 p = e.getPosition(partial);
				lx = p.x + x; ly = p.y + e.getBbHeight() * yFrac + y; lz = p.z + z; seen = true;
			}
			out[0] = lx; out[1] = ly; out[2] = lz;
			return;
		}
		out[0] = x; out[1] = y; out[2] = z;
	}

	public FxPos copyFixed(float partial) { double[] o = new double[3]; resolve(partial, o); return at(o[0], o[1], o[2]); }
}
