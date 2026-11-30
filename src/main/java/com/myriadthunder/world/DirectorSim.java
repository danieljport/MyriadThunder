package com.myriadthunder.world;

import com.myriadthunder.world.DirectorCore.Context;
import com.myriadthunder.world.DirectorCore.Marker;
import com.myriadthunder.world.DirectorCore.State;

import java.util.ArrayList;
import java.util.List;

/**
 * Plays the Encounter Director headless: a thousand hours each of a wanderer, of someone who never leaves one
 * place, and of someone who farms one place, and checks what the Director promises. No Minecraft is needed:
 *
 *   java -cp build/classes/java/main com.myriadthunder.world.DirectorSim
 *
 * {@link #check()} returns the promises that were broken (none, if all is well), for the core self test to call.
 */
public final class DirectorSim {
	private DirectorSim() {}

	/** What a simulated player does. hop: minutes in one place before moving on (0: never moves). answer: minutes before a marker is answered (0: never). */
	record Player(String name, int hop, int answer, int killsAnHour, boolean roam, double qi) {}

	static final class Result {
		String name;
		double hours;
		int events, carried, longestDry, mostLive, repeats, wars;
		double firstHour, lastHundred;
		List<String> trace = new ArrayList<>();
	}

	static Result play(Player p, long world, long id, int hours, State st, long from) {
		Result r = new Result();
		r.name = p.name; r.hours = hours;
		int dry = 0, cellNo = 0;
		long looks = (long) hours * 72_000 / DirectorCore.EVERY;
		double killDue = 0;
		for (long i = 0; i < looks; i++) {
			long now = from + i * DirectorCore.EVERY;
			if (p.hop > 0) cellNo = (int) ((now - from) / (p.hop * 1200L));
			String cell = cellNo + ",0";
			killDue += p.killsAnHour * DirectorCore.EVERY / 72_000.0;
			while (killDue >= 1) { DirectorCore.kill(st, cell, now, 0, world, id); killDue--; }
			DirectorCore.expire(st, now);
			if (p.answer > 0) {
				List<Marker> gone = new ArrayList<>();
				for (Marker m : st.live) if (now - (m.expires - DirectorCore.LIFE) >= p.answer * 1200L) gone.add(m);
				for (Marker m : gone) DirectorCore.done(st, m.id);
			}
			Context c = new Context(3, 3, false, null, 0, cell, p.qi, false, p.roam, false);
			Marker m = DirectorCore.look(st, c, world, id, now);
			if (m != null && !m.placed) {
				if (st.last.contains(m.kind)) r.repeats++;
				if (m.kind.equals("SECT_WAR")) r.wars++;
				DirectorCore.placed(st, m, now, "overworld", cellNo * DirectorCore.CELL + 10, 64, 10);
				r.events++;
				r.trace.add(m.id + ":" + m.kind + ":" + m.seed);
				if (DirectorCore.carries(m.seed)) { r.carried++; dry = 0; } else { dry++; r.longestDry = Math.max(r.longestDry, dry); }
				if (i < 180) r.firstHour++;
				if (i >= looks - 18_000) r.lastHundred++;
			}
			r.mostLive = Math.max(r.mostLive, st.live.size());
		}
		r.lastHundred /= 100;
		return r;
	}

	/** Every promise that did not hold, in words. Empty when all hold. */
	public static List<String> check() {
		List<String> bad = new ArrayList<>();
		long world = 0x5EEDL;
		Result w = play(new Player("wanderer", 10, 2, 40, false, 0.3), world, 11, 1000, new State(), 0);
		Result roam = play(new Player("roamer", 10, 2, 40, true, 0.3), world, 12, 1000, new State(), 0);
		Result camp = play(new Player("stays put", 0, 2, 0, false, 0.3), world, 13, 1000, new State(), 0);
		Result farm = play(new Player("farms one place", 0, 2, 400, false, 0.3), world, 14, 1000, new State(), 0);
		Result idle = play(new Player("never answers", 10, 0, 0, false, 0.3), world, 15, 1000, new State(), 0);
		double rate = w.events / w.hours;
		if (rate < 2.2 || rate > 3.4) bad.add("a wanderer should meet 2.2 to 3.4 events an hour, met " + rate);
		if (roam.events < w.events * 1.6) bad.add("Roam should nearly double encounters: " + roam.events + " against " + w.events);
		double share = w.carried / (double) w.events;
		if (Math.abs(share - 1 / 6.0) > 0.02) bad.add("about one event in six should carry a method or scroll, was one in " + 1 / share);
		for (Result r : new Result[]{w, roam, camp, farm, idle}) {
			if (r.longestDry > 8) bad.add(r.name + ": " + r.longestDry + " events in a row without a method or scroll (at most 8)");
			if (r.mostLive > DirectorCore.MAX_LIVE) bad.add(r.name + ": " + r.mostLive + " markers at once");
			if (r.repeats > 0) bad.add(r.name + ": a kind came again within two events " + r.repeats + " times");
			if (r.wars > 0) bad.add(r.name + ": a sect war came from the personal table");
		}
		if (camp.events > w.events * 0.25) bad.add("staying in one place should give under a quarter of a wanderer's events: " + camp.events + " against " + w.events);
		if (camp.lastHundred > 0.3) bad.add("someone who never moves should end under 0.3 events an hour, had " + camp.lastHundred);
		if (farm.events > camp.events) bad.add("farming one place should not give more than standing in it: " + farm.events + " against " + camp.events);
		// the same history twice gives the same events: nothing depends on when a look happens to be made
		Result again = play(new Player("wanderer", 10, 2, 40, false, 0.3), world, 11, 1000, new State(), 0);
		if (!again.trace.equals(w.trace)) bad.add("the same play gave different events the second time");
		// logging out with a roll waiting for ground: the same roll is there on return, however long one stays away
		State st = new State();
		Context c = new Context(3, 3, false, null, 0, "0,0", 0.3, false, false, false);
		Marker first = null;
		long t = 0;
		while (first == null) { first = DirectorCore.look(st, c, world, 21, t); t += DirectorCore.EVERY; }
		String was = first.kind + first.seed;
		long spent = st.counter;
		Marker back = DirectorCore.look(st, c, world, 21, t + 500_000);
		if (back == null || !(back.kind + back.seed).equals(was) || st.counter != spent) bad.add("a roll waiting for ground changed while the player was away");
		// and with three markers out, waiting spends nothing
		State full = new State();
		for (int i = 0; i < 3; i++) { Marker m = new Marker(); m.id = "m" + i; m.kind = "CAVE_ABODE"; DirectorCore.placed(full, m, 0, "overworld", 0, 64, 0); }
		for (int i = 0; i < 20; i++) DirectorCore.look(full, c, world, 22, i * DirectorCore.EVERY);
		if (full.counter != 0) bad.add("rolls were spent while the player had three markers out");
		return bad;
	}

	public static void main(String[] args) {
		long world = 0x5EEDL;
		Player[] ps = {new Player("wanderer", 10, 2, 40, false, 0.3), new Player("roamer", 10, 2, 40, true, 0.3), new Player("stays put", 0, 2, 0, false, 0.3),
			new Player("farms one place", 0, 2, 400, false, 0.3), new Player("never answers", 10, 0, 0, false, 0.3)};
		System.out.println("Encounter Director, 1,000 hours each:");
		for (int i = 0; i < ps.length; i++) {
			Result r = play(ps[i], world, 11 + i, 1000, new State(), 0);
			System.out.printf(java.util.Locale.ROOT, "  %-16s %5d events (%.2f an hour; first hour %.0f, last hundred hours %.2f an hour), one in %.2f carries a method or scroll, longest run without %d, most markers at once %d%n",
				r.name, r.events, r.events / r.hours, r.firstHour, r.lastHundred, r.carried == 0 ? 0 : r.events / (double) r.carried, r.longestDry, r.mostLive);
		}
		List<String> bad = check();
		for (String b : bad) System.out.println("  BROKEN: " + b);
		System.out.println(bad.isEmpty() ? "directorsim: 15 promises, all hold" : "directorsim: " + bad.size() + " broken");
		if (!bad.isEmpty()) System.exit(1);
	}
}
