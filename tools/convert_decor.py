"""Turns the 1.12 models of the decorative structure blocks into current resources.

usage: python tools/convert_decor.py <original assets/ancientwarfare folder>
"""
import json, os, re, shutil, sys

SRC = sys.argv[1]
OUT = os.path.join(os.path.dirname(__file__), '..', 'src/client/resources/assets/ancientwarfare')
WOODS = ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak']
VANILLA = {'log_oak_top': 'oak_log_top', 'planks_oak': 'oak_planks', 'log_oak': 'oak_log', 'fire_layer_0': 'fire_0',
           'cobblestone': 'cobblestone', 'wool_colored_red': 'red_wool', 'stick': 'stick'}
used = set()


def texture(name):
    if name.startswith('#'):
        return name
    space, path = name.split(':') if ':' in name else ('minecraft', name)
    kind, path = path.split('/', 1)
    kind = kind.rstrip('s')
    if space == 'minecraft':
        return 'minecraft:%s/%s' % (kind, VANILLA[path])
    path = path.replace('structure/', '', 1)
    used.add((kind, path))
    return 'ancientwarfare:%s/%s' % (kind, path)


def write(path, data):
    path = os.path.join(OUT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', newline='\n') as f:
        json.dump(data, f, indent=1)
        f.write('\n')


def load(name, kind='block'):
    with open(os.path.join(SRC, 'models', kind, 'structure', name + '.json')) as f:
        m = json.load(f)
    m = {k: v for k, v in m.items() if k in ('parent', 'textures', 'elements', 'display', 'ambientocclusion', 'gui_light')}
    m['textures'] = {k: texture(v) for k, v in m.get('textures', {}).items()}
    if 'elements' in m:
        for e in m['elements']:
            e.pop('name', None)
            e.pop('comment', None)
            for face in e.get('faces', {}).values():
                face.pop('comment', None)
        m.setdefault('parent', 'minecraft:block/block')
    return m


def model(name, textures=None, target=None, source_kind='block'):
    """Copies a model and answers its id."""
    target = target or name
    m = load(name, source_kind)
    # The editor left faces without a texture.
    for element in m.get('elements', []):
        element['faces'] = {side: face for side, face in element['faces'].items() if face.get('texture') not in ('#missing', '#null', 'null', None)}
    if textures:
        m['textures'].update(textures)
    if 'particle' not in m['textures'] and m['textures']:
        m['textures']['particle'] = next(iter(m['textures'].values()))
    write('models/block/%s.json' % target, m)
    return 'ancientwarfare:block/' + target


def blockstate(name, data):
    write('blockstates/%s.json' % name, data)


def item(name, models):
    parts = [{'type': 'minecraft:model', 'model': m} for m in models]
    write('items/%s.json' % name, {'model': parts[0] if len(parts) == 1 else {'type': 'minecraft:composite', 'models': parts}})


def flat_item(name, layer):
    write('models/item/%s.json' % name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': texture(layer)}})
    item(name, ['ancientwarfare:item/' + name])


BACK = {'north': 180, 'south': 0, 'west': 90, 'east': 270}
FRONT = {'north': 0, 'south': 180, 'west': 270, 'east': 90}
EMPTY = 'ancientwarfare:block/decor_filler'


def variant(m, y):
    return {'model': m, 'y': y % 360} if y % 360 else {'model': m}


def facing_block(name, parts, turns, extra=''):
    """parts: model id, (model id, extra turn) or None for each part of the block."""
    variants = {}
    for facing, y in turns.items():
        for i, part in enumerate(parts):
            key = 'facing=%s' % facing + (',part=%d' % i if len(parts) > 1 else '')
            m, turn = part if isinstance(part, tuple) else (part or EMPTY, 0)
            variants[key] = variant(m, y + turn)
    blockstate(name, {'variants': variants})


def planks(wood):
    return {'0': 'minecraft:block/%s_planks' % wood, 'particle': 'minecraft:block/%s_planks' % wood}


write('models/block/decor_filler.json', {'textures': {'particle': 'minecraft:block/oak_planks'}})

for wood in WOODS:
    tex = planks(wood)
    m = model('chair', tex, wood + '_chair')
    facing_block(wood + '_chair', [m, None], BACK)
    item(wood + '_chair', [m])

    m = model('stool', tex, wood + '_stool')
    blockstate(wood + '_stool', {'variants': {'': {'model': m}}})
    item(wood + '_stool', [m])

    top = model('table_top', tex, wood + '_table_top')
    leg = model('table_leg', tex, wood + '_table_leg')
    blockstate(wood + '_table', {'multipart': [{'apply': {'model': top}}] + [
        {'when': {side: 'true'}, 'apply': variant(leg, y)}
        for side, y in (('northeast', 0), ('northwest', 270), ('southeast', 90), ('southwest', 180))]})
    # The item shows the four legs, so they are joined in one model.
    whole = load('table_top')
    whole['textures'].update(tex)
    legs = load('table_leg')['elements']
    for dx, dz in ((0, 0), (-1, 0), (0, 1), (-1, 1)):
        for e in legs:
            e = json.loads(json.dumps(e))
            for axis, flip in ((0, dx), (2, dz)):
                if flip:
                    a, b = e['from'][axis], e['to'][axis]
                    e['from'][axis], e['to'][axis] = 16 - b, 16 - a
            whole['elements'].append(e)
    write('models/block/%s_table_item.json' % wood, whole)
    item(wood + '_table', ['ancientwarfare:block/%s_table_item' % wood])

    ids = {n: model('bench_' + n, tex, wood + '_bench_' + n) for n in
           ('top', 'support_middle', 'support_one_side', 'support_two_side', 'leg_left', 'leg_right')}
    parts = []
    for axis, y in (('x', 0), ('z', 270)):
        def add(legs, *models):
            for m, turn in models:
                parts.append({'when': {'axis': axis, 'legs': legs}, 'apply': variant(m, y + turn)})
        parts.append({'when': {'axis': axis}, 'apply': variant(ids['top'], y)})
        add('none', (ids['support_middle'], 0))
        add('both', (ids['leg_left'], 0), (ids['leg_right'], 0), (ids['support_two_side'], 0))
        add('left', (ids['leg_left'], 0), (ids['support_one_side'], 0))
        add('right', (ids['leg_right'], 0), (ids['support_one_side'], 180))
    blockstate(wood + '_bench', {'multipart': parts})
    item(wood + '_bench', [ids[n] for n in ('top', 'leg_left', 'leg_right', 'support_two_side')])

for name, turns in (('tribal_chair', BACK), ('wooden_throne', BACK), ('golden_idol', FRONT)):
    m = model(name)
    facing_block(name, [m, None], turns)
    item(name, [m])
for name, turns in (('altar_lectern', FRONT), ('altar_sun', FRONT), ('scissor_seat', BACK), ('tribal_stool', FRONT), ('drafting_station', BACK)):
    m = model(name)
    facing_block(name, [m], turns)
    item(name, [m])

facing_block('golden_throne', [model('golden_throne_bottom'), model('golden_throne_top')], BACK)
item('golden_throne', [model('golden_throne', source_kind='item')])
for name, second in (('gibbet', 'top'), ('iron_cage', 'top'), ('wooden_post', 'top'), ('stretching_rack', 'north')):
    first = 'south' if second == 'north' else 'bottom'
    facing_block(name, [model('%s_%s' % (name, first)), None, model('%s_%s' % (name, second)), None], BACK)
    flat_item(name, 'ancientwarfare:items/structure/' + name)

bottom, top = model('stake_bottom'), model('stake_top')
parts = []
for facing, y in BACK.items():
    parts.append({'when': {'facing': facing, 'part': '0'}, 'apply': variant(bottom, y)})
    parts.append({'when': {'facing': facing, 'part': '1'}, 'apply': variant(top, y)})
for i in range(2):
    parts.append({'when': {'part': '0', 'lit': 'true'}, 'apply': [{'model': 'minecraft:block/fire_floor%d' % i}]})
blockstate('stake', {'multipart': parts})
flat_item('stake', 'ancientwarfare:items/structure/stake')

m = model('urn')
blockstate('urn', {'variants': {'': {'model': m}}})
item('urn', [m])

for i, shape in enumerate((1, 1, 3, 3, 5, 6, 7, 8), 1):
    name = 'gravestone_%d' % i
    t = texture('ancientwarfare:blocks/structure/' + name)
    m = model('gravestone_%d' % shape, {'0': t, 'particle': t}, name)
    facing_block(name, [m], FRONT)
    item(name, [m])

for name in ('orc_totem_1', 'orc_totem_2', 'orc_totem_2_lit', 'goblin_totem_1', 'goblin_totem_2', 'goblin_totem_2_lit'):
    race = name.split('_')[0]
    level = name.split('_')[2]
    t = lambda n: texture('ancientwarfare:blocks/structure/' + n)
    front = t('%s_totem_front_%s' % (race, name.split('totem_')[1]))
    write('models/block/%s.json' % name, {'parent': 'minecraft:block/cube', 'textures': {
        'particle': front, 'down': t('totem_bottom'), 'up': t('totem_top_' + level), 'north': front, 'south': front,
        'west': t('totem_side_' + level), 'east': t('totem_side_' + level)}})
    m = 'ancientwarfare:block/' + name
    facing_block(name, [m], FRONT)
    item(name, [m])

t = {n: model('totem_part_' + n) for n in ('base', 'mid', 'mid_alt', 'top', 'wings', 'irminsul_base', 'irminsul_mid',
     'irminsul_top', 'irminsul_side', 'elephant_left', 'elephant_body', 'elephant_right')}
x = {n: model('xoltec_idol_' + n) for n in ('body_left', 'body_right', 'head_left', 'head_right')}
totems = {
    'base': [t['base'], None],
    'mid': [t['mid']],
    'mid_alt': [t['mid_alt']],
    'top': [t['top'], None, (t['wings'], 180), t['wings']],
    'wings': [t['wings']],
    'irminsul_base': [t['irminsul_base']],
    'irminsul_mid': [t['irminsul_mid']],
    'irminsul_top': [t['irminsul_top'], (t['irminsul_side'], 180), t['irminsul_side']],
    'irminsul_side': [t['irminsul_side']],
    'elephant': [t['elephant_body'], None, t['elephant_right'], None, t['elephant_left'], None],
    'xoltec_idol': [x['body_left'], x['body_right'], x['head_right'], None, x['head_left'], None],
}
for name, parts in totems.items():
    facing_block('totem_' + name, parts, FRONT)
    item('totem_' + name, [parts[0]])

for name, model_name in (('fire_pit', 'fire_pit'), ('fire_pit_log', 'fire_pit_log'), ('fire_pit_square', 'fire_pit_square')):
    on, off = model(model_name), model(model_name + '_unlit')
    blockstate(name, {'variants': {'lit=true': {'model': on}, 'lit=false': {'model': off}}})
    item(name, [on])
for name in ('brazier_ember', 'brazier_flame'):
    on, off = model(name + '_on'), model(name + '_off')
    blockstate(name, {'variants': {'lit=true': {'model': on}, 'lit=false': {'model': off}}})
    item(name, [on])

DYES = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple',
        'blue', 'brown', 'green', 'red', 'black']
COLORS = [16383998, 16351261, 13061821, 3847130, 16701501, 8439583, 15961002, 4673362, 10329495, 1481884, 8991416,
          3949738, 8606770, 6192150, 11546150, 1908001]
altars = {'altar_candle': model('altar_candle')}
for name in ('altar_long_cloth', 'altar_short_cloth'):
    altars[name] = model('altar_base', {k: texture('ancientwarfare:blocks/structure/%s_%s' % (name, k)) for k in
                         ('bottom', 'top', 'side', 'top_overlay', 'side_overlay')}, name)
for name, m in altars.items():
    for dye, color in zip(DYES, COLORS):
        blockstate(dye + '_' + name, {'variants': {'': {'model': m}}})
        write('items/%s_%s.json' % (dye, name), {'model': {'type': 'minecraft:model', 'model': m,
              'tints': [{'type': 'minecraft:constant', 'value': color}] * 2}})

m = model('loot_basket')
facing_block('loot_basket', [m], FRONT)
item('loot_basket', [m])

for kind, path in sorted(used):
    source = os.path.join(SRC, 'textures', kind + 's', 'structure', path + '.png')
    target = os.path.join(OUT, 'textures', kind, path + '.png')
    os.makedirs(os.path.dirname(target), exist_ok=True)
    shutil.copyfile(source, target)
    if os.path.exists(source + '.mcmeta'):
        shutil.copyfile(source + '.mcmeta', target + '.mcmeta')
os.makedirs(os.path.join(OUT, 'textures/entity/coffin'), exist_ok=True)
for f in os.listdir(os.path.join(SRC, 'textures/model/structure')):
    if f.endswith('.png'):
        shutil.copyfile(os.path.join(SRC, 'textures/model/structure', f), os.path.join(OUT, 'textures/entity/coffin', f))
print(len(used), 'textures')

# The coffins are drawn by the game code, these only say what their particles look like.
for wood in WOODS + ['stone', 'sandstone', 'prismarine', 'demonic']:
    is_wood = wood in WOODS
    name = wood + ('_coffin' if is_wood else '_sarcophagus')
    particle = {'stone': 'stone', 'sandstone': 'sandstone_top', 'prismarine': 'prismarine', 'demonic': 'nether_bricks'}.get(wood, wood + '_planks')
    write('models/block/%s.json' % name, {'parent': 'minecraft:block/block', 'textures': {'particle': 'minecraft:block/' + particle}})
    for block in [name, 'upright_' + name] if is_wood else [name]:
        write('blockstates/%s.json' % block, {'variants': {'': {'model': 'ancientwarfare:block/' + name}}})
    write('items/%s.json' % name, {'model': {'type': 'minecraft:special', 'base': 'ancientwarfare:block/' + name, 'model': {'type': 'ancientwarfare:coffin', 'kind': wood}}})
write('blockstates/sound_block.json', {'variants': {'': {'model': 'minecraft:block/jukebox'}}})
write('items/sound_block.json', {'model': {'type': 'minecraft:model', 'model': 'minecraft:block/jukebox'}})
