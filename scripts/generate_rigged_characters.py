#!/usr/bin/env python3
"""Build original, rigged fantasy chess combatants as animated glTF 2.0 assets.

Run with Blender: blender --background --python scripts/generate_rigged_characters.py
The 12 exported GLBs replace the earlier static placeholder figures.
"""
import bpy
import math
import os
from mathutils import Vector

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "androidApp", "src", "main", "assets", "models"))
os.makedirs(ROOT, exist_ok=True)

PALETTES = {
    "white": {
        "armor": (0.72, 0.78, 0.82, 1), "gold": (0.92, 0.62, 0.19, 1),
        "cloth": (0.12, 0.25, 0.42, 1), "dark": (0.045, 0.07, 0.11, 1),
        "skin": (0.72, 0.48, 0.32, 1), "glow": (0.30, 0.82, 1.0, 1),
        "leather": (0.20, 0.10, 0.055, 1), "bone": (0.88, 0.83, 0.69, 1)
    },
    "black": {
        "armor": (0.16, 0.18, 0.23, 1), "gold": (0.55, 0.12, 0.09, 1),
        "cloth": (0.12, 0.035, 0.055, 1), "dark": (0.025, 0.018, 0.035, 1),
        "skin": (0.30, 0.23, 0.22, 1), "glow": (0.75, 0.08, 0.035, 1),
        "leather": (0.065, 0.035, 0.045, 1), "bone": (0.74, 0.69, 0.56, 1)
    }
}
ROLE = {
    "pawn": ("Vanguard", "armored foot soldier"),
    "rook": ("Bulwark", "tower-shield heavy guardian"),
    "knight": ("Warsteed", "mounted cavalry champion"),
    "bishop": ("Hierophant", "hooded battle cleric"),
    "queen": ("Sovereign", "regal spellblade queen"),
    "king": ("High King", "crowned battlefield commander"),
}

def mat(name, rgba, metallic=0.25, roughness=0.42, emission=0.0):
    m = bpy.data.materials.new(name)
    m.diffuse_color = rgba
    m.use_nodes = True
    p = m.node_tree.nodes.get("Principled BSDF")
    p.inputs["Base Color"].default_value = rgba
    p.inputs["Metallic"].default_value = metallic
    p.inputs["Roughness"].default_value = roughness
    if emission:
        emission_color = p.inputs.get("Emission Color") or p.inputs.get("Emission")
        emission_strength = p.inputs.get("Emission Strength")
        if emission_color:
            emission_color.default_value = rgba
        if emission_strength:
            emission_strength.default_value = emission
    return m

def rig_bones(kind):
    bones = [
        ("root", (0,0,0), (0,0,.18), None),
        ("pelvis", (0,0,.78), (0,0,1.02), "root"),
        ("spine", (0,0,.98), (0,0,1.40), "pelvis"),
        ("head", (0,0,1.39), (0,0,1.78), "spine"),
        ("upper_arm.L", (-.25,0,1.34), (-.48,0,1.12), "spine"),
        ("forearm.L", (-.48,0,1.12), (-.57,0,.96), "upper_arm.L"),
        ("hand.L", (-.57,0,.96), (-.61,0,.88), "forearm.L"),
        ("upper_arm.R", (.25,0,1.34), (.48,0,1.12), "spine"),
        ("forearm.R", (.48,0,1.12), (.57,0,.96), "upper_arm.R"),
        ("hand.R", (.57,0,.96), (.61,0,.88), "forearm.R"),
        ("thigh.L", (-.14,0,.80), (-.16,0,.43), "pelvis"),
        ("shin.L", (-.16,0,.43), (-.16,0,.12), "thigh.L"),
        ("foot.L", (-.16,-.08,.12), (-.16,-.28,.08), "shin.L"),
        ("thigh.R", (.14,0,.80), (.16,0,.43), "pelvis"),
        ("shin.R", (.16,0,.43), (.16,0,.12), "thigh.R"),
        ("foot.R", (.16,-.08,.12), (.16,-.28,.08), "shin.R"),
    ]
    if kind == "knight":
        bones += [
            ("horse.body", (0,.18,.64), (0,.18,1.00), "root"),
            ("horse.neck", (0,.12,.92), (0,-.02,1.30), "horse.body"),
            ("horse.head", (0,-.02,1.28), (0,-.10,1.52), "horse.neck"),
            ("horse.front.L", (-.22,.02,.72), (-.22,-.02,.16), "horse.body"),
            ("horse.front.R", (.22,.02,.72), (.22,-.02,.16), "horse.body"),
            ("horse.back.L", (-.22,.38,.72), (-.22,.42,.16), "horse.body"),
            ("horse.back.R", (.22,.38,.72), (.22,.42,.16), "horse.body"),
        ]
    if kind == "knight":
        shifted = []
        for name, head, tail, parent in bones:
            if not name.startswith("horse."):
                head = (head[0], head[1], head[2] + .45)
                tail = (tail[0], tail[1], tail[2] + .45)
            shifted.append((name, head, tail, parent))
        bones = shifted
    return bones

def make_armature(kind):
    data = bpy.data.armatures.new("WarChessCombatRig")
    arm = bpy.data.objects.new("WarChessCombatRig", data)
    bpy.context.collection.objects.link(arm)
    bpy.context.view_layer.objects.active = arm
    arm.select_set(True)
    bpy.ops.object.mode_set(mode="EDIT")
    edit = {}
    for name, head, tail, parent in rig_bones(kind):
        b = data.edit_bones.new(name)
        b.head, b.tail = head, tail
        edit[name] = b
    for name, head, tail, parent in rig_bones(kind):
        if parent:
            edit[name].parent = edit[parent]
            edit[name].use_connect = False
    bpy.ops.object.mode_set(mode="OBJECT")
    arm.select_set(False)
    return arm

def bind(obj, arm, bone):
    obj.parent = arm
    mod = obj.modifiers.new("CombatRig", "ARMATURE")
    mod.object = arm
    group = obj.vertex_groups.new(name=bone)
    if obj.data.vertices:
        group.add(list(range(len(obj.data.vertices))), 1.0, "REPLACE")
    # Explicit vertex colors keep the asset validator and low-end fallback renderers happy.
    if hasattr(obj.data, "color_attributes") and len(obj.data.polygons):
        color = obj.data.color_attributes.new(name="Col", type="BYTE_COLOR", domain="CORNER")
        rgba = obj.active_material.diffuse_color if obj.active_material else (1,1,1,1)
        for item in color.data:
            item.color = rgba
    return obj

def primitive(kind, name, loc, scale, material, arm, bone, bevel=0.0):
    if kind == "sphere":
        bpy.ops.mesh.primitive_uv_sphere_add(segments=20, ring_count=12, location=loc)
    elif kind == "cube":
        bpy.ops.mesh.primitive_cube_add(size=1, location=loc)
    elif kind == "cylinder":
        bpy.ops.mesh.primitive_cylinder_add(vertices=16, radius=1, depth=1, location=loc)
    elif kind == "cone":
        bpy.ops.mesh.primitive_cone_add(vertices=16, radius1=1, radius2=0, depth=1, location=loc)
    elif kind == "ico":
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=2, radius=1, location=loc)
    obj = bpy.context.object
    obj.name = name
    obj.scale = scale
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    obj.data.materials.append(material)
    if bevel and kind == "cube":
        mod = obj.modifiers.new("Soft forged edges", "BEVEL")
        mod.width = bevel
        mod.segments = 3
        obj.modifiers.new("Weighted corner normals", "WEIGHTED_NORMAL")
    bind(obj, arm, bone)
    return obj

def box(name, loc, scale, material, arm, bone, bevel=.04):
    return primitive("cube", name, loc, scale, material, arm, bone, bevel)

def sphere(name, loc, scale, material, arm, bone):
    return primitive("sphere", name, loc, scale, material, arm, bone)

def cylinder(name, loc, radius, depth, material, arm, bone):
    return primitive("cylinder", name, loc, (radius, radius, depth), material, arm, bone)

def cone(name, loc, radius, depth, material, arm, bone):
    return primitive("cone", name, loc, (radius, radius, depth), material, arm, bone)

def make_humanoid(side, kind, arm, M):
    dark = side == "black"
    role_name = ROLE[kind][0]
    # The rider's lower body remains visible above the saddle on cavalry.
    if kind == "knight":
        # Warhorse body, neck, head, articulated legs and barding.
        horse = M["dark"] if dark else M["armor"]
        sphere("Warhorse torso", (0,.22,.78), (.48,.76,.42), horse, arm, "horse.body")
        sphere("Warhorse chest", (0,-.16,.83), (.43,.42,.48), M["armor"], arm, "horse.body")
        sphere("Warhorse neck", (0,-.08,1.12), (.29,.28,.52), M["dark"] if dark else M["armor"], arm, "horse.neck")
        sphere("Warhorse head", (0,-.18,1.43), (.22,.25,.30), M["bone"] if dark else M["armor"], arm, "horse.head")
        cone("Warhorse chamfron", (0,-.37,1.45), .20, .42, M["gold"], arm, "horse.head")
        for x in (-.22,.22):
            sphere("Warhorse eye", (x,-.39,1.49), (.045,.025,.04), M["glow"], arm, "horse.head")
            for y, bone in ((-.02,"horse.front.L" if x<0 else "horse.front.R"),(.42,"horse.back.L" if x<0 else "horse.back.R")):
                cylinder("Armored horse leg", (x,y,.43), .105,.62,M["dark"],arm,bone)
                cylinder("Horse greave", (x,y-.025,.22), .12,.18,M["gold"],arm,bone)
        box("Royal saddle", (0,.15,1.12), (.62,.48,.16), M["gold"],arm,"horse.body",.08)
        for z in (.72,.88):
            box("Barding plate", (0,-.02,z), (.76,.13,.16), M["gold"] if z==.88 else M["cloth"],arm,"horse.body",.05)
        # Mounted warrior torso and head.
        box("Rider cuirass", (0,.04,1.48), (.58,.34,.62), M["armor"],arm,"spine",.12)
        box("Rider waist", (0,.04,1.22), (.44,.32,.20), M["gold"],arm,"pelvis",.06)
        box("Rider mantle", (0,.23,1.48), (.62,.12,.55), M["cloth"],arm,"spine",.08)
        sphere("Rider head", (0,.01,1.91), (.22,.20,.25), M["skin"] if not dark else M["bone"],arm,"head")
    else:
        # Distinct role silhouettes.
        torso_scale = {
            "pawn":(.34,.23,.42), "rook":(.46,.31,.48), "bishop":(.33,.25,.46),
            "queen":(.34,.23,.46), "king":(.43,.29,.49)
        }[kind]
        box("Armored torso", (0,0,1.18), torso_scale, M["armor"],arm,"spine",.10)
        box("Breastplate", (0,-.205,1.22), (torso_scale[0]*.78,.045,.30), M["gold"] if kind in ("queen","king") else M["cloth"],arm,"spine",.035)
        # Layered robe/tabard and waist armor.
        box("War tabard", (0,-.03,.88), (.40,.25,.48), M["cloth"],arm,"pelvis",.055)
        box("Waist girdle", (0,-.02,.94), (.47,.29,.13), M["gold"],arm,"pelvis",.04)
        sphere("Head", (0,-.01,1.66), (.22,.20,.25), M["skin"] if not dark else M["bone"],arm,"head")
        # Eyes, brow, cheek guards and role-specific headgear.
        for x in (-.085,.085):
            sphere("Eye", (x,-.193,1.69), (.035,.022,.035), M["glow"] if dark else M["dark"],arm,"head")
        box("Brow guard", (0,-.205,1.77), (.36,.07,.07), M["gold"],arm,"head",.025)
        if kind == "pawn":
            cone("Infantry helm crest", (0,0,1.98), .15,.34,M["gold"],arm,"head")
            box("Nasal helm guard", (0,-.225,1.65), (.07,.05,.22), M["armor"],arm,"head",.02)
        elif kind == "rook":
            box("Tower helm", (0,0,1.82), (.48,.40,.20), M["dark"],arm,"head",.04)
            for x in (-.19,-.06,.06,.19):
                box("Crenellation", (x,0,1.99), (.08,.38,.17), M["gold"],arm,"head",.02)
            box("Massive tower shield", (-.62,-.06,.98), (.20,.16,.74), M["armor"],arm,"hand.L",.07)
            sphere("Shield boss", (-.62,-.155,.99), (.12,.05,.12), M["gold"],arm,"hand.L")
        elif kind == "bishop":
            cone("Cleric mitre", (0,0,1.96), .24,.50,M["cloth"],arm,"head")
            sphere("Holy relic", (0,-.25,1.28), (.10,.07,.10), M["glow"],arm,"spine")
        elif kind == "queen":
            cone("Queen crown", (0,0,1.94), .25,.30,M["gold"],arm,"head")
            for x in (-.17,-.085,0,.085,.17):
                cone("Crown point", (x,0,2.13-abs(x)*.25), .055,.25,M["gold"],arm,"head")
            box("Royal mantle", (0,.19,1.23), (.72,.12,.62), M["cloth"],arm,"spine",.10)
        elif kind == "king":
            cylinder("Royal circlet", (0,0,1.88), .25,.07,M["gold"],arm,"head")
            cone("King crown", (0,0,2.03), .23,.32,M["gold"],arm,"head")
            sphere("Crown gem", (0,-.22,1.94), (.08,.045,.10), M["glow"],arm,"head")
            box("Command mantle", (0,.20,1.22), (.78,.14,.56), M["cloth"],arm,"spine",.10)

    # Jointed limbs are separate weighted segments, so the exported skeleton can animate them.
    for side_sign, suffix in ((-1,"L"),(1,"R")):
        arm_bone = "upper_arm."+suffix
        fore_bone = "forearm."+suffix
        hand_bone = "hand."+suffix
        thigh_bone = "thigh."+suffix
        shin_bone = "shin."+suffix
        foot_bone = "foot."+suffix
        sphere("Shoulder pauldron", (side_sign*.34,-.01,1.34), (.22,.25,.22), M["gold"] if kind in ("queen","king") else M["armor"],arm,"spine")
        cylinder("Upper arm armor", (side_sign*.39,0,1.19), .12,.31,M["armor"],arm,arm_bone)
        cylinder("Forearm vambrace", (side_sign*.53,-.01,1.02), .105,.26,M["gold"],arm,fore_bone)
        sphere("Glove", (side_sign*.59,-.02,.88), (.12,.13,.12), M["dark"],arm,hand_bone)
        cylinder("Thigh armor", (side_sign*.15,0,.65), .14,.34,M["armor"],arm,thigh_bone)
        cylinder("Greave", (side_sign*.16,-.02,.34), .12,.30,M["gold"],arm,shin_bone)
        box("Boot", (side_sign*.16,-.12,.12), (.25,.42,.18), M["dark"],arm,foot_bone,.045)

    # Weapons and off-hand insignia are attached to the animated hand bones.
    if kind in ("pawn","rook","knight","king"):
        cylinder("Sword grip", (.62,-.03,.84), .045,.30,M["leather"],arm,"hand.R")
        box("Sword crossguard", (.62,-.03,1.02), (.25,.07,.06), M["gold"],arm,"hand.R",.02)
        cone("Forged sword blade", (.62,-.03,1.31), .065,.55,M["armor"],arm,"hand.R")
    elif kind == "bishop":
        cylinder("War staff", (.62,-.02,1.15), .045,.92,M["gold"],arm,"hand.R")
        torus = primitive("ico","Staff crystal",(.62,-.02,1.65),(.13,.13,.13),M["glow"],arm,"hand.R")
    elif kind == "queen":
        cylinder("Spellblade hilt", (.62,-.02,.91), .045,.25,M["gold"],arm,"hand.R")
        cone("Arcane blade", (.62,-.02,1.27), .055,.55,M["glow"],arm,"hand.R")
        sphere("Spell focus", (-.62,-.10,1.05), (.16,.12,.16), M["glow"],arm,"hand.L")
    if kind not in ("rook","queen"):
        box("Heraldic forearm shield", (-.62,-.06,.98), (.24,.13,.34), M["gold"],arm,"hand.L",.04)
    # Back cape gives a strong readable silhouette and faction identity.
    if kind in ("rook","bishop","queen","king","knight"):
        box("Battle cape", (0,.23,1.03), (.64,.09,.78), M["cloth"],arm,"spine",.08)
        box("Cape clasp", (0,.12,1.48), (.20,.08,.13), M["gold"],arm,"spine",.03)
    # Faction signature: white heraldic sun vs dark bone trophies and horn silhouettes.
    if dark:
        for x in (-.22,.22):
            cone("Bone war horn", (x,.02,1.95), .10,.34,M["bone"],arm,"head")
        for z in (.72,.88,1.04):
            box("Rib trophy", (0,-.25,z), (.28,.035,.045), M["bone"],arm,"spine",.01)
        sphere("Soul ember", (0,-.25,1.31), (.055,.025,.055), M["glow"],arm,"spine")
    else:
        sphere("Sun heraldry", (0,-.27,1.22), (.11,.035,.11), M["gold"],arm,"spine")

def make_actions(arm, kind):
    names = ("Idle","Walk","Attack","Hit","Death")
    fps = 24
    for name in names:
        bpy.context.scene.frame_set(1)
        for p in arm.pose.bones:
            p.rotation_mode = "XYZ"
            p.rotation_euler = (0,0,0)
            p.location = (0,0,0)
        action = bpy.data.actions.new(name=name)
        arm.animation_data_create()
        arm.animation_data.action = action
        frames = (1, 13, 25) if name in ("Idle","Walk","Attack") else (1, 9, 18)
        for frame in frames:
            t = (frame-1)/24.0
            for p in arm.pose.bones:
                n = p.name
                rx = ry = rz = 0.0
                if name == "Idle":
                    if n == "spine": rz = math.sin(t*math.tau)*.035
                    if n == "head": rz = math.sin(t*math.tau+.7)*.025
                    if n.startswith("upper_arm"): rx = math.sin(t*math.tau)*.025
                elif name == "Walk":
                    phase = math.sin(t*math.tau)
                    if n.startswith("thigh"): rx = phase*(.38 if n.endswith(".L") else -.38)
                    if n.startswith("shin"): rx = max(0,phase)*.34*(1 if n.endswith(".L") else -1)
                    if n.startswith("upper_arm"): rx = -phase*(.25 if n.endswith(".L") else -.25)
                    if n == "spine": rz = phase*.035
                    if n.startswith("horse.front"): rx = phase*(.30 if n.endswith(".L") else -.30)
                    if n.startswith("horse.back"): rx = -phase*(.30 if n.endswith(".L") else -.30)
                    if n == "horse.neck": rx = -.06
                elif name == "Attack":
                    swing = (0.0,.95,0.0)[frames.index(frame)]
                    if n == "upper_arm.R": rx = -swing
                    if n == "forearm.R": rx = -swing*.65
                    if n == "spine": rz = (0,.16,-.05)[frames.index(frame)]
                    if n == "head": rz = (0,-.08,0)[frames.index(frame)]
                    if n == "upper_arm.L": rx = -.12 if frame == 13 else 0
                elif name == "Hit":
                    impact = (0.0,.55,0.0)[frames.index(frame)]
                    if n == "spine": rx = impact
                    if n == "head": rx = impact*.65
                    if n.startswith("upper_arm"): rz = impact*.22
                elif name == "Death":
                    fall = (0.0,.55,1.30)[frames.index(frame)]
                    if n == "spine": rx = fall
                    if n == "head": rx = fall*.35
                    if n.startswith("thigh"): rx = -.35*frames.index(frame)
                    if n.startswith("upper_arm"): rz = .65*frames.index(frame)*(1 if n.endswith(".L") else -1)
                    if n == "root": p.location.z = -.35*frames.index(frame)
                p.rotation_euler = (rx,ry,rz)
                p.keyframe_insert(data_path="rotation_euler", frame=frame, group=n)
                if name == "Death" and n == "root":
                    p.keyframe_insert(data_path="location", frame=frame, group=n)
        arm.animation_data.action = None
        track = arm.animation_data.nla_tracks.new()
        track.name = name
        strip = track.strips.new(name, 1, action)
        strip.action_frame_start = 1
        strip.action_frame_end = frames[-1]
        strip.blend_type = "REPLACE"
        track.mute = False
    bpy.context.scene.render.fps = fps

def build(side, kind):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    palette = PALETTES[side]
    M = {key: mat(side+"_"+key, rgba, metallic=.62 if key in ("armor","gold") else .18,
                  roughness=.3 if key in ("armor","gold") else .52,
                  emission=.35 if key=="glow" else 0)
         for key,rgba in palette.items()}
    arm = make_armature(kind)
    make_humanoid(side,kind,arm,M)
    make_actions(arm,kind)
    # Fit the 1.7–2.2 m character silhouettes to the existing one-metre board tiles.
    arm.scale = (.78,.78,.78)
    # Keep rig and meshes selected; the GLB contains the full skinned hierarchy and five clips.
    bpy.ops.object.select_all(action="DESELECT")
    arm.select_set(True)
    for obj in bpy.context.scene.objects:
        if obj.type == "MESH":
            obj.select_set(True)
    bpy.context.view_layer.objects.active = arm
    filename = os.path.join(ROOT, f"piece_{side}_{kind}.glb")
    export_options = {
        "filepath": filename, "export_format": "GLB", "use_selection": True,
        "export_animations": True, "export_nla_strips": True, "export_skins": True,
        "export_materials": "EXPORT", "export_apply": True,
        "export_texcoords": False, "export_normals": True
    }
    # Blender 5 removed the legacy export_colors switch; vertex color attributes
    # are exported by the current glTF exporter without that option.
    available_options = {prop.identifier for prop in bpy.ops.export_scene.gltf.get_rna_type().properties}
    if "export_colors" in available_options:
        export_options["export_colors"] = True
    bpy.ops.export_scene.gltf(**export_options)
    print(f"Rigged {side} {kind}: {filename}")

def main():
    for side in ("white","black"):
        for kind in ("pawn","rook","knight","bishop","queen","king"):
            build(side,kind)

if __name__ == "__main__":
    main()
