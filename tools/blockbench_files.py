"""Writes Blockbench projects of the mod's block models, with their textures, into models/ at the
repo root, to model and paint there. Files already in models/ are never written over: they may have been edited.
Run: python3 -I tools/blockbench_files.py

models/blocks/<block>/  one .bbmodel per block model file (Java Block format, opens and exports as that model json),
                        with copies of the mod's own textures it uses. Textures from Create or Minecraft (brass
                        casing, slime block) are only referenced by id, not copied: Blockbench shows them missing
                        unless it finds them, and keeps the id on export.
"""
import base64
import glob
import json
import os
import sys
import uuid

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import block_preview as bp  # noqa: E402

PROJECT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(PROJECT, 'models')
ASSETS = os.path.join(PROJECT, 'src', 'main', 'resources', 'assets')
NAMESPACE = 'create_elsewhere'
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
    for path in written:
        print('wrote', os.path.relpath(path, PROJECT))


if __name__ == '__main__':
    main()
