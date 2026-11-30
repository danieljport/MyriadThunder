package com.myriadthunder.world;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.core.Roster;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What Myriad Thunder remembers about one world: where the sects, cities, camps and families stand, who lives in
 * them, which parts have been built, and the formations players have laid. Kept as one JSON file in the world's
 * data folder (myriadthunder_world.json), so a world carries it wherever it goes.
 */
public final class WorldData {
	public int v = 1;
	public long seed;
	public boolean roadside;                     // 2.4.34: the hermitages and inheritance graves have been sited (Hermitage)
	public boolean placed;                       // the sects, cities and camps have been sited
	public int seatsV;                           // 2.5.1.1: the sects' market towns sited and the named houses given their town seats (0: an older world)
	public List<Site> sites = new ArrayList<>();
	public List<Long> formations = new ArrayList<>();
	public List<Formations.Array> arrays = new ArrayList<>();   // 2.4.25: player-built formation cores (Formations)
	public List<int[]> roads;                    // 2.4.26: the great roads' bends {x0, z0, x1, z1, ...} (Roads); null until found, and in old worlds
	public List<Long> roadDone = new ArrayList<>();   // 2.4.26: chunks whose road has been laid
	public Double agesFrom;                      // 2.5.1.8: the world year the family trees' ages were true (TreeAges); set on the first load of 2.5.1.8
	public List<int[]> trails;                   // 2.5.1.7: the estate trails' bends (Trails); written only in a seatsV 4 world with a trail laid, null in every older world (D-R4, D-G3: no initialiser)
	public List<Long> veinChunks = new ArrayList<>(); // chunks whose vein stone has been set
	public List<Long> villages = new ArrayList<>();   // village starts already looked at for families
	public Map<String, DirectorCore.State> director = new java.util.HashMap<>();   // what the Encounter Director remembers, by player id
	public Map<String, Integer> warWins = new java.util.HashMap<>();             // border wars won, by "winner>loser" (2.4.16)
	public Map<String, Long> warLast = new java.util.HashMap<>();                // by pair ("a|b"): the day of its last truce, for the fading of warWins
	public Map<String, Long> siegeDay = new java.util.HashMap<>();               // by pair at siege: the clock day of its last raid on the gate
	public java.util.Set<Long> lootFilled = new java.util.HashSet<>();           // 2.4.20: sect chests stocked on their first opening (never again)
	public Map<String, List<Integer>> boardTaken = new java.util.HashMap<>();    // 2.4.17: the board's postings taken, by "<sect>@<clock day>"
	public Map<String, Long> warDay = new java.util.HashMap<>();                 // by pair at war ("a|b"): the clock day of its last skirmish (2.4.14b)
	public Map<String, long[]> skirmish = new java.util.HashMap<>();              // by feud ("a|b"): {skirmishes so far, when the next falls due}
	public List<DirectorCore.Marker> wars = new ArrayList<>();                    // skirmishes under way

	/** One place the mod builds: a sect, a camp, a city, the capital or a family compound. */
	public static final class Site {
		public String id, kind, sect, name;
		public int x, y, z;                  // its heart, and ground level
		public int x0, z0, x1, z1;           // its footprint
		public int grade = -1;               // the qi vein under it (-1: none)
		public String phase;                 // the vein's element
		public boolean body;                 // a tempering ground instead of a qi vein
		public long seed;
		public int size;                     // a city's size, or how many families a village has
		public List<Roster.Member> roster = new ArrayList<>();
		public List<Zone> zones = new ArrayList<>();
		public boolean dockDone;             // 2.4.21: the dock was looked for once (plan generation 10)
		public int[] dock;                   // its middle (x, y, z), null where there is none
		public List<String> netCut;          // 2.4.24: the spirit arrays (zone names) whose core or crystals were last seen gone, null for none
		public double siphon;                // 2.4.24: the share of the sect's network drawn off by a siphon (a storyline hook), 0 for none
		public List<Long> built = new ArrayList<>();
		public List<String> deceased = new ArrayList<>();
		public List<Stock> vault = new ArrayList<>();
		public boolean homes;                // the roster has been given its posts
		public boolean sealBroken;
		public double sealAt;                // world year the seal was last reinforced
		public String family;                // a family's surname
		public int families;                 // how many cultivator families a town holds
		public List<String> seats;           // 2.5.1.1: a town's family zones in order: the named seat (house or branch id) of each, "" for a procedural family; null in older towns
		public List<String> looks;           // 2.5.1.1: each zone's compound "<palette sect>:<dye>", fixed when the seats were given, so later data never redraws a town
		public String near;                  // 2.5.1.1: the sect whose market town this is (null for none)
		public String house, branch;         // 2.5.1.1: a named family: its house id, and its branch id when it is a branch (null for a procedural family)
		public int tier;                     // 2.5.1.1: a named family's tier (6 imperial to 2 hearth; 0 procedural)
		public EstateSpec estate;   // 2.5.1.6: a family estate's frozen spec (null for every other site)
		public String leaderPlayer;          // a player holds the leader's seat (their id)
		public boolean vaultMade;
		public String parent;                // a family inside a town: the town's id (the town's plan draws its compound)
		public double leaderSince;           // the world year its leader took the seat
		public double anger;                 // how far the place has turned on trespassers (fades)
		public int planV;                    // which generation of plan it was sited for (0: Myriad Thunder 2.0.0)
		public int landsV;                   // 2.4.47: the generation of those lands (0 or 1: 2.4.46's, the fire and water sects'; 2: every sect's)
		public long lands;                   // 2.4.46: a fire or water sect at the heart of its lands: the world's lands seed (0: an ordinary site; see SectCourts)
		public short[] relief;               // the land surveyed when the site was chosen: heights over its level, every BlueprintSect.STEP blocks (plots only)
		public int reliefN;                  // how many heights to a side
		public List<Long> begun = new ArrayList<>();   // chunks whose rim was eased by a job that did not finish
		public List<Long> sealing = new ArrayList<>(); // built chunks that still hold a bulkhead against an unbuilt neighbour
		public int story;                    // 2.4.38: the sect's story ended: 0 not yet, 1 in the light, 2 kept dark
		public int staffed;                  // which round of extra people the site has been given (SectStaff.ROUND)
		public int goodsWeek = -1;           // the vault's goods shelf: the week it was last stocked, and what is left of each line
		public int[] goods;
		public com.myriadthunder.core.Resources.Ledger res;   // 2.4.15: what the sect has produced and holds, and its vein's health
		transient LongOpenHashSet builtSet, begunSet, sealingSet;

		public boolean isBuilt(long chunk) {
			if (builtSet == null) builtSet = new LongOpenHashSet(built);
			return builtSet.contains(chunk);
		}
		public void markBuilt(long chunk) {
			if (builtSet == null) builtSet = new LongOpenHashSet(built);
			if (builtSet.add(chunk)) built.add(chunk);
		}
		public boolean isBegun(long chunk) {
			if (begunSet == null) begunSet = new LongOpenHashSet(begun);
			return begunSet.contains(chunk);
		}
		public void markBegun(long chunk, boolean on) {
			if (begunSet == null) begunSet = new LongOpenHashSet(begun);
			if (on ? begunSet.add(chunk) : begunSet.remove(chunk)) { if (on) begun.add(chunk); else begun.remove((Long) chunk); }
		}
		public boolean isSealing(long chunk) {
			if (sealingSet == null) sealingSet = new LongOpenHashSet(sealing);
			return sealingSet.contains(chunk);
		}
		public void markSealing(long chunk, boolean on) {
			if (sealingSet == null) sealingSet = new LongOpenHashSet(sealing);
			if (on ? sealingSet.add(chunk) : sealingSet.remove(chunk)) { if (on) sealing.add(chunk); else sealing.remove((Long) chunk); }
		}
		public boolean covers(int bx, int bz) { return bx >= x0 && bx <= x1 && bz >= z0 && bz <= z1; }
		public double dist(double px, double pz) { return Math.sqrt((px - x) * (px - x) + (pz - z) * (pz - z)); }
		public Zone zone(String name) { for (Zone zn : zones) if (zn.name.equals(name)) return zn; return null; }
		public Zone zoneAt(int bx, int by, int bz) {
			Zone best = null;
			for (Zone zn : zones) if (zn.inside(bx, by, bz) && (best == null || zn.volume() < best.volume())) best = zn;
			return best;
		}
		public Roster.Member member(int id) { return id >= 0 && id < roster.size() ? roster.get(id) : null; }
	}

	/** A named part of a site: a courtyard, a hall, the vault. minRank: the sect rank that may enter. qi: density it adds. */
	public static final class Zone {
		public String name, label;
		public int x0, y0, z0, x1, y1, z1;
		public int minRank = -1;
		public double qi, body;
		public boolean inside(int x, int y, int z) { return x >= x0 && x <= x1 && z >= z0 && z <= z1 && y >= y0 && y <= y1; }
		public long volume() { return (long) (x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1); }
		public int cx() { return (x0 + x1) / 2; }
		public int cz() { return (z0 + z1) / 2; }
	}

	/** Something a vault or a shop holds. */
	/**
	 * A player's claim on a bed in a sect (2.4.10): one owner to a bed, kept with the world. key: the home posts it was
	 * taken from (outer, inner, core), index: which post; (bx, by, bz) the bed's head; serial: the token that names it.
	 */
	public static final class Claim {
		public String owner, site, key;
		public int index, bx, by, bz, rank, serial;
		public boolean respawnSet;
		public int told = -1;                // the rank the player was last told to exchange their token at
		public List<int[]> box = new ArrayList<>(); // the room or house it holds, as boxes x0 y0 z0 x1 y1 z1 (2.4.11)
		public Claim() {}
	}

	public List<Claim> claims = new ArrayList<>();
	public Map<String, List<String>> disciples = new java.util.HashMap<>();   // personal disciples by master ("<sect>#<id>"), as player ids (2.4.13)
	public Map<String, Double> relations = new java.util.HashMap<>();          // standing between sects ("a|b"), only where it differs from the start (2.4.14)
	public List<com.myriadthunder.core.Relations.War> sectWars = new ArrayList<>();   // declared wars (2.4.14)
	public Map<String, String> spies = new java.util.HashMap<>();              // today's spy in a sect site: "<their sect>#<roster id>" (2.4.14)
	public Map<String, Long> truces = new java.util.HashMap<>();               // the day of each sect's last truce (2.4.14)
	public long relDay = -1;                                                    // the last day the relations were run
	public long tourneyDay = -1;                                                // the last grand tournament's day (2.4.14)
	public int claimSerial;

	public static final class Stock {
		public String kind;   // weapon, crystal, pill, canon
		public String id;
		public int a, b, count;
		public double price;
		public Stock() {}
		public Stock(String kind, String id, int a, int b, int count, double price) { this.kind = kind; this.id = id; this.a = a; this.b = b; this.count = count; this.price = price; }
	}

	/* ------------------------------------------------------------------ loading and saving */

	static final Gson GSON = new GsonBuilder().create();
	static final LevelResource FILE = new LevelResource("data/myriadthunder_world.json");
	private static WorldData INSTANCE;
	private static MinecraftServer OWNER;
	transient boolean dirty;
	transient boolean unreadable;   // 2.5.1.8 (review H2): the file could not be read and had no good copy; never saved over
	transient LongOpenHashSet veinSet, villageSet;
	transient Map<Long, List<Site>> byChunk;

	public static WorldData get(MinecraftServer server) {
		if (INSTANCE != null && OWNER == server) return INSTANCE;
		WorldData d = null;
		Path f = server.getWorldPath(FILE);
		boolean had = Files.exists(f);
		d = read(f);
		if (d == null && had) {
			// 2.5.1.8 (review H2): an unreadable or empty file is never sited over. Fall back to the last good copy; failing
			// that, set the file aside and mark the world sited, so nothing is built over what stands, and save nothing.
			Path bak = f.resolveSibling(f.getFileName() + ".bak");
			d = Files.exists(bak) ? read(bak) : null;
			try { Files.move(f, f.resolveSibling(f.getFileName() + ".corrupt-" + System.currentTimeMillis())); }
			catch (Exception e) { MyriadThunder.LOGGER.error("Could not set {} aside", f, e); }
			if (d != null) { MyriadThunder.LOGGER.error("{} could not be read; the last good copy {} is used", f, bak); d.dirty = true; }
			else {
				MyriadThunder.LOGGER.error("{} could not be read and there is no good copy; it is set aside and no sect is sited again", f);
				d = new WorldData();
				d.placed = true; d.roadside = true; d.unreadable = true;
			}
		}
		if (d == null) d = new WorldData();
		d.seed = server.overworld().getSeed();
		if (d.agesFrom == null) { d.agesFrom = year(server); d.dirty = true; }   // 2.5.1.8: the trees age from here on
		d.veinSet = new LongOpenHashSet(d.veinChunks);
		d.villageSet = new LongOpenHashSet(d.villages);
		INSTANCE = d;
		OWNER = server;
		return d;
	}

	/** The file's data, or null when it is missing, empty or does not parse. */
	private static WorldData read(Path f) {
		try {
			if (!Files.exists(f)) return null;
			WorldData d = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), WorldData.class);
			if (d == null) MyriadThunder.LOGGER.error("{} is empty", f);
			return d;
		} catch (Exception e) {
			MyriadThunder.LOGGER.error("Could not read {}", f, e);
			return null;
		}
	}

	public static WorldData peek() { return INSTANCE; }

	public void touch() { dirty = true; }

	public static void save(MinecraftServer server, boolean force) {
		WorldData d = INSTANCE;
		if (d == null || OWNER != server || d.unreadable || (!d.dirty && !force)) return;
		try {
			Path f = server.getWorldPath(FILE);
			Files.createDirectories(f.getParent());
			Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
			// 2.5.1.8 (review H2): the new text reaches the disk before it replaces the old, and the old stays as .bak
			try (java.nio.channels.FileChannel ch = java.nio.channels.FileChannel.open(tmp, java.nio.file.StandardOpenOption.CREATE,
					java.nio.file.StandardOpenOption.TRUNCATE_EXISTING, java.nio.file.StandardOpenOption.WRITE)) {
				java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(GSON.toJson(d).getBytes(StandardCharsets.UTF_8));
				while (b.hasRemaining()) ch.write(b);
				ch.force(true);
			}
			if (Files.exists(f) && Files.size(f) > 0) Files.copy(f, f.resolveSibling(f.getFileName() + ".bak"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			d.dirty = false;
		} catch (Exception e) {
			MyriadThunder.LOGGER.error("Could not save the world's sects and cities", e);
		}
	}

	public static void unload(MinecraftServer server) {
		save(server, true);
		if (OWNER == server) { INSTANCE = null; OWNER = null; }
	}

	/* ------------------------------------------------------------------ finding sites */

	public Site site(String id) {
		for (Site s : sites) if (s.id.equals(id)) return s;
		return null;
	}

	public Site sectSite(String sect) {
		for (Site s : sites) if (s.kind.equals("sect") && s.sect.equals(sect)) return s;
		return null;
	}

	public void add(Site s) {
		sites.add(s);
		byChunk = null;
		dirty = true;
	}

	/** A site's footprint has changed: forget which chunks each site touches. */
	public void moved() {
		byChunk = null;
		dirty = true;
	}

	/** The sites whose footprint touches a chunk. */
	public List<Site> at(int cx, int cz) {
		if (byChunk == null) {
			byChunk = new HashMap<>();
			for (Site s : sites)
				for (int x = s.x0 >> 4; x <= s.x1 >> 4; x++) for (int z = s.z0 >> 4; z <= s.z1 >> 4; z++)
					byChunk.computeIfAbsent(ChunkPos.pack(x, z), k -> new ArrayList<>(1)).add(s);
		}
		List<Site> l = byChunk.get(ChunkPos.pack(cx, cz));
		return l == null ? List.of() : l;
	}

	/** The site whose footprint holds this block, if any (the smallest, so a family inside a city wins). */
	public Site siteAt(int bx, int bz) {
		Site best = null;
		for (Site s : at(bx >> 4, bz >> 4)) if (s.covers(bx, bz) && (best == null || area(s) < area(best))) best = s;
		return best;
	}

	static long area(Site s) { return (long) (s.x1 - s.x0) * (s.z1 - s.z0); }

	public Site nearest(String kind, double x, double z) {
		Site best = null;
		for (Site s : sites) if (s.kind.equals(kind) && (best == null || s.dist(x, z) < best.dist(x, z))) best = s;
		return best;
	}

	/** World years: the same clock a cultivator ages by (two years to the hour). */
	public static double year(MinecraftServer server) {
		return server.overworld().getGameTime() / 36000.0;
	}

	/** 2.5.1.8: world years since the family trees' ages were true (TreeAges.shown). */
	public double treeYears(MinecraftServer server) { return agesFrom == null ? 0 : Math.max(0, year(server) - agesFrom); }

	/** "about 1,240 blocks to the north-east" */
	public static String direction(double fromX, double fromZ, double toX, double toZ) {
		double dx = toX - fromX, dz = toZ - fromZ, d = Math.sqrt(dx * dx + dz * dz);
		if (d < 40) return "right here";
		String[] names = {"east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east"};
		int i = (int) Math.round(Math.atan2(dz, dx) / (Math.PI / 4));
		String n = names[((i % 8) + 8) % 8];
		long r = d < 300 ? Math.round(d / 10) * 10 : Math.round(d / 50) * 50;
		return "about " + String.format("%,d", r) + " blocks to the " + n;
	}
}
