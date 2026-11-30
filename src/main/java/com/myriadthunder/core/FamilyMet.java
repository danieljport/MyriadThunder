package com.myriadthunder.core;

import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * 2.5.1.7: who you have met of the family trees: Cultivator.met, house to URL-safe base64 (no padding) of a bitset by person
 * number (bit n of byte n / 8 for pid "house:n"; trailing zero bytes are dropped). c.met stays null until the first meeting,
 * is never normalised and is copied through rebirth by WP-0's null-preserving line (D-G3, D-T5). The house is the pid's own
 * prefix (FamilyTrees.houseOf), so a bit never moves when a person lives in another house's seat. Pure: no world access.
 *
 * OWNER: WP-K (release design w517/design.md, section 3.5 item 2, D-T5).
 */
public final class FamilyMet {
	private FamilyMet() {}

	static final Base64.Encoder ENC = Base64.getUrlEncoder().withoutPadding();
	static final Base64.Decoder DEC = Base64.getUrlDecoder();

	/** Records a meeting (creates c.met lazily); true when it is new. A pid the trees do not hold is ignored. */
	public static boolean meet(Cultivator c, String pid) {
		if (c == null || pid == null || FamilyTrees.person(pid) == null) return false;
		String house = FamilyTrees.houseOf(pid);
		int n = FamilyTrees.index(pid);
		if (house == null || n < 0) return false;
		byte[] b = decode(c.met == null ? null : c.met.get(house));
		if (n / 8 < b.length && (b[n / 8] & (1 << (n % 8))) != 0) return false;
		if (n / 8 >= b.length) b = java.util.Arrays.copyOf(b, n / 8 + 1);
		b[n / 8] |= (byte) (1 << (n % 8));
		if (c.met == null) c.met = new LinkedHashMap<>();
		c.met.put(house, encode(b));
		return true;
	}

	public static boolean met(Cultivator c, String pid) {
		if (c == null || c.met == null || pid == null) return false;
		int n = FamilyTrees.index(pid);
		String house = FamilyTrees.houseOf(pid);
		if (n < 0 || house == null) return false;
		String s = c.met.get(house);
		if (s == null) return false;
		byte[] b = decode(s);
		return n / 8 < b.length && (b[n / 8] & (1 << (n % 8))) != 0;
	}

	/** How many people of the house (by pid prefix) you have met. */
	public static int count(Cultivator c, String house) {
		if (c == null || c.met == null || house == null) return 0;
		int k = 0;
		for (byte x : decode(c.met.get(house))) k += Integer.bitCount(x & 0xFF);
		return k;
	}

	/** The house's saved bits as they stand (the cache key of the client's tree), or null when nobody of it is met. */
	public static String bits(Cultivator c, String house) { return c == null || c.met == null || house == null ? null : c.met.get(house); }

	/** Every bit of every house: the coretest view bound (SelfTest.codex) calls it on a full Codex. */
	public static void fillAll(Cultivator c) { for (FamilyTrees.Person p : FamilyTrees.people()) meet(c, p.i()); }

	static byte[] decode(String s) {
		if (s == null || s.isEmpty()) return new byte[0];
		try { return DEC.decode(s); } catch (IllegalArgumentException e) { return new byte[0]; }   // a damaged entry reads as nobody met
	}

	static String encode(byte[] b) {
		int n = b.length;
		while (n > 0 && b[n - 1] == 0) n--;
		return ENC.encodeToString(n == b.length ? b : java.util.Arrays.copyOf(b, n));
	}

	/** Run from coretest: set, test, count, the base64 round trip, null on a fresh cultivator, null kept by rebirth, a copy when set. */
	public static void selfTest(BiConsumer<Boolean, String> check) {
		Cultivator c = new Cultivator();
		check.accept(c.met == null, "FamilyMet: a fresh cultivator has no met (null, so an old save gains no key)");
		check.accept(!met(c, "murong:6") && count(c, "murong") == 0 && bits(c, "murong") == null, "FamilyMet: nobody is met at first, and asking creates nothing");
		check.accept(c.met == null, "FamilyMet: reading met leaves c.met null");
		check.accept(!meet(c, "nobody:3") && !meet(c, "murong:99999") && !meet(c, null) && c.met == null, "FamilyMet: a pid the trees do not hold is not met and creates nothing");
		check.accept(meet(c, "murong:6") && c.met != null && met(c, "murong:6") && !met(c, "murong:7"), "FamilyMet: a meeting sets its bit only");
		check.accept(!meet(c, "murong:6") && count(c, "murong") == 1, "FamilyMet: meeting twice is not new");
		check.accept(meet(c, "murong:7") && meet(c, "murong:16") && meet(c, "xuan:9") && count(c, "murong") == 3 && count(c, "xuan") == 1, "FamilyMet: counts by house");
		String s = c.met.get("murong");
		check.accept(s != null && s.matches("[A-Za-z0-9_-]+"), "FamilyMet: the bits are URL-safe base64 without padding (" + s + ")");
		byte[] raw = decode(s);
		check.accept(raw.length == 3 && (raw[0] & 0xC0) == 0xC0 && (raw[2] & 0x01) == 0x01, "FamilyMet: bit n of byte n / 8 (murong:6, 7 and 16)");
		check.accept(encode(decode(s)).equals(s) && encode(new byte[]{1, 0, 0}).equals(encode(new byte[]{1})), "FamilyMet: the encoding round-trips and drops trailing zero bytes");
		check.accept(decode("not base64 !").length == 0 && decode(null).length == 0, "FamilyMet: a damaged entry reads as nobody met");
		Cultivator back = Saves.fromJson(Saves.toJson(c));
		check.accept(back.met != null && back.met.equals(c.met) && met(back, "murong:16"), "FamilyMet: met is saved");
		Cultivator fresh = Saves.fromJson(Saves.toJson(new Cultivator()));
		check.accept(fresh.met == null && !Saves.toJson(new Cultivator()).contains("\"met\""), "FamilyMet: a cultivator who met nobody saves no met key");
		Cultivator born = Rules.rebirth(new Cultivator(), new java.util.Random(3));
		check.accept(born.met == null, "FamilyMet: a rebirth keeps met null when it was null");
		Cultivator again = Rules.rebirth(c, new java.util.Random(4));
		check.accept(again.met != null && again.met.equals(c.met) && again.met != c.met, "FamilyMet: a rebirth copies met when set (a copy, not the same map)");
		meet(again, "murong:8");
		check.accept(!met(c, "murong:8"), "FamilyMet: the copy is its own");
		// a full set, for the 40 kB view bound
		Cultivator full = new Cultivator();
		fillAll(full);
		int people = FamilyTrees.people().size(), all = 0;
		for (String h : full.met.keySet()) all += count(full, h);
		int bytes = Saves.toJson(full).length() - Saves.toJson(new Cultivator()).length();
		check.accept(all == people, "FamilyMet: fillAll meets all " + people + " people (" + all + ")");
		check.accept(bytes < 1200, "FamilyMet: everyone met adds " + bytes + " bytes to the cultivator (under 1,200)");
		boolean each = true;
		for (FamilyTrees.Person p : FamilyTrees.people()) if (!met(full, p.i())) { each = false; break; }
		check.accept(each, "FamilyMet: after fillAll every pid reads as met");
		System.out.println("  met: everyone of the trees met (" + all + " people, " + full.met.size() + " houses) adds " + bytes + " bytes to the cultivator");
	}
}
