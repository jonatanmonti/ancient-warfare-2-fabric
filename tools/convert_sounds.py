"""Copies the sounds of the structures. Clips taken from television shows are left out.

usage: python tools/convert_sounds.py <original assets/ancientwarfarestructure folder>
"""
import os, re, shutil, sys

SRC = os.path.join(sys.argv[1], 'sounds')
OUT = os.path.join(os.path.dirname(__file__), '..', 'src/client/resources/assets/ancientwarfare/sounds')
FROM_SHOWS = re.compile(r'^(del|myth|mythbusters)_')

# What is written inside these files says that they come from commercial libraries, films, records or other games, without a license to share them.
NOT_FREE = set('''
clock_grandfather_chimes creepy_chittering creepy_droning_1 creepy_droning_2 creepy_evil_girl creepy_ghostly_breath creepy_ghostly_whisper
creepy_knock_knock creepy_spooky_ravens cthulhu cthulhu_background_1 cthulhu_background_2 cthulhu_background_3 guardians_church_choir
haunted_graveyard_entry_ambience haunted_graveyard_tree_rustling_leaves haunted_graveyard_wind_in_trees_01 haunted_graveyard_wind_in_trees_02
haunted_graveyard_wind_in_trees_03 haunted_graveyard_wind_in_trees_04 horn_7 horn_8 magical_appearance pirate_pugwash undead_vampire_evil_laugh
vampire_organmusic volcano_1 volcano_2 volcano_3 volcano_4 volcano_5 volcano_6 volcano_7 volcano_8 volcano_9 volcano_10 witch_house_cat_screeching
wizard_tower_6
'''.split())

os.makedirs(os.path.join(OUT, 'structure'), exist_ok=True)
for name in sorted(os.listdir(os.path.join(SRC, 'structures'))):
    if name.endswith('.ogg') and not FROM_SHOWS.match(name) and name.lower()[:-4] not in NOT_FREE:
        shutil.copyfile(os.path.join(SRC, 'structures', name), os.path.join(OUT, 'structure', name.lower()))
for name in sorted(os.listdir(SRC)):
    if name.endswith('.ogg') and not name.startswith('coinstack'):
        shutil.copyfile(os.path.join(SRC, name), os.path.join(OUT, 'block', name))
