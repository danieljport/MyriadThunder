package com.myriadthunder.core;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Writes every alchemy recipe and every ingredient of the tables as JSON, for tools/recipe_book.py (the recipe book in Markdown). No Minecraft needed: {@code ./gradlew recipedump}. */
public final class RecipeDump {
	private RecipeDump() {}

	private static String q(String s) { return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""; }

	public static void main(String[] args) throws Exception {
		StringBuilder sb = new StringBuilder("{\n\"grades\": [");
		List<String> gs = new ArrayList<>();
		for (Data.PillGrade g : Data.GRADES) gs.add("{\"name\":" + q(g.name()) + ",\"han\":" + q(g.han()) + ",\"mult\":" + g.m() + "}");
		sb.append(String.join(",", gs)).append("],\n\"regions\": [");
		List<String> rs = new ArrayList<>();
		for (int t = 1; t < Data.REGIONS.length; t++) {
			Data.Region r = Data.REGIONS[t];
			rs.add("{\"tier\":" + t + ",\"name\":" + q(r.name()) + ",\"herbA\":" + q(r.herbA()) + ",\"herbB\":" + q(r.herbB()) + ",\"core\":" + q(r.core()) + ",\"bossCore\":" + q(r.bossCore())
				+ ",\"master\":" + q(r.master().name()) + "}");
		}
		sb.append(String.join(",\n", rs)).append("],\n\"recipes\": [");
		List<String> out = new ArrayList<>();
		for (Data.Recipe r : Data.RECIPES.values()) {
			List<String> ins = new ArrayList<>();
			for (Data.Input in : r.inputs()) ins.add("{\"kind\":" + q(in.kind().name()) + ",\"tier\":" + in.tier() + ",\"count\":" + in.count() + ",\"name\":" + q(Data.ingredientName(in.kind(), in.tier())) + "}");
			out.add("{\"id\":" + q(r.id()) + ",\"kind\":" + q(r.kind().name()) + ",\"tier\":" + r.tier() + ",\"name\":" + q(r.name()) + ",\"attr\":" + (r.attr() == null ? "null" : q(r.attr().label))
				+ ",\"martial\":" + r.martial() + ",\"martialName\":" + (r.martial() > 0 ? q(Data.MARTIAL[r.martial()].name()) : "null") + ",\"seconds\":" + r.time() + ",\"base\":" + r.base()
				+ ",\"desc\":" + q(r.desc()) + ",\"inputs\":[" + String.join(",", ins) + "]}");
		}
		sb.append(String.join(",\n", out)).append("]\n}\n");
		Path p = Path.of(args.length > 0 ? args[0] : "build/recipes.json");
		if (p.getParent() != null) Files.createDirectories(p.getParent());
		Files.writeString(p, sb.toString());
		System.out.println("recipes: " + Data.RECIPES.size() + " -> " + p);
	}
}
