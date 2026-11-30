"""The notice board (2.4.10, plan S2): a dark wooden board between two posts with a few sheets pinned to it. One block id, a facing, one look.
Right-clicking it shows one of six notices (a different one each day), written by Haiku (myriadthunder.notice.1 to .6)."""
from .items import noisy, item_def

WOOD = (92, 62, 36)
PAPER = (232, 214, 170)
INK = (84, 56, 34, 255)
WAX = (188, 44, 38, 255)


def _front():
    def f(x, y, c):
        # the frame: a darker border round the board (4..11 wide are the sheets' columns)
        if x in (0, 15) or y in (0, 15): return tuple(max(0, v - 30) for v in c[:3]) + (255,)
        sheets = [(2, 2, 6, 7), (8, 3, 13, 8), (4, 9, 10, 14)]      # three sheets, x0 y0 x1 y1
        for i, (x0, y0, x1, y1) in enumerate(sheets):
            if x0 <= x <= x1 and y0 <= y <= y1:
                if (x, y) == (x0 + (x1 - x0) // 2, y0): return WAX                  # the pin
                if y in (y0 + 2, y0 + 4) and x0 + 1 <= x <= x1 - 1 - (i % 2): return INK     # lines of writing
                return PAPER + (255,)
        return c
    return noisy(WOOD, 8, 940, f)


def _post():
    return noisy((70, 46, 28), 7, 941, lambda x, y, c: c)


def _back():
    return noisy(WOOD, 6, 942, lambda x, y, c: tuple(max(0, v - 18) for v in c[:3]) + (255,) if x in (0, 15) or y in (0, 15) else c)


def _model():
    tex = {"front": "myriadthunder:block/notice_board_front", "post": "myriadthunder:block/notice_board_post", "back": "myriadthunder:block/notice_board_back",
           "particle": "myriadthunder:block/notice_board_post"}
    plain = lambda: {k: {"texture": "#post"} for k in ('north', 'south', 'east', 'west', 'up', 'down')}
    E = [{"from": [1, 0, 7], "to": [3, 28, 9], "faces": plain()},        # the posts
         {"from": [13, 0, 7], "to": [15, 28, 9], "faces": plain()},
         {"from": [3, 11, 7.5], "to": [13, 26, 8.5], "faces": {            # the board, its sheets on the north face
             "north": {"texture": "#front"}, "south": {"texture": "#back"}, "east": {"texture": "#post"}, "west": {"texture": "#post"},
             "up": {"texture": "#post"}, "down": {"texture": "#post"}}},
         {"from": [0, 28, 6], "to": [16, 30, 10], "faces": plain()}]      # a little roof beam over both posts
    return {"parent": "minecraft:block/block", "textures": tex, "elements": E}


def write_all(c):
    c.save(_front(), 'block/notice_board_front'); c.save(_post(), 'block/notice_board_post'); c.save(_back(), 'block/notice_board_back')
    c.w('models/block/notice_board.json', _model())
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    c.w('blockstates/notice_board.json', {"variants": {f"facing={d}": {"model": "myriadthunder:block/notice_board", "y": y} for d, y in rot.items()}})
    item_def(c, 'notice_board', {"type": "minecraft:model", "model": "myriadthunder:block/notice_board"})
    c.wd('loot_table/blocks/notice_board.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "myriadthunder:notice_board"}],
                                                                                 "condition": {"type": "minecraft:survives_explosion"}}], "random_sequence": "myriadthunder:blocks/notice_board"})
    return 1
