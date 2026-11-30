package com.myriadthunder.core;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * 2.5.1.10: coretest's checks of the 32 px item art. Every item texture is 32 px (the sect robe icons, owned by 2.5.1.9,
 * are the one documented exception), no retired 16 px layer remains, and each graded pill picks a picture for each of
 * the four grades. Reads src/main/resources from the project directory (coretest runs there); skips with a note when it
 * is not there. The file and registry lints are tools/items32_check.py and MT_TEST=items32. One call from {@link SelfTest#main}.
 */
public final class Items32Checks {
	private Items32Checks() {}

	static void check(boolean ok, String what) { SelfTest.check(ok, "items32: " + what); }

	static final List<String> RETIRED = List.of("pill_body", "core_light", "herb_sparkle", "master_core_frame");
	static final List<String> GRADED = List.of("qi_gathering_pill", "breakthrough_pill", "enlightenment_pill", "longevity_pill",
		"harmony_pill", "attribute_pill", "martial_essence_pill", "thunder_ward_pill");

	/** Width and height from a PNG header. */
	static int[] size(Path p) throws IOException {
		try (InputStream in = Files.newInputStream(p); DataInputStream d = new DataInputStream(in)) {
			d.skipNBytes(16);
			return new int[]{d.readInt(), d.readInt()};
		}
	}

	public static void run() {
		Path a = Path.of("src/main/resources/assets/myriadthunder");
		if (!Files.isDirectory(a.resolve("textures/item"))) { System.out.println("items32: resources not found from " + Path.of("").toAbsolutePath() + ", skipped"); return; }
		int n = 0, robes = 0;
		try (Stream<Path> s = Files.list(a.resolve("textures/item"))) {
			for (Path p : s.filter(x -> x.toString().endsWith(".png")).sorted().toList()) {
				String name = p.getFileName().toString().replace(".png", "");
				int[] wh = size(p);
				if (name.startsWith("robe_") && wh[0] == 16) { robes++; continue; }   // 2.5.1.9 ships these at 32
				n++;
				check(wh[0] == 32 && wh[1] == 32, name + " is " + wh[0] + "x" + wh[1]);
				check(!RETIRED.contains(name) && !name.endsWith("_pill_mark") && !name.startsWith("martial_pill_mark"), name + " is a retired layer");
			}
			for (String pill : GRADED) {
				String def = Files.readString(a.resolve("items/" + pill + ".json"));
				check(def.contains("\"myriadthunder:grade\""), pill + " picks its picture by grade");
				for (String g : List.of("low", "mid", "high", "peak")) {
					check(def.contains("myriadthunder:item/" + pill + "_" + g), pill + " has a " + g + " picture");
					check(Files.exists(a.resolve("textures/item/" + pill + "_" + g + ".png")), pill + "_" + g + ".png exists");
				}
			}
		} catch (IOException e) {
			check(false, "reading the item textures: " + e);
		}
		System.out.printf("items32: %d item textures at 32 px, %d robe icons left to 2.5.1.9%n", n, robes);
	}
}
