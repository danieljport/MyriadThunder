package com.myriadthunder.world;

import com.myriadthunder.ModContent;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.util.EventResult;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.LevelData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Residence tokens (2.4.10): a sect gives each of its own a bed of their rank, names it on a token, and wakes them
 * there after a death. Daniel's rule: different tokens can never assign the same bed. So the claims live in the
 * world's data, one owner to a bed and one bed to an owner; a token only points at a claim (owner and serial), and a
 * copy of a token claims nothing.
 */
public final class Residence {
	private Residence() {}

	static final String P = Lang.NS;
	/** The home posts a claim can be taken from, by rank: outer bunks, inner rooms, core courtyards. */
	static final String[] KEYS = {"outer", "inner", "core"};
	/** How far from its post a bed may stand (a post is the spot three blocks in front of its bed). */
	static final int BED_REACH = 4;
	/** The tag a token carries in its custom data until Sonnet's own item and component take over. */
	static final String TAG = "mt_residence";

	/* ------------------------------------------------------------------ the claims, indexed */

	private static WorldData indexed;
	private static final Map<Long, WorldData.Claim> BY_BED = new HashMap<>();
	private static final Map<String, WorldData.Claim> BY_OWNER = new HashMap<>();
	/** Players already told this session that the registrar has a token for them. */
	private static final Set<UUID> HINTED = new HashSet<>();

	/** Index the world's claims (again, when the world changed). A bed or an owner named twice keeps its older claim. */
	static void index(WorldData d) {
		if (indexed == d) return;
		indexed = d;
		BY_BED.clear(); BY_OWNER.clear();
		if (d.claims == null) d.claims = new ArrayList<>();
		d.claims.sort(Comparator.comparingInt(c -> c.serial));
		for (java.util.Iterator<WorldData.Claim> it = d.claims.iterator(); it.hasNext(); ) {
			WorldData.Claim c = it.next();
			long bed = BlockPos.asLong(c.bx, c.by, c.bz);
			if (BY_BED.containsKey(bed) || BY_OWNER.containsKey(c.owner)) {
				MyriadThunder.LOGGER.warn("Residence claim {} on {} {} {} for {} dropped: the bed or its owner is already claimed", c.serial, c.bx, c.by, c.bz, c.owner);
				it.remove(); d.touch();
				continue;
			}
			BY_BED.put(bed, c); BY_OWNER.put(c.owner, c);
		}
	}

	public static WorldData.Claim of(WorldData d, UUID owner) { index(d); return BY_OWNER.get(owner.toString()); }

	static WorldData.Claim at(WorldData d, BlockPos bedHead) { index(d); return BY_BED.get(bedHead.asLong()); }

	/** Does any player hold a bed in this site? (A site with claims is never moved by Sites.catchUp.) */
	public static boolean claimed(WorldData d, WorldData.Site s) {
		if (d.claims == null) return false;
		for (WorldData.Claim c : d.claims) if (c.site.equals(s.id)) return true;
		return false;
	}

	public static void clear() { indexed = null; BY_BED.clear(); BY_OWNER.clear(); HINTED.clear(); BEDS.clear(); }

	/* ------------------------------------------------------------------ beds of a plan */

	/** A home post and its bed: the post's index, the post, and the bed's head (null if the plan has none by it). */
	public record Bed(int index, int[] post, BlockPos head) {}

	private static final Map<String, Map<String, List<Bed>>> BEDS = new HashMap<>();
	private static final Map<String, Blueprint> BEDS_OF = new HashMap<>();

	/** The beds of a site's home posts, by key, from its plan (null if the plan is not at hand yet). */
	public static Map<String, List<Bed>> beds(WorldData.Site s) {
		Blueprint b = Sites.planSoon(s);
		if (b == null) return null;
		if (BEDS_OF.get(s.id) == b) return BEDS.get(s.id);
		Map<String, List<Bed>> out = beds(b);
		BEDS.put(s.id, out); BEDS_OF.put(s.id, b);
		return out;
	}

	/** Each home post's bed: the nearest bed head within four blocks of it in the plan. */
	public static Map<String, List<Bed>> beds(Blueprint b) {
		Map<String, List<Bed>> out = new HashMap<>();
		for (String key : KEYS) {
			List<int[]> posts = b.posts.get(key);
			List<Bed> list = new ArrayList<>();
			if (posts != null) for (int i = 0; i < posts.size(); i++) {
				int[] q = posts.get(i);
				BlockPos best = null;
				int bd = Integer.MAX_VALUE;
				for (int dy = -1; dy <= 1; dy++) for (int dx = -BED_REACH; dx <= BED_REACH; dx++) for (int dz = -BED_REACH; dz <= BED_REACH; dz++) {
					BlockState st = b.get(q[0] + dx - b.ox, q[1] + dy - b.oy, q[2] + dz - b.oz);
					if (!head(st)) continue;
					int dd = dx * dx + dy * dy + dz * dz;
					if (dd < bd) { bd = dd; best = new BlockPos(q[0] + dx, q[1] + dy, q[2] + dz); }
				}
				// a post by a door (a core courtyard's): the nearest bed in the smallest zone that holds the post
				if (best == null) {
					WorldData.Zone zn = null;
					for (WorldData.Zone z : b.zones) if (z.inside(q[0], Math.max(z.y0, Math.min(z.y1, q[1])), q[2]) && (zn == null || z.volume() < zn.volume())) zn = z;
					if (zn != null && zn.volume() <= 8000) for (int y = zn.y0; y <= zn.y1; y++) for (int x = zn.x0; x <= zn.x1; x++) for (int z = zn.z0; z <= zn.z1; z++) {
						if (!head(b.get(x - b.ox, y - b.oy, z - b.oz))) continue;
						int dd = (x - q[0]) * (x - q[0]) + (y - q[1]) * (y - q[1]) + (z - q[2]) * (z - q[2]);
						if (dd < bd) { bd = dd; best = new BlockPos(x, y, z); }
					}
				}
				list.add(new Bed(i, q, best));
			}
			out.put(key, list);
		}
		return out;
	}

	static boolean head(BlockState st) {
		return st != null && st.getBlock() instanceof BedBlock && st.hasProperty(BlockStateProperties.BED_PART) && st.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD;
	}

	/** The audit's check of a plan: home posts with no bed by them, and beds named by two posts. */
	public static String check(Blueprint b) {
		Map<String, List<Bed>> beds = beds(b);
		StringBuilder sb = new StringBuilder();
		Set<Long> seen = new HashSet<>();
		int none = 0, twice = 0;
		for (String key : KEYS) {
			int n = 0, free = 0;
			for (Bed bed : beds.get(key)) {
				n++;
				if (bed.head == null) { none++; continue; }
				if (!seen.add(bed.head.asLong())) twice++;
				free++;
			}
			sb.append(key).append(" ").append(free).append("/").append(n).append(" ");
		}
		int rooms = 0, open = 0, overlap = 0; long vol = 0;
		List<int[]> boxes = new ArrayList<>();
		for (Bed bed : beds.get("inner")) {
			if (bed.head == null) continue;
			int[] x = room(b, "inner", bed.head).get(0);
			rooms++; vol += (long) (x[3] - x[0] + 1) * (x[4] - x[1] + 1) * (x[5] - x[2] + 1);
			if (lastOpen) open++;
			boxes.add(x);
		}
		int houses = 0;
		for (Bed bed : beds.get("core")) if (bed.head != null) { List<int[]> h = room(b, "core", bed.head); if (!h.isEmpty()) { houses++; boxes.add(h.get(0)); } }
		for (int i = 0; i < boxes.size(); i++) for (int j = i + 1; j < boxes.size(); j++) {
			int[] a = boxes.get(i), c = boxes.get(j);
			if (a[0] <= c[3] && c[0] <= a[3] && a[1] <= c[4] && c[1] <= a[4] && a[2] <= c[5] && c[2] <= a[5]) overlap++;
		}
		sb.append("beds; inner rooms ").append(rooms).append(" (mean ").append(rooms == 0 ? 0 : vol / rooms).append(" cells, ").append(open).append(" in an open dormitory), core houses ").append(houses)
			.append(", rooms or houses that overlap ").append(overlap).append(" (must be 0)");
		return sb.append("; posts with no bed ").append(none).append(", beds named twice ").append(twice).append(" (must be 0)").toString();
	}

	/** The home key of a rank: outer and inner disciples their own, core disciples and everyone above a core courtyard. */
	static String keyOf(int rank) { return rank <= Data.RANK_OUTER ? "outer" : rank == Data.RANK_INNER ? "inner" : "core"; }

	/** How many of the roster's people stand at a post by night (the roster shares outer bunks: Sites.assign wraps). */
	static int npcs(WorldData.Site s, int[] post) {
		int n = 0;
		for (Roster.Member m : s.roster) if (!m.dead && m.hz == post[2] && m.hy == post[1] && (m.hx == post[0] || m.hx == post[0] + 1)) n++;
		return n;
	}

	/** A free bed of a key: one no player holds, with the fewest of the roster by it, then the lowest index. */
	public static Bed pick(WorldData d, WorldData.Site s, Map<String, List<Bed>> beds, String key) {
		index(d);
		Bed best = null;
		int bn = Integer.MAX_VALUE;
		for (Bed b : beds.getOrDefault(key, List.of())) {
			if (b.head == null || BY_BED.containsKey(b.head.asLong())) continue;
			int n = npcs(s, b.post);
			if (n < bn) { bn = n; best = b; }
		}
		return best;
	}

	/* ------------------------------------------------------------------ claiming and letting go */

	static WorldData.Claim claim(WorldData d, ServerPlayer p, WorldData.Site s, String key, Bed bed, int rank) { return claimFor(d, p.getUUID().toString(), s, key, bed, rank); }

	/** Claim a bed for an owner; null if the bed or the owner is already claimed (Daniel's rule, checked here once more). */
	public static WorldData.Claim claimFor(WorldData d, String owner, WorldData.Site s, String key, Bed bed, int rank) {
		index(d);
		if (BY_BED.containsKey(bed.head.asLong()) || BY_OWNER.containsKey(owner)) return null;
		WorldData.Claim c = new WorldData.Claim();
		c.owner = owner; c.site = s.id; c.key = key; c.index = bed.index;
		c.bx = bed.head.getX(); c.by = bed.head.getY(); c.bz = bed.head.getZ();
		c.rank = rank; c.serial = ++d.claimSerial; c.told = rank;
		Blueprint b = Sites.planSoon(s);
		if (b != null) c.box = room(b, key, bed.head);
		d.claims.add(c);
		BY_BED.put(bed.head.asLong(), c); BY_OWNER.put(c.owner, c);
		d.touch();
		return c;
	}

	/**
	 * The room or house a claim holds, where its owner may build (2.4.11): a core courtyard's zone, all floors; an
	 * inner room found by walking the plan's open cells from the bed until walls, doors and windows stop the walk. An
	 * outer bunk holds no room.
	 */
	/** Whether the last inner room walked was open to its hall (for the audit). */
	static boolean lastOpen;

	static List<int[]> room(Blueprint b, String key, BlockPos bed) {
		List<int[]> out = new ArrayList<>();
		if (key.equals("core")) {
			for (WorldData.Zone z : b.zones) if (z.name.startsWith("coreyard") && z.inside(bed.getX(), bed.getY(), bed.getZ())) { out.add(new int[]{z.x0, z.y0, z.z0, z.x1, z.y1, z.z1}); return out; }
			return out;
		}
		if (!key.equals("inner")) return out;
		int max = 600, r = 10;
		java.util.ArrayDeque<BlockPos> q = new java.util.ArrayDeque<>();
		Set<Long> seen = new HashSet<>();
		q.add(bed); seen.add(bed.asLong());
		int x0 = bed.getX(), y0 = bed.getY(), z0 = bed.getZ(), x1 = x0, y1 = y0, z1 = z0;
		boolean leak = false;
		while (!q.isEmpty()) {
			BlockPos c = q.poll();
			x0 = Math.min(x0, c.getX()); y0 = Math.min(y0, c.getY()); z0 = Math.min(z0, c.getZ());
			x1 = Math.max(x1, c.getX()); y1 = Math.max(y1, c.getY()); z1 = Math.max(z1, c.getZ());
			for (Direction d : Direction.values()) {
				BlockPos n = c.relative(d);
				if (Math.abs(n.getX() - bed.getX()) > r || Math.abs(n.getZ() - bed.getZ()) > r || n.getY() < bed.getY() - 1 || n.getY() > bed.getY() + 4) { if (open(b, n)) leak = true; continue; }
				if (!seen.add(n.asLong()) || !open(b, n)) continue;
				if (seen.size() > max) { leak = true; break; }
				q.add(n);
			}
			if (leak) break;
		}
		lastOpen = leak;
		if (!leak) { out.add(new int[]{x0, y0, z0, x1, y1, z1}); return out; }
		// a shared dormitory with no walls between the beds (as every inner dormitory is today): the bed and one block
		// round it, so that two beds three apart never share a cell
		BlockState st = b.get(bed.getX() - b.ox, bed.getY() - b.oy, bed.getZ() - b.oz);
		BlockPos foot = st != null && st.hasProperty(BedBlock.FACING) ? bed.relative(st.getValue(BedBlock.FACING).getOpposite()) : bed;
		out.add(new int[]{Math.min(bed.getX(), foot.getX()) - 1, bed.getY(), Math.min(bed.getZ(), foot.getZ()) - 1, Math.max(bed.getX(), foot.getX()) + 1, bed.getY() + 2, Math.max(bed.getZ(), foot.getZ()) + 1});
		return out;
	}

	/** A cell a person could stand or reach in: nothing planned, air, or furniture. */
	static boolean open(Blueprint b, BlockPos p) {
		BlockState st = b.get(p.getX() - b.ox, p.getY() - b.oy, p.getZ() - b.oz);
		return st == null || st.isAir() || st.getBlock() instanceof BedBlock || !st.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO) && !(st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock)
			&& !(st.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock) && !(st.getBlock() instanceof net.minecraft.world.level.block.FenceBlock) && !(st.getBlock() instanceof net.minecraft.world.level.block.WallBlock)
			&& !(st.getBlock() instanceof net.minecraft.world.level.block.SlabBlock) && !(st.getBlock() instanceof net.minecraft.world.level.block.StairBlock);
	}

	/** Let a claim go: the bed is free again, the owner's tokens are withdrawn, and a respawn point on that bed is cleared. */
	static void release(WorldData d, WorldData.Claim c, ServerPlayer owner) {
		index(d);
		d.claims.remove(c);
		BY_BED.remove(BlockPos.asLong(c.bx, c.by, c.bz), c);
		BY_OWNER.remove(c.owner, c);
		d.touch();
		if (owner != null) {
			ServerPlayer.RespawnConfig rc = owner.getRespawnConfig();
			if (rc != null && rc.respawnData().pos().equals(new BlockPos(c.bx, c.by, c.bz))) owner.setRespawnPosition(null, false);
			sweepTokens(owner, null);
		}
	}

	/** Is the claim for a lower home than the owner's rank now asks? (Elders and above keep their core courtyard.) */
	static boolean stale(WorldData.Claim c, Cultivator cc) { return !keyOf(cc.rank).equals(c.key); }

	/* ------------------------------------------------------------------ the token */

	static String label(String key) { return Lang.k(P + "registrar.label." + key); }

	/** The token of a claim: Sonnet's residence_token item, its needle on the bed. */
	static ItemStack token(WorldData.Site s, WorldData.Claim c) {
		return ModContent.residenceToken(s.sect, Math.min(2, c.rank), Lang.k(P + "registrar.label." + c.key), Level.OVERWORLD,
			new BlockPos(c.bx, c.by, c.bz), java.util.UUID.fromString(c.owner), c.serial);
	}

	/** The claim a token names: {owner, serial}, or null for anything that is not a token. */
	public static String[] tokenOf(ItemStack st) {
		ModContent.ResidenceClaim rc = st.get(ModContent.RESIDENCE_CLAIM);
		return rc == null ? null : new String[]{rc.owner().toString(), String.valueOf(rc.serial())};
	}

	public static boolean live(ItemStack st, WorldData.Claim c) {
		String[] k = tokenOf(st);
		return k != null && c != null && k[0].equals(c.owner) && k[1].equals(String.valueOf(c.serial));
	}

	/** Take every token of this owner out of the bag (keep: the claim whose token stays), and withdraw any token that names no live claim. */
	static void sweepTokens(ServerPlayer p, WorldData.Claim keep) {
		String me = p.getUUID().toString();
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack st = p.getInventory().getItem(i);
			String[] k = tokenOf(st);
			if (k == null) continue;
			if (keep != null && live(st, keep)) continue;
			if (k[0].equals(me)) { st.setCount(0); continue; }
			// someone else's: it no longer points anywhere if that claim is gone
			WorldData d = WorldData.peek();
			WorldData.Claim c = d == null ? null : BY_OWNER.get(k[0]);
			if ((c == null || !k[1].equals(String.valueOf(c.serial))) && st.has(DataComponents.LODESTONE_TRACKER)) p.getInventory().setItem(i, ModContent.withdrawn(st));
		}
	}

	/* ------------------------------------------------------------------ respawn */

	/** Wake at the bed after a death, once the bed stands in the world (a forced point: a missing bed still lets them stand there). */
	static boolean wake(ServerPlayer p, WorldData.Claim c) {
		ServerLevel lv = p.level().getServer().overworld();
		BlockPos bed = new BlockPos(c.bx, c.by, c.bz);
		if (lv.getChunkSource().getChunkNow(c.bx >> 4, c.bz >> 4) == null || !head(lv.getBlockState(bed))) return false;
		Direction f = lv.getBlockState(bed).getValue(BedBlock.FACING);
		p.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(Level.OVERWORLD, bed, f.getOpposite().toYRot(), 0f), true), false);
		return true;
	}

	/* ------------------------------------------------------------------ the registrar */

	/** The registrar's talk: a member is given a token, exchanges it after a promotion, or asks for a new one. */
	static void talk(ServerPlayer p, Cultivator c, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		if (!s.sect.equals(c.sect)) { t.say(Lang.dk(P + "registrar.visitor", "\"I keep the residence tokens of the sect's own disciples. Join, and come back.\"")); return; }
		t.say(Lang.dk(P + "registrar.greet", "\"Every disciple sleeps somewhere. The token says where, and the sect wakes you there if you fall.\""));
		offer(p, c, s, t);
		if ("bagua".equals(c.sect)) sides(c, t);
	}

	/**
	 * 2.5.1.9 (Daniel 2026-11-29 18:23Z): an Eight Trigrams Hall disciple picks the yang robe (white) or the yin robe (black) at
	 * the registrar, whatever their sex; the robe of the other side is taken back and the chosen one given. Flavour only.
	 */
	static void sides(Cultivator c, SectLife.Talk t) {
		t.say(Lang.dk(P + "registrar.sides", "\"The Hall teaches that neither is higher. You may change your robe, not your path.\""));
		for (String side : new String[]{"yang", "yin"}) {
			if (side.equals(c.robeSide)) continue;
			String label = side.equals("yang") ? Lang.dk(P + "registrar.side.yang", "Wear the yang robe") : Lang.dk(P + "registrar.side.yin", "Wear the yin robe");
			String tip = side.equals("yang")
				? Lang.dk(P + "registrar.side.yang.tip", "White. The bright, outward and rising. Worn by those who walk in the open: warmth, motion, the daylight half of the taiji.")
				: Lang.dk(P + "registrar.side.yin.tip", "Black. The still, inward and deep. Worn by those who keep close: patience, shadow, the night half of the taiji.");
			t.opt(label, tip, true, q -> {
				Cultivator cq = com.myriadthunder.ServerLogic.get(q);
				if (!"bagua".equals(cq.sect)) return;
				cq.robeSide = side;
				uniform(q, cq, true, true);
				SectLife.note(q, Lang.k(P + "registrar.title"), side.equals("yang") ? Lang.dk(P + "registrar.side.yang.given", "\"The white robe. Walk in the open, then.\"")
					: Lang.dk(P + "registrar.side.yin.given", "\"The black robe. Keep close, then.\""));
			});
		}
	}

	/** The token's options, for whoever keeps them: the registrar, the mission steward where there is no token hall, or a sect office in a town. */
	public static void offer(ServerPlayer p, Cultivator c, WorldData.Site s, SectLife.Talk t) {
		WorldData d = SectLife.data(p);
		WorldData.Claim cl = of(d, p.getUUID());
		if (cl != null && !cl.site.equals(s.id)) {
			t.say(Lang.dk(P + "registrar.elsewhere", "\"The ledger still shows you in another sect's beds. That will be put right.\""));
			return;
		}
		if (cl == null) t.opt(Lang.dk(P + "registrar.receive", "Receive my residence token"), null, true, q -> issue(q, s, false));
		else if (stale(cl, c)) t.opt(Lang.dk(P + "registrar.exchange", "Exchange my token"), Lang.dk(P + "registrar.exchange.tip", "Your rank has risen: a new bed, a new token, and your old bed freed."), true, q -> issue(q, s, true));
		else {
			t.opt(Lang.dk(P + "registrar.again", "Ask for a new token"), Lang.dk(P + "registrar.again.tip", "The old one, wherever it is, stops pointing."), true, q -> reissue(q, s));
			t.opt(Lang.dk(P + "registrar.way", "Show me the way to my bed"), null, true, q -> SectGuide.lead(q, s, "dorm"));
		}
	}

	/** Give a member the bed of their rank and its token (exchange: let the old bed go once the new one is found). */
	public static void issue(ServerPlayer p, WorldData.Site s, boolean exchange) {
		WorldData d = SectLife.data(p);
		Cultivator c = ServerLogic.get(p);
		String who = Lang.k(P + "registrar.title");
		if (!s.sect.equals(c.sect)) return;
		WorldData.Claim old = of(d, p.getUUID());
		if (exchange ? old == null || !stale(old, c) : old != null) return;
		Map<String, List<Bed>> beds = beds(s);
		if (beds == null) { SectLife.note(p, who, Lang.dk(P + "registrar.fetching", "\"The ledger is being fetched. Ask again in a moment.\"")); return; }
		String key = keyOf(c.rank);
		Bed bed = pick(d, s, beds, key);
		if (bed == null) {
			SectLife.note(p, who, exchange ? Lang.dk(P + "registrar.full.keep", "\"Every bed of your rank is held. Keep your token; ask me again later.\"")
				: Lang.dk(P + "registrar.full", "\"Every bed of your rank is held. Ask me again later.\""));
			return;
		}
		if (old != null) release(d, old, p);
		WorldData.Claim cl = claim(d, p, s, key, bed, c.rank);
		if (cl == null) return;
		ServerLogic.give(p, token(s, cl));
		Journal.first(p, c);   // 2.4.18: the first token comes with a Wanderer's Journal
		uniform(p, c, true, true);
		boolean woke = wake(p, cl);
		cl.respawnSet = woke;
		String dir = WorldData.direction(p.getX(), p.getZ(), cl.bx, cl.bz);
		SectLife.note(p, who, Lang.dk(P + "registrar.given", "\"Here is your token: %s. Its needle turns to your bed, which lies %s.\"", label(key), dir),
			woke ? Lang.dk(P + "registrar.respawn", "If you fall, you will wake there.") : Lang.dk(P + "registrar.respawn.later", "Once the building stands, you will wake there if you fall."));
	}

	/** A new token for the same bed: the old one, wherever it is, stops pointing. */
	public static void reissue(ServerPlayer p, WorldData.Site s) {
		WorldData d = SectLife.data(p);
		WorldData.Claim cl = of(d, p.getUUID());
		if (cl == null || !cl.site.equals(s.id)) return;
		cl.serial = ++d.claimSerial;
		d.touch();
		sweepTokens(p, null);
		ServerLogic.give(p, token(s, cl));
		uniform(p, ServerLogic.get(p), true, false);
		if (!cl.respawnSet) cl.respawnSet = wake(p, cl);
		SectLife.note(p, Lang.k(P + "registrar.title"), Lang.dk(P + "registrar.reissued", "\"A new token. The old one is struck from the ledger.\""));
	}

	/* ------------------------------------------------------------------ the sweep, every five seconds */

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 100 != 47) return;
		WorldData d = WorldData.peek();
		if (d == null || !d.placed) return;
		index(d);
		for (ServerPlayer p : ServerLogic.players(server)) sweep(p, d);
	}

	/** One player: let go a claim on a sect they are no longer of, wake them at their bed once it stands, and say when to see the registrar. */
	public static void sweep(ServerPlayer p, WorldData d) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created) return;
		WorldData.Claim cl = BY_OWNER.get(p.getUUID().toString());
		if (cl != null) {
			WorldData.Site s = d.site(cl.site);
			if (s == null || c.sect == null || !c.sect.equals(s.sect)) {
				release(d, cl, p);
				uniform(p, c, false, false);
				ServerLogic.say(p, Lang.dk(P + "registrar.released", "Your residence token is struck from the ledger: you no longer belong to that sect."));
				return;
			}
			if (!cl.respawnSet && wake(p, cl)) {
				cl.respawnSet = true; d.touch();
				ServerLogic.say(p, Lang.dk(P + "registrar.woken", "Your bed in the sect stands now. If you fall, you will wake there."));
			}
			if (stale(cl, c) && cl.told != c.rank) {
				cl.told = c.rank; d.touch();
				ServerLogic.say(p, Lang.dk(P + "registrar.visit", "Your new rank comes with a new bed. Visit the token hall to exchange your residence token."));
			}
		} else if (c.sect != null && HINTED.add(p.getUUID()) && Sites.homeOf(d, c.sect) != null) {
			ServerLogic.say(p, Lang.dk(P + "registrar.hint", "The registrar in your sect's token hall has a residence token for you: a bed of your own."));
		}
		sweepTokens(p, cl);
		if (c.sect == null) uniform(p, c, false, false);
	}

	/* ------------------------------------------------------------------ the uniform (2.4.11) */

	/** The robe a cultivator of this rank wears: outer 0, inner 1, core and above 2. */
	static int robeRank(int rank) { return Math.max(0, Math.min(2, rank)); }

	/**
	 * Take back every robe that is not this cultivator's (another sect's, or none at all once they have left); with
	 * rankToo also robes of another rank (the exchange at the token hall). With give, hand over the right robe if they
	 * hold none. Worn robes count: the chest slot is part of the inventory.
	 */
	static void uniform(ServerPlayer p, Cultivator c, boolean give, boolean rankToo) {
		boolean has = false;
		int want = robeRank(c.rank);
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (!ModContent.isRobe(st)) continue;
			boolean mine = c.sect != null && c.sect.equals(ModContent.robeSect(st))
				&& (c.robeSide == null || ModContent.robeSide(st) == null || c.robeSide.equals(ModContent.robeSide(st)));   // 2.5.1.9: the side chosen
			if (mine && (!rankToo || ModContent.robeRank(st) == want)) { if (ModContent.robeRank(st) == want) has = true; continue; }
			p.getInventory().setItem(i, ItemStack.EMPTY);
		}
		if (give && !has && c.sect != null) ServerLogic.give(p, ModContent.robe(c.sect, want, c.robeSide));
	}

	/* ------------------------------------------------------------------ hooks */

	/** Is the bed whose head is here held by another player? (Creative players may use any bed.) */
	static boolean othersBed(Player p, BlockPos head) {
		if (!(p instanceof ServerPlayer) || p.isCreative()) return false;
		WorldData d = WorldData.peek();
		if (d == null || d.claims == null || d.claims.isEmpty()) return false;
		WorldData.Claim c = at(d, head);
		return c != null && !c.owner.equals(p.getUUID().toString());
	}

	public static void init() {
		// nobody sleeps in a bed another player holds (so vanilla cannot move their respawn point onto it either)
		EntitySleepEvents.ALLOW_BED.register((entity, pos, state, vanilla) -> {
			// 2.5.1.7 (D-C6): a Charter Court's beds are its Pillar's disciples' alone (first, before the claims' early return)
			if (entity instanceof ServerPlayer cp) { String no = CharterCourts.refusal(cp, pos, true); if (no != null) { SectLife.bar(cp, no, ChatFormatting.GOLD); return EventResult.DENY; } }
			if (!(entity instanceof ServerPlayer p) || p.isCreative()) return EventResult.PASS;
			WorldData d = WorldData.peek();
			if (d == null || d.claims == null || d.claims.isEmpty()) return EventResult.PASS;
			BlockPos head = pos;
			if (state.getBlock() instanceof BedBlock && state.getValue(BlockStateProperties.BED_PART) == BedPart.FOOT) head = pos.relative(state.getValue(BedBlock.FACING));
			if (!othersBed(p, head)) return EventResult.PASS;
			SectLife.bar(p, Lang.plain(Lang.dk(P + "registrar.notyours", "This is another disciple's bed.")), ChatFormatting.GOLD);
			return EventResult.DENY;
		});
		// ALLOW_BED is not asked before the game sets the respawn point (Fable, handoff 14): these two are
		EntitySleepEvents.ALLOW_SETTING_SPAWN.register((player, pos) -> CharterCourts.refusal(player, pos, true) == null && !othersBed(player, pos) && !StoryArts.rootless(player));   // 2.4.42: Rootless Wind; 2.5.1.7: the courts' beds (the real gate, D-C6)
		EntitySleepEvents.ALLOW_SLEEPING.register((player, pos) -> {
			{ String no = CharterCourts.refusal(player, pos, true); if (no != null) { if (player instanceof ServerPlayer p) SectLife.bar(p, no, ChatFormatting.GOLD); return Player.BedSleepingProblem.OTHER_PROBLEM; } }   // 2.5.1.7 (D-C6)
			if (StoryArts.rootless(player)) {
				if (player instanceof ServerPlayer p) SectLife.bar(p, Lang.plain(Lang.k(Lang.NS + "story.art.wind.nobed")), ChatFormatting.WHITE);
				return Player.BedSleepingProblem.OTHER_PROBLEM;
			}
			if (!othersBed(player, pos)) return null;
			if (player instanceof ServerPlayer p) SectLife.bar(p, Lang.plain(Lang.dk(P + "registrar.notyours", "This is another disciple's bed.")), ChatFormatting.GOLD);
			return Player.BedSleepingProblem.OTHER_PROBLEM;
		});
		// 2.5.1.7 (D-C6): a Charter Court's chests (and barrels) are its Pillar's disciples' alone
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || level.dimension() != Level.OVERWORLD || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			BlockPos pos = hit.getBlockPos();
			if (!(level.getBlockEntity(pos) instanceof net.minecraft.world.Container)) return InteractionResult.PASS;
			String no = CharterCourts.refusal(p, pos, false);
			if (no == null) return InteractionResult.PASS;
			SectLife.bar(p, no, ChatFormatting.GOLD);
			return InteractionResult.FAIL;
		});
		// using a token: where the bed is, the way lit when in the sect, and the respawn point set back to it
		UseItemCallback.EVENT.register((player, level, hand) -> {
			ItemStack st = player.getItemInHand(hand);
			if (tokenOf(st) == null) return InteractionResult.PASS;
			if (level.isClientSide() || !(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
			use(p, st);
			return InteractionResult.SUCCESS;
		});
	}

	static void use(ServerPlayer p, ItemStack st) {
		WorldData d = SectLife.data(p);
		WorldData.Claim cl = of(d, p.getUUID());
		if (!live(st, cl)) { ServerLogic.say(p, Lang.dk(P + "registrar.dead", "This token is struck from the ledger. It points nowhere.")); return; }
		WorldData.Site s = d.site(cl.site);
		if (s == null) return;
		if (p.isShiftKeyDown()) { SectGuide.tokenMenu(p, s); return; }   // 2.4.18: the guide's places, anywhere
		if (wake(p, cl)) cl.respawnSet = true;
		if (p.getX() >= s.x0 && p.getX() <= s.x1 && p.getZ() >= s.z0 && p.getZ() <= s.z1) { SectGuide.lead(p, s, "dorm"); return; }
		ServerLogic.say(p, Lang.dk(P + "registrar.far", "Your bed in the %s lies %s.", s.name, WorldData.direction(p.getX(), p.getZ(), cl.bx, cl.bz)));
	}
}
