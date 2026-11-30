package com.myriadthunder.world;

/**
 * 2.5.1.6: a family estate's frozen spec, kept on its site (WorldData.Site.estate) from the moment it is sited. The estate's
 * plan reads only its site and this, never the families data, so a later change to the data or the seat table cannot
 * redraw an estate already standing; a later change to how estates are drawn branches on {@link #v}, never on the plan
 * generation. Null on every other site, and Gson leaves a null field out, so no older world's save gains a key.
 */
public final class EstateSpec {
	public int v = 1;                   // the estate drawer's version
	public String seat, house;          // seat id (house or branch) and house id
	public String archetype;            // as drawn (section 2), from EstateSeats, never the data's field at draw time
	public String mark;                 // the branch's seat id when it draws a branch mark, else null
	public String openness;             // "open", "guarded", "closed" (a branch takes its house's)
	public String palette, dye;         // Families.palette(seat) and Banners.of(seat, d.seed), taken at siting
	public String anchor;               // the anchor site's id ("" for a sect anchor), and
	public String anchorSect;           // the sect for a SECT or MT anchor (doorstep, gate to the land), else null
	public int tier, side, ground, gate, sea;   // 5, 4, 3; 140, 90, 56; ground half G; 0 S, 1 W, 2 N, 3 E; lv.getSeaLevel()
	public String headRole;             // "patriarch" or "matriarch"
	public int heirs, stewards, offices, wardens, kin;   // posts each role key needs, in roster order
	public java.util.List<String> titles; // by member id from 0: the office title, "" for none (null when no office holder)
	public int rise;                    // 0 flat, 14 hill, 28 mountain (the siting wish, kept for the audit)
	public boolean water, road;         // the harbour wish; whether a spur is wanted
}
