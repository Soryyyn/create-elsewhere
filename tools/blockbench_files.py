"""Writes Blockbench projects of the mod's block models and the Mechanical Bee, with their textures, into models/ at the
repo root, to model and paint there. Files already in models/ are never written over: they may have been edited.
Run: python3 -I tools/blockbench_files.py

models/blocks/<block>/  one .bbmodel per block model file (Java Block format, opens and exports as that model json),
                        with copies of the mod's own textures it uses. Textures from Create or Minecraft (brass
                        casing, slime block) are only referenced by id, not copied: Blockbench shows them missing
                        unless it finds them, and keeps the id on export.
models/entities/mechanical_bee/  the bee's model (Modded Entity format) as the game builds it (vanilla's bee), with
                        bee.png: a UV map painted in plain brass and andesite to paint over (not the in-game look,
                        which is the vanilla bee texture recoloured as the game loads).
"""
import base64
import glob
import json
import os
import sys
import uuid

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import block_preview as bp  # noqa: E402
import apiary_textures as at  # noqa: E402

PROJECT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(PROJECT, 'models')
ASSETS = os.path.join(PROJECT, 'src', 'main', 'resources', 'assets')
NAMESPACE = 'create_sticky'
FACES = ('north', 'east', 'south', 'west', 'up', 'down')
META = {'format_version': '4.10', 'box_uv': False}


def new_uuid():
    return str(uuid.uuid4())


def data_url(path):
    with open(path, 'rb') as f:
        return 'data:image/png;base64,' + base64.b64encode(f.read()).decode()


def png_size(path):
    with open(path, 'rb') as f:
        head = f.read(24)
    return int.from_bytes(head[16:20], 'big'), int.from_bytes(head[20:24], 'big')


def texture_entry(key, ref, folder, particle=False):
    """A texture of the project: the java texture variable {@code key} pointing at {@code ref}. The mod's own textures
    are copied next to the project and embedded; others are only named."""
    ns, path = bp.split(ref)
    tex_folder, name = os.path.split(path)
    entry = {'path': '', 'name': name + '.png', 'folder': tex_folder, 'namespace': ns, 'id': key,
             'particle': particle, 'render_mode': 'default', 'render_sides': 'auto', 'frame_time': 1,
             'frame_order_type': 'loop', 'frame_order': '', 'frame_interpolate': False, 'visible': True,
             'internal': False, 'saved': True, 'uuid': new_uuid()}
    source = os.path.join(ASSETS, ns, 'textures', path + '.png')
    if ns == NAMESPACE and os.path.isfile(source):
        copy = os.path.join(folder, name + '.png')
        if not os.path.exists(copy):
            with open(source, 'rb') as f, open(copy, 'wb') as g:
                g.write(f.read())
        w, h = png_size(copy)
        entry.update(path=copy, relative_path=name + '.png', width=w, height=h, uv_width=16, uv_height=16,
                     internal=True, source=data_url(copy))
    return entry


def block_project(ref, folder):
    """The Blockbench project of the block model {@code ref}: its elements (parents merged in) and textures."""
    assets = bp.Assets(PROJECT, [ASSETS], bp.gradle_jars(PROJECT))
    model = bp.load_model_full(assets, ref)
    elements, textures = model['elements'], model['textures']
    if not elements:
        return None
    keys = []
    for element in elements:
        for face in element.get('faces', {}).values():
            key = face.get('texture', '').lstrip('#')
            if key not in keys:
                keys.append(key)
    particle = bp.resolve(textures, '#particle') if 'particle' in textures else None
    entries = []
    for key in keys:
        ref_key = bp.resolve(textures, '#' + key)
        entries.append(texture_entry(key, ref_key, folder, particle=ref_key == particle))
    if particle and not any(e['particle'] for e in entries):
        entries.append(texture_entry('particle', particle, folder, particle=True))
    bb_elements = []
    for i, element in enumerate(elements):
        f, t = element['from'], element['to']
        faces = {}
        for name in FACES:
            face = element.get('faces', {}).get(name)
            if face is None:
                faces[name] = {'uv': [0, 0, 0, 0], 'texture': None}
                continue
            out = {'uv': face.get('uv', bp.default_uv(name, f, t)),
                   'texture': keys.index(face.get('texture', '').lstrip('#'))}
            for extra in ('rotation', 'cullface', 'tintindex'):
                if extra in face:
                    out[extra] = face[extra]
            faces[name] = out
        rotation = element.get('rotation')
        bb = {'name': element.get('name', 'cube'), 'box_uv': False, 'rescale': bool(rotation and rotation.get('rescale')),
              'locked': False, 'render_order': 'default', 'allow_mirror_modeling': True, 'from': f, 'to': t,
              'autouv': 0, 'color': i % 8, 'origin': rotation['origin'] if rotation else [8, 8, 8], 'faces': faces,
              'type': 'cube', 'uuid': new_uuid()}
        if rotation:
            bb['rotation'] = [rotation['angle'] if rotation['axis'] == axis else 0 for axis in 'xyz']
        if element.get('shade') is False:
            bb['shade'] = False
        bb_elements.append(bb)
    name = bp.split(ref)[1].split('/')[-1]
    return {'meta': dict(META, model_format='java_block'), 'name': name, 'parent': '', 'ambientocclusion': True,
            'front_gui_light': False, 'visible_box': [1, 1, 0], 'variable_placeholders': '',
            'variable_placeholder_buttons': [], 'unhandled_root_fields': {}, 'resolution': {'width': 16, 'height': 16},
            'elements': bb_elements, 'outliner': [e['uuid'] for e in bb_elements], 'textures': entries}


# ---- the Mechanical Bee: vanilla's bee model (AdultBeeModel), as the game builds it ----

# part: (parent, pivot offset from the parent (java model space, y down), rotation in degrees (x, y, z),
#        boxes: (x, y, z, width, height, depth, u, v, mirror))
BEE = {
    'bone': (None, (0, 19, 0), (0, 0, 0), []),
    'body': ('bone', (0, 0, 0), (0, 0, 0), [(-3.5, -4, -5, 7, 7, 10, 0, 0, False)]),
    'stinger': ('body', (0, 0, 0), (0, 0, 0), [(0, -1, 5, 0, 1, 2, 26, 7, False)]),
    'left_antenna': ('body', (0, -2, -5), (0, 0, 0), [(1.5, -2, -3, 1, 2, 3, 2, 0, False)]),
    'right_antenna': ('body', (0, -2, -5), (0, 0, 0), [(-2.5, -2, -3, 1, 2, 3, 2, 3, False)]),
    'right_wing': ('bone', (-1.5, -4, -3), (0, -15, 0), [(-9, 0, 0, 9, 0, 6, 0, 18, False)]),
    'left_wing': ('bone', (1.5, -4, -3), (0, 15, 0), [(0, 0, 0, 9, 0, 6, 0, 18, True)]),
    'front_legs': ('bone', (1.5, 3, -2), (0, 0, 0), [(-5, 0, 0, 7, 2, 0, 26, 1, False)]),
    'middle_legs': ('bone', (1.5, 3, 0), (0, 0, 0), [(-5, 0, 0, 7, 2, 0, 26, 3, False)]),
    'back_legs': ('bone', (1.5, 3, 2), (0, 0, 0), [(-5, 0, 0, 7, 2, 0, 26, 5, False)]),
}


def pivot(part):
    parent, offset, _, _ = BEE[part]
    if parent is None:
        return offset
    p = pivot(parent)
    return tuple(a + b for a, b in zip(p, offset))


def box_uv(u, v, w, h, d):
    """Where each face of a box sits on the texture, as Minecraft lays out a cube's faces from its texture offset."""
    return {'east': [u, v + d, u + d, v + d + h], 'north': [u + d, v + d, u + d + w, v + d + h],
            'west': [u + d + w, v + d, u + 2 * d + w, v + d + h], 'south': [u + 2 * d + w, v + d, u + 2 * d + 2 * w,
                                                                           v + d + h],
            'up': [u + d, v, u + d + w, v + d], 'down': [u + d + w, v, u + d + 2 * w, v + d]}


def bee_project(texture):
    """Blockbench's Java entity space: y up from the ground (java y 24), x and z as in java."""
    elements, groups = [], {}
    for part, (parent, _, rotation, boxes) in BEE.items():
        px, py, pz = pivot(part)
        origin = [px, 24 - py, pz]
        children = []
        for (x, y, z, w, h, d, u, v, mirror) in boxes:
            uv = box_uv(u, v, w, h, d)
            if mirror:
                uv = {k: [b[2], b[1], b[0], b[3]] for k, b in uv.items()}
                uv['east'], uv['west'] = uv['west'], uv['east']
            element = {'name': part, 'box_uv': True, 'rescale': False, 'locked': False, 'render_order': 'default',
                       'allow_mirror_modeling': True, 'from': [px + x, 24 - (py + y + h), pz + z],
                       'to': [px + x + w, 24 - (py + y), pz + z + d], 'autouv': 0, 'color': len(elements) % 8,
                       'mirror_uv': mirror, 'origin': origin, 'uv_offset': [u, v],
                       'faces': {k: {'uv': b, 'texture': 0} for k, b in uv.items()}, 'type': 'cube',
                       'uuid': new_uuid()}
            if part.endswith('wing'):
                element['inflate'] = 0.001
            elements.append(element)
            children.append(element['uuid'])
        # Blockbench turns x and y the other way from the game's model parts
        groups[part] = {'name': part, 'origin': origin, 'rotation': [-rotation[0], -rotation[1], rotation[2]],
                        'color': 0, 'uuid': new_uuid(), 'export': True, 'mirror_uv': False, 'isOpen': True,
                        'locked': False, 'visibility': True, 'autouv': 0, 'children': children, 'parent': parent}
    roots = []
    for part, group in groups.items():
        parent = group.pop('parent')
        (groups[parent]['children'] if parent else roots).append(group)
    w, h = png_size(texture)
    return {'meta': dict(META, model_format='modded_entity', box_uv=True), 'name': 'mechanical_bee',
            'model_identifier': 'mechanical_bee', 'modded_entity_entity_class': '', 'modded_entity_version': '1.17',
            'modded_entity_flip_y': True, 'visible_box': [1, 1, 0], 'variable_placeholders': '',
            'variable_placeholder_buttons': [], 'unhandled_root_fields': {},
            'resolution': {'width': w, 'height': h}, 'elements': elements, 'outliner': roots,
            'textures': [{'path': texture, 'relative_path': 'bee.png', 'name': 'bee.png', 'folder': '',
                          'namespace': '', 'id': '0', 'width': w, 'height': h, 'uv_width': w, 'uv_height': h,
                          'particle': False, 'render_mode': 'default', 'render_sides': 'auto', 'frame_time': 1,
                          'frame_order_type': 'loop', 'frame_order': '', 'frame_interpolate': False,
                          'visible': True, 'internal': True, 'saved': True, 'uuid': new_uuid(),
                          'source': data_url(texture)}]}


def bee_texture():
    """A 64x64 UV map of the bee in plain colours: brass body with andesite stripes, eyes on its front, dark antennae,
    legs and stinger, glassy wings. Something to paint over, not the in-game look."""
    clear = (0, 0, 0, 0)
    img = [[clear] * 64 for _ in range(64)]
    brass, brass_dark, brass_light = at.BRASS, at.BRASS_DARK, at.BRASS_LIGHT
    stripe, dark, eye = at.STONE_DARK, at.hexc(0x2A2630), at.hexc(0x1A1420)
    wing, wing_edge = at.hexc(0xD8ECF2, 150), at.hexc(0xF4FBFF, 210)

    def fill(rect, colour):
        u0, v0, u1, v1 = (int(c) for c in rect)
        for v in range(min(v0, v1), max(v0, v1)):
            for u in range(min(u0, u1), max(u0, u1)):
                img[v][u] = colour(u - min(u0, u1), v - min(v0, v1)) if callable(colour) else colour

    body = box_uv(0, 0, 7, 7, 10)
    for face in ('east', 'west', 'up', 'down'):
        # stripes across the body, front to back (along the face's z)
        fill(body[face], lambda a, b, f=face: stripe if (a if f in ('east', 'west') else b) in (3, 4, 7) else
             brass_light if b == 0 else brass)
    fill(body['south'], lambda a, b: brass_dark if b in (0, 6) else brass)
    fill(body['north'], lambda a, b: eye if b in (2, 3) and a in (0, 1, 5, 6) else brass_light if b == 0 else brass)
    for face, rect in box_uv(2, 0, 1, 2, 3).items():
        fill(rect, dark)
    for face, rect in box_uv(2, 3, 1, 2, 3).items():
        fill(rect, dark)
    for face, rect in box_uv(26, 7, 0, 1, 2).items():
        fill(rect, dark)
    for v0 in (1, 3, 5):
        for face, rect in box_uv(26, v0, 7, 2, 0).items():
            fill(rect, dark)
    for face, rect in box_uv(0, 18, 9, 0, 6).items():
        fill(rect, lambda a, b: wing_edge if a in (0, 8) or b in (0, 5) else wing)
    return img


def main():
    states = sorted(os.path.basename(p)[:-5] for p in glob.glob(os.path.join(ASSETS, NAMESPACE, 'blockstates',
                                                                              '*.json')))
    written = []
    for path in sorted(glob.glob(os.path.join(ASSETS, NAMESPACE, 'models', 'block', '*.json'))):
        name = os.path.basename(path)[:-5]
        block = next((s for s in sorted(states, key=len, reverse=True) if name.startswith(s)), name)
        folder = os.path.join(OUT, 'blocks', block)
        target = os.path.join(folder, name + '.bbmodel')
        if os.path.exists(target):
            continue
        os.makedirs(folder, exist_ok=True)
        project = block_project(f'{NAMESPACE}:block/{name}', folder)
        if project is None:
            if not os.listdir(folder):
                os.rmdir(folder)
            continue
        with open(target, 'w') as f:
            json.dump(project, f, indent=1)
        written.append(target)
    folder = os.path.join(OUT, 'entities', 'mechanical_bee')
    os.makedirs(folder, exist_ok=True)
    texture = os.path.join(folder, 'bee.png')
    if not os.path.exists(texture):
        at.png(texture, bee_texture())
        written.append(texture)
    target = os.path.join(folder, 'mechanical_bee.bbmodel')
    if not os.path.exists(target):
        with open(target, 'w') as f:
            json.dump(bee_project(texture), f, indent=1)
        written.append(target)
    for path in written:
        print('wrote', os.path.relpath(path, PROJECT))


if __name__ == '__main__':
    main()
