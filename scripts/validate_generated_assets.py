#!/usr/bin/env python3
"""Structural validation for generated glTF 2.0 binary assets."""
import json
import os
import struct
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "androidApp", "src", "main", "assets", "models")
FILES = (
    "board_arena.glb", "pieces.glb",
    "arena_desert.glb", "arena_enchanted_forest.glb",
    "arena_frozen_wastes.glb", "arena_graveyard.glb",
    "arena_catacombs.glb", "arena_sky_sanctum.glb",
    "arena_jungle_sanctuaries.glb", "arena_ancient_temples.glb",
    "arena_dragon_cave.glb", "arena_volcanic_lava.glb", "arena_ruined_castle.glb",
    "effect_fire_blast.glb", "effect_ice_shield.glb",
    "effect_holy_aura.glb", "effect_shadow_veil.glb",
    "effect_target_glow.glb", "effect_impact_burst.glb",
) + tuple(
    f"piece_{side}_{kind}.glb"
    for side in ("white", "black")
    for kind in ("pawn", "rook", "knight", "bishop", "queen", "king")
) + tuple(
    f"faction_{faction}_{kind}.glb"
    for faction in (
        "celestial", "emerald", "frostborn", "royal", "stormweaver",
        "bone", "crimson", "shadow", "plague", "infernal", "white_army", "dark_army"
    )
    for kind in ("pawn", "rook", "knight", "bishop", "queen", "king")
) + ("highlight_selected.glb", "highlight_legal.glb", "highlight_last.glb")


def validate(path):
    data = open(path, "rb").read()
    assert len(data) >= 20, f"{path}: file is truncated"
    magic, version, declared_length = struct.unpack_from("<III", data, 0)
    assert magic == 0x46546C67, f"{path}: invalid GLB magic"
    assert version == 2, f"{path}: expected glTF 2.0"
    assert declared_length == len(data), f"{path}: header length mismatch"

    json_length, json_type = struct.unpack_from("<II", data, 12)
    assert json_type == 0x4E4F534A, f"{path}: missing JSON chunk"
    document = json.loads(data[20:20 + json_length].decode("utf-8").rstrip(" \\t\\r\\n"))
    bin_header = 20 + json_length
    assert bin_header + 8 <= len(data), f"{path}: missing BIN chunk header"
    bin_length, bin_type = struct.unpack_from("<II", data, bin_header)
    assert bin_type == 0x004E4942, f"{path}: missing BIN chunk"
    assert bin_header + 8 + bin_length <= len(data), f"{path}: truncated BIN chunk"
    assert document.get("asset", {}).get("version") == "2.0", f"{path}: invalid asset version"
    assert document.get("scenes"), f"{path}: no scenes"
    assert document.get("nodes"), f"{path}: no nodes"
    assert document.get("meshes"), f"{path}: no meshes"
    assert document.get("accessors"), f"{path}: no accessors"
    assert document.get("bufferViews"), f"{path}: no buffer views"

    triangle_count = 0
    is_character = os.path.basename(path).startswith(("piece_white_", "piece_black_"))
    for mesh in document["meshes"]:
        for primitive in mesh.get("primitives", []):
            attrs = primitive.get("attributes", {})
            required = ("POSITION", "NORMAL") if is_character else ("POSITION", "NORMAL", "COLOR_0")
            assert all(name in attrs for name in required), f"{path}: incomplete vertex attributes"
            if is_character:
                assert "JOINTS_0" in attrs and "WEIGHTS_0" in attrs, f"{path}: mesh is not skinned"
            for accessor_index in attrs.values():
                assert 0 <= accessor_index < len(document["accessors"]), f"{path}: invalid attribute accessor"
            index_accessor = primitive.get("indices")
            assert isinstance(index_accessor, int) and 0 <= index_accessor < len(document["accessors"]), f"{path}: invalid index accessor"
            accessor = document["accessors"][index_accessor]
            assert accessor.get("type") == "SCALAR" and accessor.get("count", 0) >= 3, f"{path}: invalid index data"
            triangle_count += accessor["count"] // 3
    minimum_triangles = 32 if os.path.basename(path).startswith("highlight_") else 100
    assert triangle_count >= minimum_triangles, f"{path}: generated geometry is unexpectedly empty"
    if is_character:
        assert document.get("skins"), f"{path}: missing skeleton skin"
        animations = document.get("animations", [])
        names = {item.get("name", "").lower() for item in animations}
        expected = {"idle", "walk", "attack", "hit", "death"}
        assert expected.issubset(names), f"{path}: missing combat clips: {sorted(expected - names)}"
        assert any("skin" in node for node in document["nodes"]), f"{path}: no node uses a skin"
        print(f"Validated rigged {os.path.basename(path)}: {len(document['skins'])} skin(s), clips={sorted(names)}, {triangle_count} triangles")
    else:
        print(f"Validated {os.path.basename(path)}: {len(data)} bytes, {len(document['nodes'])} node(s), {triangle_count} triangles")


def main():
    for name in FILES:
        path = os.path.join(ROOT, name)
        assert os.path.isfile(path), f"Missing generated asset: {path}"
        validate(path)


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print(f"3D asset validation failed: {exc}", file=sys.stderr)
        raise
