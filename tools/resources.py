"""Where the mod's resources are, and how the generators write JSON and names into them."""
import json
import os

ID = 'create_elsewhere'
ROOT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'resources')


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')


def read(path):
    with open(os.path.join(ROOT, path)) as f:
        return json.load(f)


def name(texts):
    """Adds them to the English names, or changes the ones that are there."""
    path = f'assets/{ID}/lang/en_us.json'
    write(path, {**read(path), **texts})


def add_to_tag(path, *blocks):
    values = read(path)['values']
    write(path, {'values': values + [f'{ID}:{block}' for block in blocks if f'{ID}:{block}' not in values]})
