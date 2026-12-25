"""Things pets use. Lowercase letters, the same in both palettes."""
PROPS = {
    'k': 0xFF2B2433, 'w': 0xFFFFFFFF, 'c': 0xFFE3B47E, 'd': 0xFFB9824F, 'y': 0xFFF06A55, 'z': 0xFFC94E3C,
    'l': 0xFFC9CDD6, 's': 0xFFBDE9F4, 'b': 0xFF6F73F4, 'o': 0xFFA8693F, 'n': 0xFFF4F3EF, 'v': 0xFFF7C54A, 'm': 0xFF8FDCAA,
    'a': 0xFFA3A8B5, 'e': 0xFF565AD0, 'f': 0xFF5FB880, 'g': 0xFFD6D3CB,
}
def _p(rows):
    w = max(len(r) for r in rows)
    return [r.ljust(w, '.') for r in rows]

BOX = _p([
    ".kkkkkkkkkkkkkkkkkkkkkkkkkkk.",
    "kddddddddddddddddddddddddddddk"[:28] + "k",
    "kkkkkkkkkkkkkkkkkkkkkkkkkkkkk",
    "kccccccccccwwwwwwwccccccccccdk"[:28] + "k",
    "kccccccccccwwwwwwwcccccccccdk",
    "kccccccccccwwwwwwwcccccccccdk",
    "kcccccccccccccccccccccccccddk"[:28] + "k",
    "kcccccccccccccccccccckkkkccdk",
    "kcckcckccccccccccccccckkcccdk"[:28] + "k",
    "kcckkkkcccccccccccccccckcccdk"[:28] + "k",
    "kccckkccccccccccccccckkkkccdk"[:28] + "k",
    "kccccccccccccccccccccccccccdk",
    "kcdddddddddddddddddddddddddkk"[:27] + "dk",
    "kkkkkkkkkkkkkkkkkkkkkkkkkkkkk",
])
YARN_A = _p(["..kkkkkk..", ".kyyyzyyk.", "kyyzzyyzyk", "kyzyyyzyyk", "kzyyyzyyzk", "kyyyzyyzyk", "kyyzyyzyyk", "kyzyyzyyyk", ".kyyzyyyk.", "..kkkkkk.."])
YARN_B = _p(["..kkkkkk..", ".kyzyyyyk.", "kyyzyyzyyk", "kzyyzyyzyk", "kyzyyzyyzk", "kyyzyyzyyk", "kzyyzyyzyk", "kyzyyzyyyk", ".kyzyyzyk.", "..kkkkkk.."])
BOWL = _p(["...oooooooo...", "..odoodoodoo..", ".kkkkkkkkkkkk.", "kbbbbbbbbbbbek", "kbbwwwbbbwwbek", "kbbwwwwwwwwbek", "kbbwwwbbbwwbek", ".kbbbbbbbbbek.", "..kkkkkkkkkk.."])
LAPTOP = _p(["kkkkkkkkkkkkkkkkkkkkk", "kllllllllllllllllllak", "kllllllllllllllllllak", "kllllllllwwwlllllllak", "klllllllwwwwwllllllak", "klllllllwwwwwllllllak", "kllllllllwwwlllllllak", "kllllllllllllllllllak", "klaaaaaaaaaaaaaaaaaak", "kkkkkkkkkkkkkkkkkkkkk"])
BOOK = _p(["kkkkkkkkkkkkkkkkkkkkk", "kyyyyyyyyyzkzyyyyyyyk", "kyvvvvvvyyzkzyyyyyyyk", "kyvyyyyvyyzkzyyvvvyyk", "kyvvvvvvyyzkzyyvvvyyk", "kyyyyyyyyyzkzyyyyyyyk", "kyyyyyyyyyzkzyyyyyyyk", "knnnnnnnnnnknnnnnnnnk"[:21], "kzzzzzzzzzzkzzzzzzzzk"[:21], "kkkkkkkkkkkkkkkkkkkkk"])
PHONE_A = _p(["kkkkkk", "ksssak", "kswsak", "kwwsak", "ksssak", "ksssak", "kssswk"[:5] + "k", "kkkkkk"])
PHONE_B = _p(["kkkkkk", "kvvvvk", "kvwwvk", "kvwwvk", "kvvvvk", "kvyyvk", "kvvvvk", "kkkkkk"])
BONE = _p([".kk......kk.", "knnk....knnk", "knnnkkkknnnk", ".knnnnnnnnk.", "knnnkkkknggk", "knnk....kngk", ".kk......kk."])
BALL = _p([".kkkk.", "kmmwmk", "kmwmmk", "kmwmfk", "kmmffk", ".kkkk."])
for _n, _v in list(globals().items()):
    if _n.isupper() and isinstance(_v, list): assert len({len(r) for r in _v}) == 1, (_n, [len(r) for r in _v])
