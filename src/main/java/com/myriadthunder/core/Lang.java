package com.myriadthunder.core;

import java.util.Map;
import java.util.TreeMap;

/**
 * Every player-facing string that v6 adds, by lang key, with its British English text. The rules speak English through
 * these (the balance bot and the server's fallback), the client shows the lang file's text when it has the key, and
 * `gradlew langdump` writes the whole table for the lang files. Text uses Minecraft's %s placeholders.
 *
 * A string bound for the client inside the View is encoded with {@link #k}: the client turns it back into the text of
 * the player's own language. Plain strings pass through unchanged.
 */
public final class Lang {
	private Lang() {}

	public static final String NS = "myriadthunder.";
	/** Marks an encoded key in a View string: \u0001key\u0002arg\u0002arg. */
	public static final char MARK = '\u0001', SEP = '\u0002';
	static final Map<String, String> EN = new java.util.concurrent.ConcurrentSkipListMap<>(); // the balance bot defines keys from several threads

	/** Register (or look up) a key with its English text, and return the key. */
	public static String def(String key, String en) {
		String old = EN.putIfAbsent(key, en);
		if (old != null && !old.equals(en)) throw new IllegalStateException("Lang key " + key + " defined twice with different text");
		return key;
	}

	public static String en(String key) { Data.init(); return EN.getOrDefault(key, key); }

	public static boolean has(String key) { Data.init(); return EN.containsKey(key); }

	/** English text of a key with its arguments filled in. */
	public static String t(String key, Object... args) { return fmt(en(key), args); }

	/** Define and fill in one go: the usual way rules code speaks. */
	public static String say(String key, String en, Object... args) { def(key, en); return fmt(en, args); }

	/** Encode a key and its arguments for the client. */
	public static String k(String key, Object... args) {
		StringBuilder sb = new StringBuilder().append(MARK).append(key);
		for (Object a : args) {
			String v = String.valueOf(a);
			// an encoded argument with arguments of its own is bracketed, so its separators stay its own (2.4.13)
			sb.append(SEP);
			if (encoded(v) && v.indexOf(SEP) >= 0) sb.append(OPEN).append(v).append(CLOSE); else sb.append(v);
		}
		return sb.toString();
	}

	/** Brackets around a nested encoded argument. */
	public static final char OPEN = '\u0003', CLOSE = '\u0004';

	/** An encoded string's key and arguments (without its MARK), splitting only at its own separators and unbracketing nested ones. */
	public static String[] parts(String s) {
		java.util.List<String> l = new java.util.ArrayList<>();
		int depth = 0, from = 1;
		for (int i = 1; i <= s.length(); i++) {
			char ch = i < s.length() ? s.charAt(i) : SEP;
			if (ch == OPEN) depth++;
			else if (ch == CLOSE) depth--;
			else if (ch == SEP && depth == 0) {
				String p = s.substring(from, i);
				if (p.length() >= 2 && p.charAt(0) == OPEN && p.charAt(p.length() - 1) == CLOSE) p = p.substring(1, p.length() - 1);
				l.add(p);
				from = i + 1;
			}
		}
		return l.toArray(new String[0]);
	}

	/** Define a key and encode it for the client in one go. */
	public static String dk(String key, String en, Object... args) { def(key, en); return k(key, args); }

	public static boolean encoded(String s) { return s != null && !s.isEmpty() && s.charAt(0) == MARK; }

	/** Decode with English text (the client uses its own lookup instead). */
	public static String plain(String s) {
		if (!encoded(s)) return s;
		String[] parts = parts(s);
		Object[] args = new Object[parts.length - 1];
		for (int i = 1; i < parts.length; i++) args[i - 1] = plain(parts[i]);
		return fmt(en(parts[0]), args);
	}

	/** Minecraft-style formatting: %s and %1$s, nothing else. */
	public static String fmt(String pattern, Object... args) {
		if (args == null || args.length == 0) return pattern.replace("%%", "%");
		StringBuilder sb = new StringBuilder();
		int next = 0;
		for (int i = 0; i < pattern.length(); i++) {
			char ch = pattern.charAt(i);
			if (ch != '%' || i + 1 >= pattern.length()) { sb.append(ch); continue; }
			char n = pattern.charAt(i + 1);
			if (n == '%') { sb.append('%'); i++; continue; }
			if (n == 's') { sb.append(next < args.length ? args[next] : ""); next++; i++; continue; }
			if (Character.isDigit(n)) {
				int j = i + 1, idx = 0;
				while (j < pattern.length() && Character.isDigit(pattern.charAt(j))) idx = idx * 10 + (pattern.charAt(j++) - '0');
				if (j + 1 < pattern.length() && pattern.charAt(j) == '$' && pattern.charAt(j + 1) == 's') {
					sb.append(idx - 1 < args.length && idx >= 1 ? args[idx - 1] : "");
					i = j + 1;
					continue;
				}
			}
			sb.append(ch);
		}
		return sb.toString();
	}

	public static Map<String, String> all() { Data.init(); return java.util.Collections.unmodifiableMap(EN); }

	/** gradlew langdump: writes the v6 keys as a lang json (British English source). */
	public static void main(String[] args) throws Exception {
		Data.init();
		com.google.gson.Gson g = new com.google.gson.GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
		String json = g.toJson(all());
		for (String v : EN.values()) if (v.indexOf('\u2014') >= 0 || v.indexOf('\u2013') >= 0) throw new IllegalStateException("Dash in lang text: " + v);
		if (args.length > 0) java.nio.file.Files.writeString(java.nio.file.Paths.get(args[0]), json, java.nio.charset.StandardCharsets.UTF_8);
		else System.out.println(json);
		System.out.println("lang keys: " + EN.size());
	}
}
