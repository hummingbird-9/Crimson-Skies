#!/usr/bin/env python3
"""Rebuilds the game-ready GLB packs in assets/ from the CC0 sources.

Raw realistic models from mint.gg first pass through gltf-transform:
  gltf-transform resize --width 512 --height 512 raw.glb a.glb
  gltf-transform simplify --ratio 0.36 --error 0.0008 a.glb staged.glb
Raw car GLBs from zuujis pass through:
  gltf-transform simplify --ratio 0.42 --error 0.0005 raw.glb staged.glb

Then run one of:
  python3 tools/prep_models.py mint <staged_mint_dir>
  python3 tools/prep_models.py zuujis aircraft <raw_zuujis_aircraft_dir>
  python3 tools/prep_models.py cars <staged_car_dir>
"""
import array
import json
import os
import shutil
import struct
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
AIR = os.path.join(ROOT, 'assets', 'aircraft')
CARS = os.path.join(ROOT, 'assets', 'cars')
FMT = {5120: 'b', 5121: 'B', 5122: 'h', 5123: 'H', 5125: 'I', 5126: 'f'}
NCOMP = {'SCALAR': 1, 'VEC2': 2, 'VEC3': 3, 'VEC4': 4, 'MAT4': 16}


def read_glb(path):
    data = open(path, 'rb').read()
    assert data[:4] == b'glTF', path
    jlen, _ = struct.unpack_from('<I4s', data, 12)
    js = json.loads(data[20:20 + jlen])
    off = 20 + jlen
    blen, _ = struct.unpack_from('<I4s', data, off)
    return js, data[off + 8:off + 8 + blen]


def read_accessor(js, binc, idx):
    acc = js['accessors'][idx]
    bv = js['bufferViews'][acc['bufferView']]
    fmt = FMT[acc['componentType']]
    n = NCOMP[acc['type']]
    size = struct.calcsize(fmt) * n
    stride = bv.get('byteStride', size)
    start = bv.get('byteOffset', 0) + acc.get('byteOffset', 0)
    out = []
    for i in range(acc['count']):
        vals = struct.unpack_from('<' + fmt * n, binc, start + i * stride)
        out.append(vals[0] if n == 1 else vals)
    return out


def read_submesh(js, binc, prim, matrix=None):
    attrs = prim['attributes']
    pos = read_accessor(js, binc, attrs['POSITION'])
    nor = read_accessor(js, binc, attrs['NORMAL']) if 'NORMAL' in attrs else [(0.0, 1.0, 0.0)] * len(pos)
    uv = read_accessor(js, binc, attrs['TEXCOORD_0']) if 'TEXCOORD_0' in attrs else None
    if 'indices' in prim:
        idx = read_accessor(js, binc, prim['indices'])
    else:
        idx = list(range(len(pos)))
    return {'pos': pos, 'nor': nor, 'uv': uv, 'idx': idx, 'mat': prim.get('material', 0)}


def split_tris(sub, side_fn):
    """Splits a submesh by triangle centroid into named groups."""
    groups = {}
    pos = sub['pos']
    uv = sub['uv']
    idx = sub['idx']
    for g in range(0, len(idx), 3):
        a, b, c = idx[g], idx[g + 1], idx[g + 2]
        cx = (pos[a][0] + pos[b][0] + pos[c][0]) / 3.0
        cy = (pos[a][1] + pos[b][1] + pos[c][1]) / 3.0
        cz = (pos[a][2] + pos[b][2] + pos[c][2]) / 3.0
        name = side_fn(cx, cy, cz)
        groups.setdefault(name, []).extend((a, b, c))
    out = {}
    for name, tris in groups.items():
        used = sorted(set(tris))
        remap = {old: new for new, old in enumerate(used)}
        out[name] = {
            'pos': [pos[i] for i in used],
            'nor': [sub['nor'][i] for i in used],
            'uv': [uv[i] for i in used] if uv is not None else None,
            'idx': [remap[i] for i in tris],
            'mat': sub['mat'],
        }
    return out


def transform_sub(sub, fn):
    sub['pos'] = [fn(p) for p in sub['pos']]
    sub['nor'] = [fn(n) for n in sub['nor']]
    return sub


def bounds_of(subs):
    lo = [1e30, 1e30, 1e30]
    hi = [-1e30, -1e30, -1e30]
    for s in subs:
        for p in s['pos']:
            for k in range(3):
                lo[k] = min(lo[k], p[k])
                hi[k] = max(hi[k], p[k])
    return lo, hi


def write_glb(path, parts, materials, image=None, has_uv=False):
    """parts: [{'name', 'subs': [submesh], 'translation'}] — writes a compact GLB."""
    pos_all, nor_all, uv_all, prims = [], [], [], []
    for part in parts:
        part_prims = []
        for sub in part['subs']:
            if not sub['idx']:
                continue
            base = len(pos_all)
            pos_all.extend(sub['pos'])
            nor_all.extend(sub['nor'])
            if has_uv:
                uv_all.extend(sub['uv'] if sub.get('uv') else [(0.0, 0.0)] * len(sub['pos']))
            part_prims.append((sub['mat'], [i + base for i in sub['idx']]))
        if part_prims:
            prims.append((part['name'], part_prims, part.get('translation')))
        else:
            pos_all = pos_all[:len(pos_all)]
    vcount = len(pos_all)
    chunks = []
    views = []
    accessors = []
    offset = 0

    def add_view(raw, target=None):
        nonlocal offset
        pad = (4 - len(raw) % 4) % 4
        view = {'buffer': 0, 'byteOffset': offset, 'byteLength': len(raw)}
        if target:
            view['target'] = target
        views.append(view)
        chunks.append(raw + b'\x00' * pad)
        offset += len(raw) + pad
        return len(views) - 1

    flat = array.array('f', (c for p in pos_all for c in p))
    v_pos = add_view(flat.tobytes(), 34962)
    accessors.append({'bufferView': v_pos, 'componentType': 5126, 'count': vcount, 'type': 'VEC3',
                      'min': [min(p[k] for p in pos_all) for k in range(3)],
                      'max': [max(p[k] for p in pos_all) for k in range(3)]})
    flat = array.array('f', (c for n in nor_all for c in n))
    v_nor = add_view(flat.tobytes(), 34962)
    accessors.append({'bufferView': v_nor, 'componentType': 5126, 'count': vcount, 'type': 'VEC3'})
    attributes = {'POSITION': 0, 'NORMAL': 1}
    if has_uv:
        flat = array.array('f', (c for u in uv_all for c in u))
        v_uv = add_view(flat.tobytes(), 34962)
        accessors.append({'bufferView': v_uv, 'componentType': 5126, 'count': vcount, 'type': 'VEC2'})
        attributes['TEXCOORD_0'] = 2

    use_u32 = vcount > 65535
    meshes, nodes = [], []
    for name, part_prims, translation in prims:
        gl_prims = []
        for mat, idx in part_prims:
            raw = array.array('I' if use_u32 else 'H', idx).tobytes()
            iv = add_view(raw, 34963)
            accessors.append({'bufferView': iv, 'componentType': 5125 if use_u32 else 5123,
                              'count': len(idx), 'type': 'SCALAR'})
            gl_prims.append({'attributes': attributes, 'indices': len(accessors) - 1,
                             'material': mat, 'mode': 4})
        meshes.append({'name': name, 'primitives': gl_prims})
        node = {'name': name, 'mesh': len(meshes) - 1}
        if translation:
            node['translation'] = list(translation)
        nodes.append(node)

    gltf = {
        'asset': {'version': '2.0', 'generator': 'crimson-skies prep_models.py'},
        'scene': 0, 'scenes': [{'nodes': list(range(len(nodes)))}],
        'nodes': nodes, 'meshes': meshes,
        'materials': materials, 'accessors': accessors, 'bufferViews': views,
        'buffers': [{'byteLength': offset}],
    }
    if image is not None:
        iv = add_view(image['bytes'])
        gltf['images'] = [{'mimeType': image['mime'], 'bufferView': iv, 'name': 'diffuse'}]
        gltf['textures'] = [{'source': 0, 'sampler': 0}]
        gltf['samplers'] = [{'magFilter': 9729, 'minFilter': 9987, 'wrapS': 33071, 'wrapT': 33071}]
        gltf['buffers'][0]['byteLength'] = offset
    jraw = json.dumps(gltf, separators=(',', ':')).encode('utf-8')
    jraw += b' ' * ((4 - len(jraw) % 4) % 4)
    binraw = b''.join(chunks)
    with open(path, 'wb') as f:
        f.write(struct.pack('<4sII', b'glTF', 2, 12 + 8 + len(jraw) + 8 + len(binraw)))
        f.write(struct.pack('<I4s', len(jraw), b'JSON'))
        f.write(jraw)
        f.write(struct.pack('<I4s', len(binraw), b'BIN\x00'))
        f.write(binraw)


# ---------- realistic single-mesh aircraft (mint.gg, CC0) ----------

def part_name(cx, cy, cz):
    if abs(cx) > 2.25 and cy < 1.35 and cz < 6.4:
        return 'wing_left' if cx < 0 else 'wing_right'
    if cz > 4.9 or (cz > 4.0 and abs(cx) < 1.6 and cy > 0.55):
        return 'tail'
    return 'body'


def prep_mint(stage_dir):
    for name in ['f15', 'f22', 'f35', 'p40', 't6']:
        js, binc = read_glb(os.path.join(stage_dir, name + '.glb'))
        mat = js['materials'][0]
        subs = []
        for node in js['nodes']:
            if 'mesh' not in node:
                continue
            for prim in js['meshes'][node['mesh']]['primitives']:
                subs.append(read_submesh(js, binc, prim))
        # Every mint model faces +Z; flip it to the game's -Z nose convention.
        # A tallest-vertex test fails on prop planes because the propeller
        # tips sit higher than the tail fin.
        flip = True
        lo, hi = bounds_of(subs)
        scale = 16.0 / (hi[2] - lo[2])
        cx = (lo[0] + hi[0]) / 2.0
        cy = (lo[1] + hi[1]) / 2.0
        cz = (lo[2] + hi[2]) / 2.0

        def norm(p, flip=flip, cx=cx, cy=cy, cz=cz, scale=scale):
            x, y, z = p
            if flip:
                x, z = -x, -z
            return ((x - cx) * scale, (y - cy) * scale, (z - cz) * scale)

        groups = {}
        for sub in subs:
            transform_sub(sub, norm)
            for role, piece in split_tris(sub, part_name).items():
                groups.setdefault(role, []).append(piece)
        parts = [{'name': role, 'subs': groups[role]} for role in ['body', 'wing_left', 'wing_right', 'tail'] if role in groups]
        tex = mat.get('pbrMetallicRoughness', {}).get('baseColorTexture')
        image = None
        if tex is not None:
            src = js['textures'][tex['index']]['source']
            img = js['images'][src]
            bv = js['bufferViews'][img['bufferView']]
            raw = binc[bv.get('byteOffset', 0):bv.get('byteOffset', 0) + bv['byteLength']]
            image = {'bytes': raw, 'mime': img.get('mimeType', 'image/jpeg')}
        out_mat = {'name': 'skin', 'doubleSided': True, 'pbrMetallicRoughness': {
            'baseColorFactor': [1.0, 1.0, 1.0, 1.0], 'metallicFactor': 0.15, 'roughnessFactor': 0.72}}
        if image is not None:
            out_mat['pbrMetallicRoughness']['baseColorTexture'] = {'index': 0}
        write_glb(os.path.join(AIR, name + '.glb'), parts,
                  [out_mat], image=image, has_uv=True)
        counts = {
            'body': sum(len(s['idx']) // 3 for s in groups.get('body', [])),
            'wing_left': sum(len(s['idx']) // 3 for s in groups.get('wing_left', [])),
            'wing_right': sum(len(s['idx']) // 3 for s in groups.get('wing_right', [])),
            'tail': sum(len(s['idx']) // 3 for s in groups.get('tail', [])),
        }
        print(name, 'flip' if flip else 'keep', counts, os.path.getsize(os.path.join(AIR, name + '.glb')) // 1024, 'KB')


# ---------- bundled zuujis aircraft (CC0) ----------

def role_for_node(name):
    if name.startswith('legacy') or name == 'gear':
        return None
    if name == 'airframe' or name == 'canopy' or name == 'chin_intake' or name == 'signature_engines':
        return 'body'
    if name.startswith('canards'):
        return 'body'
    if name in ('wing_detach_left', 'wing_control_left'):
        return 'wing_left'
    if name in ('wing_detach_right', 'wing_control_right'):
        return 'wing_right'
    if name.startswith('stabilator') or name.startswith('fin') or name == 'signature_fins' or name == 'exhaust':
        return 'tail'
    if name.startswith('wing_detach'):
        return None
    return None


def brighten(bcf):
    """The zuujis paints are authored very dark; lift them so the jets read as light grey."""
    peak = max(bcf[:3])
    gain = 2.0 if peak >= 0.22 else (1.15 if peak >= 0.10 else 1.0)
    return [min(1.0, c * gain) for c in bcf[:3]] + [bcf[3]]


def prep_zuujis_aircraft(raw_dir):
    for name in ['f14', 'f15', 'f16', 'fa18', 'gripen', 'mig29', 'rafale', 'su27', 'typhoon']:
        path = os.path.join(AIR, name + '.glb')
        js, binc = read_glb(os.path.join(raw_dir, name + '.glb'))
        mats = []
        for m in js['materials']:
            pbr = m.get('pbrMetallicRoughness', {})
            bcf = pbr.get('baseColorFactor', [1.0, 1.0, 1.0, 1.0])
            out = {'name': m.get('name', 'mat'), 'doubleSided': True, 'pbrMetallicRoughness': {
                'baseColorFactor': brighten(bcf), 'metallicFactor': 0.2, 'roughnessFactor': 0.62}}
            if bcf[3] < 0.999:
                out['alphaMode'] = 'BLEND'
            mats.append(out)
        groups = {}
        for node in js['nodes']:
            if 'mesh' not in node:
                continue
            nname = node.get('name', '')
            for prim in js['meshes'][node['mesh']]['primitives']:
                sub = read_submesh(js, binc, prim)
                if nname == 'wing':
                    for side, piece in split_tris(sub, lambda x, y, z: 'wing_left' if x < 0 else 'wing_right').items():
                        groups.setdefault(side, []).append(piece)
                elif nname in ('wing_control', 'wing_hinge'):
                    for side, piece in split_tris(sub, lambda x, y, z: 'wing_left' if x < 0 else 'wing_right').items():
                        groups.setdefault(side, []).append(piece)
                else:
                    role = role_for_node(nname)
                    if role:
                        groups.setdefault(role, []).append(sub)
        all_subs = [s for subs in groups.values() for s in subs]
        lo, hi = bounds_of(all_subs)
        scale = 16.0 / (hi[2] - lo[2])
        cx, cy, cz = (lo[0] + hi[0]) / 2.0, (lo[1] + hi[1]) / 2.0, (lo[2] + hi[2]) / 2.0
        for sub in all_subs:
            transform_sub(sub, lambda p: ((p[0] - cx) * scale, (p[1] - cy) * scale, (p[2] - cz) * scale))
        parts = [{'name': role, 'subs': groups[role]}
                 for role in ['body', 'wing_left', 'wing_right', 'tail'] if role in groups]
        write_glb(path, parts, mats, image=None, has_uv=False)
        counts = {r: sum(len(s['idx']) // 3 for s in groups.get(r, [])) for r in ['body', 'wing_left', 'wing_right', 'tail']}
        print(name, counts, os.path.getsize(path) // 1024, 'KB')


# ---------- cars (zuujis, CC0) ----------

def prep_cars(stage_dir):
    for name in ['bluehour', 'broadside', 'longnote', 'quickstep', 'skipjack', 'windshift']:
        js, binc = read_glb(os.path.join(stage_dir, name + '.glb'))
        mats = []
        for m in js['materials']:
            pbr = m.get('pbrMetallicRoughness', {})
            bcf = pbr.get('baseColorFactor', [1.0, 1.0, 1.0, 1.0])
            out = {'name': m.get('name', 'mat'), 'pbrMetallicRoughness': {
                'baseColorFactor': bcf,
                'metallicFactor': pbr.get('metallicFactor', 0.2),
                'roughnessFactor': pbr.get('roughnessFactor', 0.5)}}
            if m.get('name') == 'glass' or bcf[3] < 0.999:
                out['alphaMode'] = 'BLEND'
            mats.append(out)
        body_subs, wheels = [], {}
        for node in js['nodes']:
            if 'mesh' not in node:
                continue
            nname = node.get('name', '')
            subs = [read_submesh(js, binc, prim) for prim in js['meshes'][node['mesh']]['primitives']]
            if nname.startswith('wheel_'):
                wheels[nname] = {'subs': subs, 'translation': node.get('translation', [0, 0, 0])}
            else:
                body_subs.extend(subs)
        parts = [{'name': 'body', 'subs': body_subs}]
        for wname in ['wheel_fl', 'wheel_fr', 'wheel_rl', 'wheel_rr']:
            if wname in wheels:
                parts.append({'name': wname, 'subs': wheels[wname]['subs'],
                              'translation': wheels[wname]['translation']})
        write_glb(os.path.join(CARS, name + '.glb'), parts, mats, image=None, has_uv=False)
        print(name, os.path.getsize(os.path.join(CARS, name + '.glb')) // 1024, 'KB')


if __name__ == '__main__':
    mode = sys.argv[1] if len(sys.argv) > 1 else ''
    if mode == 'mint':
        prep_mint(sys.argv[2])
    elif mode == 'zuujis' and len(sys.argv) > 2 and sys.argv[2] == 'aircraft':
        prep_zuujis_aircraft(sys.argv[3])
    elif mode == 'cars':
        prep_cars(sys.argv[2])
    else:
        print(__doc__)
