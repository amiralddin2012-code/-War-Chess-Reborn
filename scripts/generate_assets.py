#!/usr/bin/env python3
"""
War Chess Reborn — development GLB placeholder generator
Generates minimal .glb files (binary glTF 2.0) for board + pieces.

Usage:
    python3 generate_placeholders.py

Output:
    ../androidApp/src/main/assets/models/board_arena.glb
    ../androidApp/src/main/assets/models/pieces.glb

Requires: none (uses Python stdlib only).
"""

import json
import struct
import os

def float_to_hex(f):
    return struct.pack('<f', f)

def make_cube_glb(path, color=(1, 1, 1, 1), size=1.0):
    """Create a minimal .glb file with a single cube mesh."""
    s = size / 2.0

    # 24 vertices (6 faces × 4 verts) with normals
    positions = [
        -s, -s,  s,  s, -s,  s,  s,  s,  s, -s,  s,  s,  # front
        -s, -s, -s, -s,  s, -s,  s,  s, -s,  s, -s, -s,  # back
        -s,  s, -s, -s,  s,  s,  s,  s,  s,  s,  s, -s,  # top
        -s, -s, -s,  s, -s, -s,  s, -s,  s, -s, -s,  s,  # bottom
        -s, -s, -s, -s, -s,  s, -s,  s,  s, -s,  s, -s,  # left
         s, -s, -s,  s,  s, -s,  s,  s,  s,  s, -s,  s,  # right
    ]
    normals = [
        0,0,1, 0,0,1, 0,0,1, 0,0,1,
        0,0,-1, 0,0,-1, 0,0,-1, 0,0,-1,
        0,1,0, 0,1,0, 0,1,0, 0,1,0,
        0,-1,0, 0,-1,0, 0,-1,0, 0,-1,0,
        -1,0,0, -1,0,0, -1,0,0, -1,0,0,
        1,0,0, 1,0,0, 1,0,0, 1,0,0,
    ]
    indices = [
        0,1,2, 0,2,3, 4,6,5, 4,7,6,
        8,9,10, 8,10,11, 12,14,13, 12,15,14,
        16,18,17, 16,19,18, 20,21,22, 20,22,23,
    ]

    pos_bytes = b''.join(struct.pack('<3f', *positions[i:i+3]) for i in range(0, len(positions), 3))
    norm_bytes = b''.join(struct.pack('<3f', *normals[i:i+3]) for i in range(0, len(normals), 3))
    idx_bytes = b''.join(struct.pack('<H', i) for i in indices)
    # Pad to 4 bytes
    while len(idx_bytes) % 4 != 0:
        idx_bytes += b'\x00'

    bin_blob = pos_bytes + norm_bytes + idx_bytes

    gltf = {
        "asset": {"version": "2.0", "generator": "WarChessReborn-placeholder"},
        "scene": 0,
        "scenes": [{"nodes": [0]}],
        "nodes": [{"mesh": 0}],
        "meshes": [{"primitives": [{
            "attributes": {"POSITION": 0, "NORMAL": 1},
            "indices": 2,
            "material": 0,
        }]}],
        "materials": [{
            "pbrMetallicRoughness": {
                "baseColorFactor": list(color),
                "metallicFactor": 0.1,
                "roughnessFactor": 0.7,
            }
        }],
        "accessors": [
            {"bufferView": 0, "componentType": 5126, "count": 24, "type": "VEC3",
             "min": [-s, -s, -s], "max": [s, s, s]},
            {"bufferView": 1, "componentType": 5126, "count": 24, "type": "VEC3"},
            {"bufferView": 2, "componentType": 5123, "count": 36, "type": "SCALAR"},
        ],
        "bufferViews": [
            {"buffer": 0, "byteOffset": 0, "byteLength": len(pos_bytes)},
            {"buffer": 0, "byteOffset": len(pos_bytes), "byteLength": len(norm_bytes)},
            {"buffer": 0, "byteOffset": len(pos_bytes) + len(norm_bytes),
             "byteLength": len(idx_bytes)},
        ],
        "buffers": [{"byteLength": len(bin_blob)}],
    }

    gltf_json = json.dumps(gltf, separators=(',', ':')).encode('utf-8')
    # Pad JSON chunk to 4 bytes with spaces
    while len(gltf_json) % 4 != 0:
        gltf_json += b' '

    # GLB header: magic (0x46546C67), version 2, total length
    total_length = 12 + 8 + len(gltf_json) + 8 + len(bin_blob)
    header = struct.pack('<III', 0x46546C67, 2, total_length)
    json_chunk_header = struct.pack('<II', len(gltf_json), 0x4E4F534A)
    bin_chunk_header = struct.pack('<II', len(bin_blob), 0x004E4942)

    with open(path, 'wb') as f:
        f.write(header)
        f.write(json_chunk_header)
        f.write(gltf_json)
        f.write(bin_chunk_header)
        f.write(bin_blob)

    print(f"✅ Generated {path} ({total_length} bytes)")

def main():
    base = os.path.dirname(os.path.abspath(__file__))
    out_dir = os.path.normpath(os.path.join(base, "..", "androidApp", "src", "main", "assets", "models"))
    os.makedirs(out_dir, exist_ok=True)

    make_cube_glb(os.path.join(out_dir, "board_arena.glb"),
                  color=(0.92, 0.87, 0.78, 1.0), size=4.0)
    make_cube_glb(os.path.join(out_dir, "pieces.glb"),
                  color=(0.96, 0.94, 0.88, 1.0), size=0.4)
    print("\n🎨 Development placeholder geometry generated. Replace with production fantasy GLB assets before release.")

if __name__ == "__main__":
    main()
