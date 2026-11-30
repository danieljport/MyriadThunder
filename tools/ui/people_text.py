#!/usr/bin/env python3
"""2.5.1.7 (WP-K): the words of the family trees.

  python3 tools/ui/people_text.py            check every input, then write the three outputs below
  python3 tools/ui/people_text.py --check    check only (exit 1 on any problem)

Inputs (all in the tree):
  src/main/resources/myriadthunder_family_trees.json    the packed trees (pids, the living, titles' slugs, families)
  tools/derive/families-trees/trees.json                the r1 trees (the English of each title slug)
  tools/derive/families-trees/descriptions.json         person paragraphs ("people") and family paragraphs ("lines")
  tools/ui/people_lines.json                            Haiku's talk lines, {pid: line}, for the 2,077 living
  handoff/haiku-2517-retouch.json                       Haiku's re-touches for people r1 moved: "people", "lines", "talk"
                                                        are applied over descriptions and people_lines
  handoff/haiku-2517-rolebank.json                      the per-world role bank (myriadthunder.person.anon.line.<role>.<k>)
  handoff/haiku-2517-codex-s4.json                      the 44 houses' Codex s4 lines

Outputs:
  tools/v6/lang_extra/99-people-keys.json   (client only, design D-T1) myriadthunder.person.<house>.<n>.desc for every person,
                                            .line for every living person, the role bank, myriadthunder.tree.<id>.text for
                                            branches and the nameless examples
  src/main/java/com/myriadthunder/core/TitleText.java   (Lang.def, D-T3) the 74 title slugs, title.fmt and the four old
                                            family role lines word for word
  tools/ui/codex_text.json                  the families category, myriadthunder.codex.family.<house>.s3 and .s4, and the
                                            words of the tree page; then tools/ui/codex_text.py writes CodexText.java

The validator (D-T2, WP-X item A): every key names a pid or family that exists; talk lines only for the living, at most 140
characters; no em or en dash anywhere; no lone % (a literal % is doubled; the role bank's %1$s, %2$s, %3$s are allowed);
British spellings (a word list of American forms is refused); every placed or living pid has a line and a paragraph.
"""
import json, os, re, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "..", ".."))
PACK = os.path.join(ROOT, "src", "main", "resources", "myriadthunder_family_trees.json")
TREES = os.path.join(ROOT, "tools", "derive", "families-trees", "trees.json")
DESCS = os.path.join(ROOT, "tools", "derive", "families-trees", "descriptions.json")
LINES = os.path.join(HERE, "people_lines.json")
RETOUCH = os.path.join(ROOT, "handoff", "haiku-2517-retouch.json")
ROLEBANK = os.path.join(ROOT, "handoff", "haiku-2517-rolebank.json")
CODEX_S4 = os.path.join(ROOT, "handoff", "haiku-2517-codex-s4.json")
OUT_LANG = os.path.join(ROOT, "tools", "v6", "lang_extra", "99-people-keys.json")
OUT_TITLES = os.path.join(ROOT, "src", "main", "java", "com", "myriadthunder", "core", "TitleText.java")
CODEX_JSON = os.path.join(HERE, "codex_text.json")
CODEX_PY = os.path.join(HERE, "codex_text.py")

NS = "myriadthunder."
LINE_MAX = 140          # † D-T2: a talk line, one or two sentences (TalkScreen cannot scroll)
PARA_MAX = 700          # a person's paragraph (the longest today is 630)
FAMILY_MAX = 800        # a family's paragraph (the longest today is 799)
S4_MAX = 220            # a house's Codex s4 line
ROLES = ("head", "partner", "heir", "elder", "young", "child")
BANK = 8                # lines per role (D-T2: 6 roles x 8)

# The four old hard-coded family role lines (SectLife.familyTalk before 2.5.1.7), moved by WP-0 word for word: old worlds
# read the same text. Never edit these.
SAY = [
    ("heir", '"I will lead this family one day. Until then I train."'),
    ("steward", '"If you have business with the %1$s family, take it to the %2$s."'),
    ("kin", '"The %1$s family has kept this house for generations."'),
    ("murderer", '"Murderer. The %1$s family will remember."'),
]

# The words of the Codex tree page (client, read through V6Client.t; keys under myriadthunder.codex.tree.)
TREE_UI = {
    "tree.head": "The family tree",
    "tree.hint": "Click a person to read about them. People you have not met are shown as ?.",
    "tree.gen": "Generation",
    "tree.unknown": "?",
    "tree.unmet": "Not yet met",
    "tree.alive": "%1$s, %2$s",
    "tree.dead": "Died, %s",
    "tree.past": "Past head",
    "tree.head.now": "Head",
    "tree.father": "Father: %s",
    "tree.mother": "Mother: %s",
    "tree.partners": "Partner: %s",
    "tree.children": "Children: %s",
    "tree.looks": "In appearance",
    "tree.branch": "Branch: %s",
    "tree.none": "You have met nobody of this family yet.",
    "tree.close": "Close",
    "tree.count": "%1$s of %2$s met at the seat",
}

# American forms refused anywhere (whole words, any case). British: colour, honour, centre, grey, defence, travelled...
AMERICAN = """
color colors colored coloring colorful honor honors honored honorable favor favors favored favorite favorites labor labors
labored neighbor neighbors neighborhood harbor harbors humor humored rumor rumors rumored armor armored vapor odor valor
vigor savior center centers centered theater theaters meter meters liter liters fiber fibers gray grays grayer graying
defense defenses offense offenses traveler travelers traveled traveling canceled canceling jewelry plow plows plowed mold
molds molded skeptic skeptical catalog catalogs dialog program programs pajamas mustache cozy analyze analyzed paralyze
paralyzed realize realized realizes realizing recognize recognized recognizes organize organized organizes apologize
apologized criticize criticized memorize memorized emphasize emphasized specialize specialized sympathize sympathized
civilization civilized gaol aluminum mom moms behavior behaviors endeavor endeavors splendor clamor parlor ardor rigor
practiced practicing fulfill fulfills enroll enrolls instill willful counselor counselors marvelous jeweler woolen
""".split()
AMERICAN_RE = re.compile(r"\b(" + "|".join(AMERICAN) + r")\b", re.IGNORECASE)
DASHES = ("—", "–", "‒", "―")
PLACEHOLDER = re.compile(r"%(\d+\$)?s")


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def pid_key(pid):
    """murong:12 -> myriadthunder.person.murong.12"""
    h, n = pid.split(":")
    return NS + "person." + h + "." + n


def escape(text, placeholders=False):
    """A literal % becomes %%; with placeholders, %s and %n$s stay."""
    out, i = [], 0
    while i < len(text):
        ch = text[i]
        if ch == "%":
            m = PLACEHOLDER.match(text, i) if placeholders else None
            if m:
                out.append(m.group(0)); i = m.end(); continue
            out.append("%%"); i += 1; continue
        out.append(ch); i += 1
    return "".join(out)


class Problems:
    def __init__(self): self.items = []
    def add(self, where, what): self.items.append(f"{where}: {what}")
    def __bool__(self): return bool(self.items)


def check_text(probs, where, text, limit, placeholders=False):
    if not isinstance(text, str) or not text.strip():
        probs.add(where, "empty"); return
    if text != text.strip(): probs.add(where, "space at an end")
    if len(text) > limit: probs.add(where, f"{len(text)} characters (at most {limit})")
    for d in DASHES:
        if d in text: probs.add(where, "a dash (U+%04X)" % ord(d))
    if " - " in text or "--" in text: probs.add(where, "a spaced hyphen standing for a dash")
    rest = PLACEHOLDER.sub("", text) if placeholders else text
    if "%" in rest: probs.add(where, "a % sign (write it out)")
    for m in AMERICAN_RE.finditer(text): probs.add(where, f"American spelling '{m.group(0)}'")
    if any(ord(c) < 32 for c in text): probs.add(where, "a control character")
    if any(c in text for c in "\u0001\u0002\u0003\u0004"): probs.add(where, "a Lang marker character")


def check_output(probs, lang):
    """The finished values: no lone %, no dash, every key in the namespace."""
    for k, v in lang.items():
        if not k.startswith(NS): probs.add(k, "key outside myriadthunder.")
        for d in DASHES:
            if d in v: probs.add(k, "a dash in the output")
        s = PLACEHOLDER.sub("", v).replace("%%", "")
        if "%" in s: probs.add(k, "a single % in the output")


def build():
    probs = Problems()
    pack = load(PACK)
    people = {p["i"]: p for p in pack["people"]}
    families = {f["id"]: f for f in pack["families"]}
    living = {pid for pid, p in people.items() if p["a"] == 1}
    houses = [f["id"] for f in pack["families"] if f["kind"] == "house"]
    trees = load(TREES)["people"]
    descs = load(DESCS)
    lines = load(LINES)
    retouch = load(RETOUCH)
    bank = load(ROLEBANK)
    s4 = load(CODEX_S4)

    # every pid and family named by an input exists
    para = dict(descs["people"])
    fam = dict(descs["lines"])
    for pid in para:
        if pid not in people: probs.add("descriptions people", f"unknown pid {pid}")
    for fid in fam:
        if fid not in families: probs.add("descriptions lines", f"unknown family {fid}")
    for pid in lines:
        if pid not in people: probs.add("people_lines", f"unknown pid {pid}")
        elif pid not in living: probs.add("people_lines", f"{pid} is dead and has a talk line")
    for part, target, known in (("people", para, people), ("lines", fam, families), ("talk", lines, people)):
        for k, v in (retouch.get(part) or {}).items():
            if k not in known: probs.add("retouch " + part, f"unknown id {k}")
            elif part == "talk" and k not in living: probs.add("retouch talk", f"{k} is dead")
            else: target[k] = v
    for pid in people:
        if pid not in para: probs.add("descriptions", f"{pid} has no paragraph")
    for pid in living:
        if pid not in lines: probs.add("people_lines", f"living {pid} has no talk line")
    for fid in families:
        if fid not in fam: probs.add("descriptions", f"family {fid} has no paragraph")

    # the role bank: 6 roles x 8, nothing else
    want_bank = {f"{NS}person.anon.line.{r}.{k}" for r in ROLES for k in range(BANK)}
    if set(bank) != want_bank:
        probs.add("rolebank", f"missing {sorted(want_bank - set(bank))[:5]} extra {sorted(set(bank) - want_bank)[:5]}")
    # the Codex s4 lines: one per house
    want_s4 = {f"{NS}codex.family.{h}.s4" for h in houses}
    if set(s4) != want_s4:
        probs.add("codex s4", f"missing {sorted(want_s4 - set(s4))[:5]} extra {sorted(set(s4) - want_s4)[:5]}")

    for pid, t in para.items(): check_text(probs, pid + " paragraph", t, PARA_MAX)
    for pid, t in lines.items(): check_text(probs, pid + " line", t, LINE_MAX)
    for fid, t in fam.items(): check_text(probs, fid + " family paragraph", t, FAMILY_MAX)
    for k, t in bank.items():
        check_text(probs, k, t, LINE_MAX, placeholders=True)
        for m in PLACEHOLDER.finditer(t):
            if m.group(1) not in ("1$", "2$", "3$"): probs.add(k, f"placeholder {m.group(0)} (only %1$s, %2$s, %3$s)")
    for k, t in s4.items(): check_text(probs, k, t, S4_MAX)

    # the titles: slug -> English, from the r1 trees (every slug in the pack must have exactly one English form)
    titles = {}
    for p in trees.values():
        if p.get("title"):
            slug = re.sub(r"[^a-z0-9]+", "_", p["title"].lower()).strip("_")
            if titles.setdefault(slug, p["title"]) != p["title"]: probs.add("titles", f"two English forms for {slug}")
    used = {p["t"] for p in pack["people"] if p.get("t")}
    for s in used:
        if s not in titles: probs.add("titles", f"slug {s} has no English")
    titles = {s: titles[s] for s in sorted(used)}
    for s, t in titles.items(): check_text(probs, "title " + s, t, 60)
    if len(titles) != pack["meta"].get("titles"): probs.add("titles", f"{len(titles)} slugs, the pack says {pack['meta'].get('titles')}")

    # the lang_extra file
    lang = {}
    for pid in sorted(people, key=lambda x: (x.split(":")[0], int(x.split(":")[1]))):
        lang[pid_key(pid) + ".desc"] = escape(para[pid])
        if pid in living: lang[pid_key(pid) + ".line"] = '"' + escape(lines[pid]) + '"'
    for k in sorted(bank): lang[k] = '"' + escape(bank[k], placeholders=True) + '"'
    for fid, f in families.items():
        if f["kind"] != "house": lang[NS + "tree." + fid + ".text"] = escape(fam[fid])
    check_output(probs, lang)

    # the Codex keys
    codex = {NS + "codex.cat.families": "Families"}
    for h in houses:
        codex[f"{NS}codex.family.{h}.s3"] = escape(fam[h])
        codex[f"{NS}codex.family.{h}.s4"] = escape(s4[f"{NS}codex.family.{h}.s4"])
    for k, v in TREE_UI.items(): codex[NS + "codex." + k] = v
    check_output(probs, codex)
    return probs, lang, titles, codex, (len(people), len(living), len(families), len(houses))


def java(s):
    out = []
    for ch in s:
        o = ord(ch)
        if ch == '"': out.append('\\"')
        elif ch == '\\': out.append('\\\\')
        elif o < 32 or o > 126: out.append('\\u%04x' % o)
        else: out.append(ch)
    return "".join(out)


def title_java(titles):
    L = [
        "package com.myriadthunder.core;", "",
        "import java.util.Map;", "",
        "/**",
        " * 2.5.1.7: the titles of the trees (myriadthunder.title.<slug>, Lang.def, D-T3), the tag's format and the family role lines.",
        " * GENERATED by tools/ui/people_text.py from the trees: edit the generator, never this file. The four family.say keys are the",
        " * old hard-coded lines of SectLife.familyTalk, moved word for word so old worlds read the same text.",
        " *",
        " * OWNER: WP-K (release design w517/design.md, section 2.2, D-T3).",
        " */",
        "public final class TitleText {",
        "\tprivate TitleText() {}", "",
        "\tpublic static final String P = Lang.NS + \"title.\";",
        "\t/** The family role lines: heir, steward (%1$s the family, %2$s matriarch or patriarch), kin (%1$s the family), murderer (%1$s the family). */",
        "\tpublic static final String SAY = Lang.NS + \"family.say.\";",
        "\t/** A tree person's tag: %1$s the title, %2$s the name. */",
        "\tpublic static final String FMT = P + \"fmt\";", "",
        "\t/** Each title slug's British English (" + str(len(titles)) + " slugs). */",
        "\tstatic final Map<String, String> EN = Map.ofEntries(",
    ]
    items = list(titles.items())
    for i, (s, t) in enumerate(items):
        L.append('\t\tMap.entry("%s", "%s")%s' % (java(s), java(t), "," if i < len(items) - 1 else ""))
    L += [
        "\t);", "",
        "\t/** Defines the keys; called from Data.init. */",
        "\tpublic static void init() {",
    ]
    for k, v in SAY:
        L.append('\t\tLang.def(SAY + "%s", "%s");' % (k, java(v)))
    L.append('\t\tLang.def(FMT, "%1$s %2$s");')
    L.append("\t\tfor (Map.Entry<String, String> e : EN.entrySet()) Lang.def(P + e.getKey(), e.getValue());")
    L += [
        "\t}", "",
        "\t/** The English text of a title slug, or null where none. Needs no Data.init (estate siting asks it). */",
        "\tpublic static String en(String slug) { return slug == null ? null : EN.get(slug); }", "",
        "\t/** Every slug, for the coverage checks. */",
        "\tpublic static java.util.Set<String> slugs() { return EN.keySet(); }",
        "}", "",
    ]
    return "\n".join(L)


def main():
    probs, lang, titles, codex, counts = build()
    if probs:
        for p in probs.items[:60]: print("PROBLEM", p)
        print(f"people_text: {len(probs.items)} problems")
        sys.exit(1)
    n_desc = sum(k.endswith(".desc") for k in lang)
    n_line = sum(k.endswith(".line") and ".anon." not in k for k in lang)
    print(f"people_text: checked {counts[0]} people ({counts[1]} living), {counts[2]} families, {counts[3]} houses, "
          f"{len(titles)} titles: 0 problems")
    if "--check" in sys.argv: return
    with open(OUT_LANG, "w", encoding="utf-8") as f:
        json.dump(lang, f, ensure_ascii=False, indent=1)
        f.write("\n")
    print(f"wrote {len(lang)} keys ({n_desc} paragraphs, {n_line} talk lines, the role bank, "
          f"{sum(k.endswith('.text') for k in lang)} family texts) to {os.path.relpath(OUT_LANG, ROOT)}")
    with open(OUT_TITLES, "w", encoding="utf-8") as f:
        f.write(title_java(titles))
    print(f"wrote {len(titles)} titles and {len(SAY)} role lines to {os.path.relpath(OUT_TITLES, ROOT)}")
    data = load(CODEX_JSON)
    data.update(codex)
    with open(CODEX_JSON, "w", encoding="utf-8") as f:
        json.dump(dict(sorted(data.items())), f, ensure_ascii=False, indent=1)
        f.write("\n")
    print(f"merged {len(codex)} keys into {os.path.relpath(CODEX_JSON, ROOT)}")
    subprocess.run([sys.executable, CODEX_PY], check=True)


if __name__ == "__main__":
    main()
