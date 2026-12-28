#!/usr/bin/env python3
"""Generate a self-contained stylized fantasy chess battlefield GLB using Python stdlib.

This is deterministic procedural geometry, not cube placeholders. It creates a tiled
stone arena, raised gold trim, 32 individually shaped chess figures, and a second
pieces-only GLB. Replace these art-directed procedural meshes with authored GLBs
when production art is available.
"""
import json, math, os, struct

VERTS=[]; NORMALS=[]; COLORS=[]; INDICES=[]

def tri(a,b,c,color):
    base=len(VERTS)
    for p in (a,b,c): VERTS.append(p); COLORS.append(color)
    ux,uy,uz=(b[i]-a[i] for i in range(3))
    vx,vy,vz=(c[i]-a[i] for i in range(3))
    n=(uy*vz-uz*vy, uz*vx-ux*vz, ux*vy-uy*vx)
    ln=math.sqrt(sum(v*v for v in n)) or 1.0
    n=tuple(v/ln for v in n)
    NORMALS.extend((n,n,n)); INDICES.extend((base,base+1,base+2))

def quad(a,b,c,d,color):
    tri(a,b,c,color); tri(a,c,d,color)

def box(cx,cy,cz,sx,sy,sz,color):
    x0,x1=cx-sx/2,cx+sx/2; y0,y1=cy-sy/2,cy+sy/2; z0,z1=cz-sz/2,cz+sz/2
    quad((x0,y0,z1),(x1,y0,z1),(x1,y1,z1),(x0,y1,z1),color)
    quad((x1,y0,z0),(x0,y0,z0),(x0,y1,z0),(x1,y1,z0),color)
    quad((x0,y0,z0),(x0,y0,z1),(x0,y1,z1),(x0,y1,z0),color)
    quad((x1,y0,z1),(x1,y0,z0),(x1,y1,z0),(x1,y1,z1),color)
    quad((x0,y1,z1),(x1,y1,z1),(x1,y1,z0),(x0,y1,z0),color)
    quad((x0,y0,z0),(x1,y0,z0),(x1,y0,z1),(x0,y0,z1),color)

def cylinder(cx,cy,cz,r0,r1,h,color,segments=16):
    y0=cy-h/2; y1=cy+h/2
    for i in range(segments):
        a=2*math.pi*i/segments; b=2*math.pi*(i+1)/segments
        p0=(cx+r0*math.cos(a),y0,cz+r0*math.sin(a))
        p1=(cx+r0*math.cos(b),y0,cz+r0*math.sin(b))
        q0=(cx+r1*math.cos(a),y1,cz+r1*math.sin(a))
        q1=(cx+r1*math.cos(b),y1,cz+r1*math.sin(b))
        quad(p0,p1,q1,q0,color)
        tri((cx,y1,cz),q0,q1,color)
        tri((cx,y0,cz),p1,p0,color)

def sphere(cx,cy,cz,rx,ry,rz,color,segments=12,rings=8):
    for j in range(rings):
        p0=-math.pi/2+math.pi*j/rings; p1=-math.pi/2+math.pi*(j+1)/rings
        for i in range(segments):
            a=2*math.pi*i/segments; b=2*math.pi*(i+1)/segments
            def pt(p,t): return (cx+rx*math.cos(p)*math.cos(t),cy+ry*math.sin(p),cz+rz*math.cos(p)*math.sin(t))
            quad(pt(p0,a),pt(p0,b),pt(p1,b),pt(p1,a),color)

def shield_shape(cx,cy,cz,width,height,depth,color):
    """Five-sided heraldic shield with a raised face and real thickness."""
    outline=[
        (cx-width/2,cy+height/2,cz),
        (cx+width/2,cy+height/2,cz),
        (cx+width/2,cy-height*.12,cz),
        (cx,cy-height/2,cz),
        (cx-width/2,cy-height*.12,cz),
    ]
    front=(cx,cy,cz-depth/2)
    back=(cx,cy,cz+depth/2)
    for i in range(len(outline)):
        a=outline[i]; b=outline[(i+1)%len(outline)]
        tri(front,a,b,color)
        tri(back,b,a,color)
        quad(a,b,(b[0],b[1],cz+depth/2),(a[0],a[1],cz+depth/2),color)

def blade_y(cx,base_y,cz,width,length,thickness,color):
    """Faceted fantasy sword blade with a tapered point, aligned vertically."""
    y0=base_y; y1=base_y+length*.78; y2=base_y+length
    zf=cz-thickness/2; zb=cz+thickness/2
    bl=(cx-width/2,y0,zf); br=(cx+width/2,y0,zf)
    ml=(cx-width*.34,y1,zf); mr=(cx+width*.34,y1,zf)
    tip=(cx,y2,zf)
    blb=(cx-width/2,y0,zb); brb=(cx+width/2,y0,zb)
    mlb=(cx-width*.34,y1,zb); mrb=(cx+width*.34,y1,zb)
    tipb=(cx,y2,zb)
    quad(bl,br,mr,ml,color); tri(ml,mr,tip,color)
    quad(brb,blb,mlb,mrb,color); tri(mrb,mlb,tipb,color)
    quad(blb,bl,ml,mlb,color); quad(br,brb,mrb,mr,color)
    tri(ml,mlb,tipb,color); tri(ml,tipb,tip,color)
    tri(mr,mrb,tipb,color); tri(mr,tipb,tip,color)

def cape_panel(x,base,z,main,trim):
    """Two-sided cloth mantle, broad at the hem so it reads at board scale."""
    top_l=(x-.16,base+1.06,z+.105); top_r=(x+.16,base+1.06,z+.105)
    hem_l=(x-.29,base+.30,z+.34); hem_r=(x+.29,base+.30,z+.34)
    quad(top_l,top_r,hem_r,hem_l,main)
    quad(top_r,top_l,hem_l,hem_r,main)
    # Gold/bone edging and a central raised fold.
    box(x-.265,base+.66,z+.355,.035,.68,.025,trim)
    box(x+.265,base+.66,z+.355,.035,.68,.025,trim)
    box(x,base+.70,z+.365,.035,.66,.025,trim)

def lathe(cx,cz,base,profile,color,segments=20):
    for j in range(len(profile)-1):
        y0,r0=profile[j]; y1,r1=profile[j+1]
        for i in range(segments):
            a=2*math.pi*i/segments; b=2*math.pi*(i+1)/segments
            quad((cx+r0*math.cos(a),base+y0,cz+r0*math.sin(a)),
                 (cx+r0*math.cos(b),base+y0,cz+r0*math.sin(b)),
                 (cx+r1*math.cos(b),base+y1,cz+r1*math.sin(b)),
                 (cx+r1*math.cos(a),base+y1,cz+r1*math.sin(a)),color)


FACTIONS = {
    "celestial": ((0.86,0.78,0.57),(1.00,0.88,0.42),(0.34,0.25,0.14)),
    "emerald": ((0.16,0.43,0.29),(0.46,0.88,0.55),(0.05,0.16,0.12)),
    "frostborn": ((0.48,0.68,0.79),(0.82,0.96,1.00),(0.12,0.23,0.34)),
    "royal": ((0.52,0.31,0.15),(0.94,0.70,0.25),(0.20,0.10,0.07)),
    "stormweaver": ((0.23,0.31,0.55),(0.38,0.84,1.00),(0.07,0.10,0.24)),
    "bone": ((0.64,0.61,0.52),(0.90,0.86,0.72),(0.18,0.16,0.14)),
    "crimson": ((0.39,0.035,0.07),(0.90,0.12,0.16),(0.12,0.015,0.025)),
    "shadow": ((0.13,0.12,0.22),(0.48,0.30,0.78),(0.025,0.02,0.06)),
    "plague": ((0.27,0.34,0.12),(0.65,0.78,0.24),(0.08,0.12,0.025)),
    "infernal": ((0.25,0.035,0.035),(0.95,0.24,0.07),(0.08,0.01,0.015)),
    # Faithful baseline armies: bright human/elven host and dark undead host.
    "white_army": ((0.34,0.49,0.68),(0.88,0.88,0.82),(0.075,0.12,0.20)),
    "dark_army": ((0.20,0.075,0.085),(0.70,0.63,0.54),(0.035,0.025,0.035)),
}

def add_warrior_armor(x, base, z, main, trim, dark, kind):
    """Layered miniature armor details that read clearly at board-camera distance."""
    sphere(x,base+.69,z-.035,.205,.245,.155,main,16,10)
    sphere(x,base+.72,z-.175,.145,.19,.055,trim,14,8)
    for side in (-1,1):
        sphere(x+side*.225,base+.86,z,.135,.115,.145,trim,12,8)
        cylinder(x+side*.225,base+.79,z,.105,.105,.09,dark,10)
    sphere(x,base+1.015,z,.145,.17,.135,dark,14,9)
    box(x,base+1.035,z-.125,.20,.055,.035,trim)
    for side in (-1,1):
        sphere(x+side*.115,base+.69,z-.213,.025,.025,.022,dark,8,5)
        box(x+side*.105,base+.49,z-.015,.075,.105,.12,trim)
    box(x-.31,base+.69,z-.02,.105,.34,.22,main)
    box(x-.31,base+.69,z-.142,.075,.25,.025,trim)
    box(x+.31,base+.88,z-.015,.055,.46,.055,trim)
    box(x+.31,base+1.13,z-.015,.10,.10,.075,trim)
    box(x+.31,base+.64,z-.015,.13,.06,.10,dark)
    box(x,base+.60,z+.17,.31,.30,.10,dark)
    for side in (-1,1):
        box(x+side*.13,base+.56,z+.225,.10,.24,.055,main)


def add_humanoid_warrior(x, base, z, main, trim, dark, kind, faction=None):
    """Build a distinct fantasy combatant; knights use a mounted silhouette."""
    if kind == "knight":
        # Separate quadruped mount and rider: do not stack a human statue inside a horse.
        sphere(x,base+.72,z+.12,.34,.25,.52,main,16,10)
        sphere(x,base+.96,z-.30,.17,.27,.20,trim,14,9)
        sphere(x,base+.88,z-.47,.145,.105,.15,dark,12,7)
        box(x,base+.84,z-.565,.16,.045,.045,trim)
        for side in (-1,1):
            for fore_aft in (-1,1):
                leg_z=z+.12+fore_aft*.31
                cylinder(x+side*.22,base+.39,leg_z,.060,.045,.43,main,10)
                sphere(x+side*.22,base+.17,leg_z-.015,.075,.065,.11,trim,8,5)
        # Saddle and barding.
        box(x,base+.96,z+.04,.39,.14,.48,trim)
        box(x,base+.99,z+.04,.30,.075,.37,dark)
        # Rider torso, head, shoulders and weapon are visibly above the saddle.
        sphere(x,base+1.25,z+.02,.21,.25,.16,main,14,9)
        sphere(x,base+1.56,z-.035,.145,.18,.13,trim,14,9)
        box(x,base+1.55,z-.15,.16,.06,.035,dark)
        for side in (-1,1):
            sphere(x+side*.22,base+1.35,z+.01,.10,.11,.11,trim,9,6)
            cylinder(x+side*.30,base+1.17,z-.02,.055,.05,.27,main,8)
        # Raised sword and shield.
        box(x+.39,base+1.44,z-.02,.045,.35,.045,trim)
        box(x+.39,base+1.61,z-.02,.18,.04,.055,dark)
        shield_shape(x-.34,base+1.18,z-.10,.22,.34,.06,trim)
        if faction == "dark_army":
            # Skeletal mount: visible rib cage, spine and bone face.
            for rib in range(5):
                box(x,base+.58+rib*.075,z+.28,.42,.035,.035,trim)
            for vertebra in range(5):
                sphere(x,base+.78+vertebra*.065,z+.43,.055,.045,.055,trim,8,5)
            sphere(x,base+.91,z-.47,.15,.11,.15,trim,12,7)
            for eye in (-1,1):
                sphere(x+eye*.065,base+.94,z-.565,.025,.025,.018,(.95,.12,.025),8,5)
            for side in (-1,1):
                box(x+side*.24,base+1.08,z+.03,.05,.25,.05,dark)
        else:
            # Pegasus wings fan outward and upward from the saddle.
            for side in (-1,1):
                for feather in range(7):
                    box(x+side*(.28+feather*.045),base+1.04+feather*.095,z+.10,
                        .22,.075,.12,trim)
            for feather in range(3):
                box(x+(feather-1)*.055,base+1.72+feather*.045,z-.18,.045,.16,.045,trim)
        return
    # Boots, greaves, articulated legs and a waist make the silhouette unmistakably humanoid.
    for side in (-1, 1):
        box(x+side*.125,base+.235,z-.055,.17,.13,.29,dark)
        cylinder(x+side*.125,base+.405,z,.082,.095,.30,main,12)
        sphere(x+side*.125,base+.565,z,.105,.105,.11,trim,10,7)
        box(x+side*.125,base+.575,z-.075,.13,.12,.045,dark)
    sphere(x,base+.635,z,.19,.13,.145,dark,14,8)
    # Armored chest, breastplate and shoulder guards.
    sphere(x,base+.865,z,.235,.285,.17,main,18,12)
    sphere(x,base+.875,z-.145,.17,.205,.055,trim,16,10)
    box(x,base+.78,z-.202,.19,.12,.035,dark)
    for side in (-1,1):
        sphere(x+side*.255,base+.99,z,.145,.145,.15,trim,12,8)
        cylinder(x+side*.305,base+.785,z,.085,.075,.32,main,12)
        sphere(x+side*.31,base+.625,z-.015,.085,.105,.09,dark,10,7)
        box(x+side*.31,base+.55,z-.035,.13,.12,.17,trim)
    # Neck, head, helmet and readable face/visor.
    cylinder(x,base+1.105,z,.085,.085,.15,dark,12)
    sphere(x,base+1.285,z-.015,.155,.205,.145,trim,16,10)
    box(x,base+1.275,z-.145,.17,.075,.035,dark)
    sphere(x-.052,base+1.30,z-.176,.018,.022,.012,(.08,.055,.035),8,5)
    sphere(x+.052,base+1.30,z-.176,.018,.022,.012,(.08,.055,.035),8,5)
    # Distinct hand-held shield and weapon; both are part of the same warrior silhouette.
    box(x-.405,base+.79,z-.035,.105,.39,.19,main)
    box(x-.405,base+.79,z-.14,.065,.28,.035,trim)
    # A faceted blade, crossguard and pommel replace the crude rectangular sword.
    box(x+.405,base+.91,z-.025,.055,.20,.055,dark)
    box(x+.405,base+1.015,z-.025,.22,.045,.075,trim)
    blade_y(x+.405,base+1.03,z-.025,.105,.48,.045,trim)
    sphere(x+.405,base+.88,z-.025,.065,.065,.065,dark,10,6)
    # Segmented armor, articulated gauntlets and a cloth mantle give the fighter depth.
    box(x,base+.70,z-.222,.25,.045,.035,trim)
    box(x,base+.49,z-.185,.22,.045,.04,trim)
    for side in (-1,1):
        sphere(x+side*.31,base+.60,z-.04,.095,.105,.10,trim,10,7)
        box(x+side*.125,base+.42,z-.13,.12,.10,.045,dark)
    if kind in ("king","queen","bishop","rook"):
        cape_panel(x,base,z,dark if dark[0] < .3 else main,trim)
    # Role identity is carried by distinct armor, mount, crown and spell-focus silhouettes.
    if kind == "knight":
        # 2003-style mounted chess knight: a readable quadruped under the rider.
        sphere(x,base+.77,z+.12,.30,.25,.46,main,14,9)
        sphere(x,base+1.00,z-.245,.17,.27,.19,trim,14,9)
        sphere(x,base+.91,z-.405,.15,.105,.14,dark,12,7)
        box(x,base+.86,z-.49,.17,.045,.045,trim)
        for side in (-1,1):
            sphere(x+side*.12,base+1.20,z-.27,.045,.10,.045,trim,8,5)
            sphere(x+side*.18,base+.92,z+.03,.075,.10,.08,dark,8,5)
            for fore_aft in (-1,1):
                leg_z=z+.12+fore_aft*.27
                cylinder(x+side*.19,base+.40,leg_z,.060,.045,.46,main,8)
                sphere(x+side*.19,base+.17,leg_z-.015,.075,.065,.11,trim,8,5)
        box(x,base+.94,z+.04,.36,.15,.48,trim)
        box(x,base+1.02,z+.04,.28,.07,.36,dark)
        box(x,base+.67,z-.32,.23,.22,.07,main)
        if faction != "dark_army":
            # Raised Pegasus wings and forehead plume.
            for side in (-1,1):
                for feather in range(6):
                    box(x+side*(.25+feather*.038),base+1.00+feather*.105,z+.10,.22,.075,.12,trim)
            for feather in range(3):
                box(x+(feather-1)*.055,base+1.43+feather*.07,z-.22,.045,.22,.045,trim)
        else:
            # Skeletal mount with visible rib bars and a jagged mane.
            for rib in range(4):
                box(x,base+.70+rib*.075,z+.28,.42,.035,.035,trim)
            for spike in range(4):
                box(x+(spike-1.5)*.07,base+1.12+spike*.06,z+.02,.045,.20,.045,dark)
    elif kind == "queen":
        # Long layered royal gown over the greaves, not a narrow chess-piece stem.
        lathe(x,z,base,[(.24,.24),(.48,.30),(.78,.25),(1.00,.20)],main,16)
        cylinder(x,base+1.02,z,.22,.18,.08,trim,16)
        for side in (-1,1):
            box(x+side*.18,base+1.37,z-.01,.045,.32,.045,trim)
        sphere(x,base+1.53,z-.02,.055,.07,.055,trim,10,6)
    elif kind == "rook":
        # Heavy fortress guard: broad tower shield and crenellated helm.
        shield_shape(x-.42,base+.78,z-.17,.30,.52,.09,trim)
        shield_shape(x-.42,base+.78,z-.225,.23,.43,.035,main)
        box(x,base+1.20,z-.18,.28,.10,.045,trim)
        for side in (-1,1):
            box(x+side*.13,base+1.30,z-.17,.07,.18,.07,dark)
    elif kind == "bishop":
        # Hooded cleric and a curved crook with a luminous focal stone.
        sphere(x,base+1.25,z+.02,.23,.28,.18,dark,14,9)
        sphere(x,base+1.23,z-.17,.12,.16,.055,trim,12,8)
        box(x+.28,base+1.03,z,.045,.84,.045,dark)
        cylinder(x+.28,base+1.48,z,.12,.09,.07,trim,12)
        sphere(x+.28,base+1.57,z,.085,.10,.085,trim,10,7)
    if kind == "king":
        cylinder(x,base+1.47,z,.20,.16,.07,trim,16)
        for k in range(5):
            a=2*math.pi*k/5
            sphere(x+.16*math.cos(a),base+1.57,z+.16*math.sin(a),.04,.10,.04,trim,8,5)
        box(x,base+1.68,z,.055,.17,.055,trim)
    elif kind == "queen":
        for side in (-1,1):
            box(x+side*.17,base+1.35,z,.045,.30,.045,trim)
            sphere(x+side*.17,base+1.51,z,.045,.055,.045,trim,8,5)
    elif kind == "rook":
        cylinder(x,base+1.45,z,.19,.18,.12,trim,12)
        for k in range(4):
            a=k*math.pi/2
            box(x+.14*math.cos(a),base+1.56,z+.14*math.sin(a),.09,.15,.09,main)
    elif kind == "bishop":
        box(x,base+1.48,z,.055,.28,.055,trim)
        box(x+.20,base+1.12,z,.045,.72,.045,dark)
        sphere(x+.20,base+1.50,z,.09,.09,.09,trim,10,6)
    elif kind == "knight":
        # A forward crest and feathered shoulder fins distinguish the mounted-warrior order.
        box(x,base+1.49,z-.015,.055,.27,.055,trim)
        for side in (-1,1):
            for feather in range(3):
                box(x+side*(.30+feather*.035),base+1.02+feather*.10,z+.02,.17,.075,.11,trim)
    else:
        box(x,base+1.49,z,.045,.22,.045,trim)

def make_piece(file,rank,kind,white,faction=None):
    x=file-3.5; z=rank-3.5; base=0.16
    if faction is not None:
        main,trim,dark=FACTIONS[faction]
    else:
        main=(0.78,0.68,0.43) if white else (0.32,0.075,0.09)
        trim=(0.98,0.78,0.30) if white else (0.65,0.16,0.12)
        dark=(0.30,0.23,0.13) if white else (0.08,0.035,0.045)
    cylinder(x,base+0.07,z,0.34,0.30,0.14,dark)
    cylinder(x,base+0.15,z,0.29,0.25,0.08,trim)
    # A compact plinth remains under each miniature, but the model itself is a bipedal fighter.
    add_humanoid_warrior(x,base,z,main,trim,dark,kind,faction)

    # Army identity is deliberately restrained: readable medieval silhouettes,
    # not the unrelated elemental/faction cosmetics used by the Reborn concept.
    if faction == "white_army":
        # Allied human/elven host: bright steel, gilded heraldry and clean facial planes.
        sphere(x,base+1.20,z-.015,.17,.13,.15,trim,14,8)
        # Pointed elven ear guards and a polished brow crest.
        for side in (-1,1):
            box(x+side*.19,base+1.25,z-.02,.15,.045,.055,trim)
        box(x,base+1.18,z-.205,.16,.045,.025,dark)
        sphere(x,base+.92,z-.205,.055,.065,.025,trim,8,5)
        shield_shape(x-.405,base+.78,z-.19,.28,.46,.075,trim)
        shield_shape(x-.405,base+.78,z-.235,.21,.37,.03,main)
        # Small sunburst heraldic boss.
        sphere(x-.405,base+.80,z-.258,.075,.075,.025,trim,10,6)
        for ray in range(4):
            box(x-.405,base+.80,z-.285,.018,.20,.018,dark)

        box(x,base+1.37,z-.015,.055,.25,.055,trim)
        box(x-.39,base+.77,z-.015,.15,.38,.07,main)
        box(x-.39,base+.77,z-.06,.09,.28,.025,trim)
        sphere(x+.20,base+.90,z-.03,.055,.055,.055,(0.12,0.10,0.08),8,5)
    elif faction == "dark_army":
        # Undead host: exposed skull, hollow sockets, rib cage and jagged bone trophies.
        sphere(x,base+1.00,z-.19,.17,.19,.13,trim,14,9)
        # Brow ridge, nasal cavity and jaw teeth make the skull readable from above.
        box(x,base+1.095,z-.305,.19,.045,.025,trim)
        sphere(x,base+.91,z-.295,.105,.065,.035,trim,10,6)
        for tooth in (-2,-1,0,1,2):
            box(x+tooth*.035,base+.885,z-.33,.018,.045,.018,main)
        for side in (-1,1):
            sphere(x+side*.075,base+1.035,z-.315,.032,.04,.018,(.95,.22,.035),8,5)
            box(x+side*.24,base+1.06,z-.02,.075,.24,.075,trim)
        # Ragged bone trophies and spine plates.
        for vertebra in range(4):
            sphere(x,base+.48+vertebra*.12,z+.17,.075,.055,.07,trim,8,5)

        sphere(x-.075,base+1.035,z-.302,.035,.045,.018,dark,8,5)
        sphere(x+.075,base+1.035,z-.302,.035,.045,.018,dark,8,5)
        box(x,base+.69,z-.20,.23,.055,.025,trim)
        for rib in range(3):
            box(x,base+.48+rib*.09,z-.205,.25-rib*.025,.035,.025,trim)
        for side in (-1,1):
            box(x+side*.20,base+1.25,z-.02,.055,.26,.055,trim)
            sphere(x+side*.20,base+1.39,z-.02,.065,.07,.065,dark,8,5)

    # Individually art-directed silhouettes for the twelve reference-role models.
    # Procedural meshes are not yet skeletal-rigged or hand-animated.
    if faction == "white_army":
        if kind == "knight":
            pass  # The complete Pegasus-and-rider silhouette is built above.
        elif kind == "queen":
            # Elven Queen: long royal silhouette, swept ears and jeweled circlet.
            lathe(x,z,base,[(.22,.29),(.42,.34),(.68,.27),(.94,.20),(1.08,.17)],main,18)
            sphere(x,base+1.23,z-.04,.17,.22,.15,trim,16,10)
            for side in (-1,1):
                box(x+side*.25,base+1.23,z-.02,.22,.045,.055,trim)
                box(x+side*.12,base+1.51,z-.02,.055,.34,.055,trim)
                sphere(x+side*.12,base+1.69,z-.02,.055,.07,.055,trim,8,5)
            cylinder(x,base+1.38,z,.23,.19,.055,dark,20)
            # Original-style sorceress spell focus.
            sphere(x+.39,base+1.38,z-.08,.13,.13,.13,(.58,.22,.88),12,8)
            for ray in range(4):
                box(x+.39,base+1.38,z-.08,.025,.32,.025,(.74,.38,1.0))
        elif kind == "king":
            cylinder(x,base+1.30,z,.27,.23,.10,trim,20)
            for k in range(5):
                a=2*math.pi*k/5
                sphere(x+.22*math.cos(a),base+1.42,z+.22*math.sin(a),.055,.13,.055,trim,8,5)
            box(x,base+1.55,z,.07,.22,.07,trim)
            box(x,base+1.59,z,.22,.07,.07,trim)
        elif kind == "rook":
            cylinder(x,base+1.02,z,.28,.25,.18,trim,16)
            for k in range(8):
                a=2*math.pi*k/8
                box(x+.23*math.cos(a),base+1.15,z+.23*math.sin(a),.11,.20,.11,main)
            box(x,base+.57,z-.22,.13,.34,.035,dark)
        elif kind == "bishop":
            sphere(x,base+1.20,z,.15,.22,.14,trim,14,9)
            box(x,base+1.43,z,.08,.28,.08,trim)
            box(x+.32,base+1.00,z,.055,.86,.055,dark)
            sphere(x+.32,base+1.44,z,.12,.12,.12,trim,10,7)
        elif kind == "pawn":
            sphere(x,base+.94,z,.16,.17,.15,trim,14,8)
            box(x+.30,base+1.03,z,.045,.92,.045,dark)
            sphere(x+.30,base+1.52,z,.07,.13,.07,trim,8,5)
    elif faction == "dark_army":
        if kind == "knight":
            pass  # The complete skeletal mount-and-rider silhouette is built above.
        elif kind == "queen":
            # Dark Queen sorceress: hood, face opening and crooked staff.
            sphere(x,base+1.20,z,.23,.28,.19,dark,16,10)
            sphere(x,base+1.17,z-.18,.13,.17,.06,trim,12,8)
            box(x,base+1.47,z,.08,.34,.08,dark)
            box(x+.34,base+1.03,z,.055,1.10,.055,trim)
            box(x+.34,base+1.58,z,.34,.07,.07,trim)
            sphere(x+.34,base+1.72,z,.12,.12,.12,dark,10,6)
        elif kind == "king":
            sphere(x,base+1.20,z-.12,.18,.20,.14,trim,14,9)
            for side in (-1,1):
                box(x+side*.13,base+1.43,z-.10,.06,.30,.06,trim)
                sphere(x+side*.13,base+1.60,z-.10,.06,.08,.06,dark,8,5)
            box(x,base+1.51,z-.10,.26,.055,.07,trim)
        elif kind == "rook":
            cylinder(x,base+1.00,z,.29,.24,.20,dark,12)
            for k in range(4):
                a=k*math.pi/2
                box(x+.22*math.cos(a),base+1.18,z+.22*math.sin(a),.13,.22,.13,trim)
            for bar in (-1,0,1):
                box(x+bar*.07,base+.66,z-.245,.025,.28,.025,trim)
        elif kind == "bishop":
            sphere(x,base+1.17,z,.18,.24,.15,dark,14,9)
            box(x,base+1.44,z,.055,.31,.055,trim)
            box(x-.31,base+1.03,z,.05,.92,.05,dark)
            sphere(x-.31,base+1.50,z,.10,.11,.10,trim,8,5)
        elif kind == "pawn":
            sphere(x,base+.92,z-.17,.16,.18,.13,trim,12,8)
            for rib in range(4):
                box(x,base+.52+rib*.09,z-.22,.23-rib*.02,.035,.025,trim)
            box(x+.29,base+1.00,z,.04,.92,.04,dark)
            sphere(x+.29,base+1.48,z,.06,.11,.06,trim,8,5)

    if faction is not None and faction not in ("white_army", "dark_army"):
        # Distinct faction silhouettes and readable ornaments at board scale.
        if faction == "celestial":
            sphere(x,base+1.52,z,.31,.055,.31,trim,16,6)
            for side in (-1,1): box(x+side*.30,base+1.00,z,.10,.62,.20,trim)
        elif faction == "emerald":
            for side in (-1,1):
                sphere(x+side*.20,base+1.18,z,.12,.34,.12,trim,10,7)
                sphere(x+side*.27,base+1.43,z,.10,.12,.10,main,10,6)
        elif faction == "frostborn":
            for side in (-1,1):
                box(x+side*.22,base+1.18,z,.10,.58,.10,trim)
                box(x+side*.22,base+1.42,z,.24,.10,.10,trim)
        elif faction == "royal":
            cylinder(x,base+1.42,z,.31,.24,.10,trim,12)
            for k in range(5):
                a=2*math.pi*k/5
                sphere(x+.24*math.cos(a),base+1.53,z+.24*math.sin(a),.07,.12,.07,trim,8,5)
        elif faction == "stormweaver":
            for side in (-1,1):
                sphere(x+side*.29,base+1.08,z,.12,.12,.12,trim,10,6)
                box(x+side*.25,base+1.38,z,.07,.45,.07,trim)
        elif faction == "bone":
            for side in (-1,1):
                box(x+side*.23,base+1.20,z,.09,.48,.09,trim)
                sphere(x+side*.23,base+1.46,z,.09,.09,.09,main,8,5)
        elif faction == "crimson":
            for side in (-1,1):
                box(x+side*.19,base+1.35,z-.05,.10,.42,.10,trim)
                sphere(x+side*.19,base+1.57,z-.05,.08,.08,.08,trim,8,5)
        elif faction == "shadow":
            sphere(x,base+1.20,z,.34,.48,.12,dark,12,8)
            box(x,base+1.62,z,.08,.34,.08,trim)
        elif faction == "plague":
            for side in (-1,1):
                sphere(x+side*.22,base+1.10,z,.13,.22,.13,trim,10,6)
                sphere(x+side*.22,base+1.35,z,.08,.08,.08,main,8,5)
        elif faction == "infernal":
            for side in (-1,1):
                box(x+side*.19,base+1.39,z-.04,.09,.40,.09,trim)
                sphere(x+side*.19,base+1.60,z-.04,.08,.09,.08,trim,8,5)

    add_feature_animation_finish(x, base, z, main, trim, dark, kind, faction)

def add_feature_animation_finish(x, base, z, main, trim, dark, kind, faction):
    """Add expressive, rounded feature-animation character cues to each chess fighter.

    This is original procedural geometry with readable silhouettes, not a copied
    studio character or a rigged production asset.
    """
    mounted = kind == "knight"
    head_y = base + (1.56 if mounted else 1.285)
    face_z = z - (0.18 if mounted else 0.17)
    # Softer, slightly oversized head and rounded shoulder armor.
    sphere(x, head_y, z-.035, .185 if not mounted else .17, .225 if not mounted else .18, .16, trim, 18, 12)
    for side in (-1, 1):
        sphere(x+side*.255, base+.98 if not mounted else base+1.35, z, .155, .155, .16, trim, 14, 9)
        sphere(x+side*.065, head_y+.005, face_z-.018, .046, .052, .025,
               (0.96,.91,.78) if faction != "dark_army" else (.10,.055,.045), 12, 8)
        iris = (.12,.48,.92) if faction == "white_army" else (.95,.20,.035)
        sphere(x+side*.065, head_y+.005, face_z-.040, .024, .030, .014, iris, 10, 7)
        sphere(x+side*.065, head_y+.018, face_z-.052, .010, .013, .008, (1,1,1), 8, 5)
    # Expressive brows and a tiny sculpted nose/mouth line.
    for side in (-1, 1):
        box(x+side*.064, head_y+.075, face_z-.01, .095, .022, .025, dark)
    sphere(x, head_y-.055, face_z-.025, .028, .038, .026, main, 10, 7)
    box(x, head_y-.125, face_z-.012, .075, .018, .018, dark)
    if faction == "white_army":
        # Elven ears, polished hair/helmet crest and a bright heraldic chest badge.
        for side in (-1, 1):
            box(x+side*.205, head_y+.015, z-.02, .15, .055, .045, trim)
            sphere(x+side*.12, head_y+.17, z-.015, .065, .075, .065, dark, 10, 7)
        sphere(x, base+.86, z-.205, .075, .085, .035, (1.0,.78,.22), 10, 7)
    elif faction == "dark_army":
        # Rounded bone brow, cheek plates and horn tips make the undead readable.
        for side in (-1, 1):
            sphere(x+side*.115, head_y-.075, face_z-.005, .045, .055, .035, trim, 10, 7)
            box(x+side*.12, head_y+.18, z-.015, .055, .20, .055, dark)
        sphere(x, head_y-.16, face_z-.005, .07, .035, .035, trim, 10, 6)
    # Broad cloth/armor accents break the repeated toy-soldier silhouette.
    if kind in ("king", "queen"):
        sphere(x, base+1.58, z+.015, .20, .065, .19, trim, 16, 8)
    elif kind == "bishop":
        sphere(x, base+1.42, z+.01, .20, .18, .17, dark, 14, 9)
        sphere(x, base+1.59, z-.015, .07, .075, .07, trim, 10, 7)
    elif kind == "rook":
        box(x, base+1.25, z-.02, .36, .12, .32, trim)
    elif kind == "pawn":
        sphere(x, base+1.45, z, .11, .13, .11, trim, 12, 8)
    # Weapon gems provide a small, readable color focal point.
    glow = (.25,.78,1.0) if faction == "white_army" else (1.0,.16,.045)
    sphere(x+.405, base+1.10, z-.075, .045, .055, .035, glow, 10, 7)

def write_glb(path):
    if not VERTS: raise RuntimeError("empty geometry")
    pos=b''.join(struct.pack('<3f',*p) for p in VERTS)
    nor=b''.join(struct.pack('<3f',*p) for p in NORMALS)
    col=b''.join(struct.pack('<4B',*(max(0,min(255,int(c*255))) for c in (*rgb,1.0))) for rgb in COLORS)
    idx=b''.join(struct.pack('<I',i) for i in INDICES)
    while len(idx)%4: idx+=b'\0'
    blob=pos+nor+col+idx
    xs=[p[0] for p in VERTS]; ys=[p[1] for p in VERTS]; zs=[p[2] for p in VERTS]
    views=[]; offset=0
    for data,target in ((pos,34962),(nor,34962),(col,34962),(idx,34963)):
        views.append({"buffer":0,"byteOffset":offset,"byteLength":len(data),"target":target}); offset+=len(data)
    gltf={"asset":{"version":"2.0","generator":"WarChessReborn-ProceduralFantasyArena"},
      "scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"name":"FantasyBattlefield","mesh":0}],
      "meshes":[{"name":"ArenaAndArmies","primitives":[{"attributes":{"POSITION":0,"NORMAL":1,"COLOR_0":2},"indices":3,"material":0}]}],
      "materials":[{"name":"PBRFactionMaterials","pbrMetallicRoughness":{"baseColorFactor":[1,1,1,1],"metallicFactor":0.32,"roughnessFactor":0.48}}],
      "accessors":[
       {"bufferView":0,"componentType":5126,"count":len(VERTS),"type":"VEC3","min":[min(xs),min(ys),min(zs)],"max":[max(xs),max(ys),max(zs)]},
       {"bufferView":1,"componentType":5126,"count":len(NORMALS),"type":"VEC3"},
       {"bufferView":2,"componentType":5121,"normalized":True,"count":len(COLORS),"type":"VEC4"},
       {"bufferView":3,"componentType":5125,"count":len(INDICES),"type":"SCALAR"}],
      "bufferViews":views,"buffers":[{"byteLength":len(blob)}]}
    js=json.dumps(gltf,separators=(',',':')).encode()
    while len(js)%4: js+=b' '
    total=12+8+len(js)+8+len(blob)
    with open(path,'wb') as f:
        f.write(struct.pack('<III',0x46546C67,2,total))
        f.write(struct.pack('<II',len(js),0x4E4F534A)); f.write(js)
        f.write(struct.pack('<II',len(blob),0x004E4942)); f.write(blob)
    print(f"Generated {path}: {total} bytes, {len(VERTS)} vertices")


def dark_stone(name):
    return {
        "desert":(.18,.105,.055), "enchanted_forest":(.035,.09,.065),
        "frozen_wastes":(.055,.105,.17), "graveyard":(.055,.055,.07),
        "catacombs":(.045,.035,.03), "sky_sanctum":(.09,.10,.16), "jungle_sanctuaries":(.035,.12,.075), "ancient_temples":(.18,.14,.09), "dragon_cave":(.11,.055,.035), "volcanic_lava":(.20,.045,.018), "ruined_castle":(.12,.12,.14)
    }.get(name,(.08,.08,.09))

def make_biome_arena(out, name, floor_color, tile_a, tile_b, accent):
    """Build a broad fantasy battlefield with an integrated 8x8 stone/sand board.

    The board is part of the landscape rather than a chessboard perched on a
    thick pedestal. Environmental silhouettes stay beyond the playable squares.
    """
    global VERTS,NORMALS,COLORS,INDICES
    VERTS=[]; NORMALS=[]; COLORS=[]; INDICES=[]

    ground = dark_stone(name)
    # Continuous terrain apron surrounding the 8x8 battlefield.
    box(0,-.08,0,30.2,.22,30.2,floor_color)
    box(0,.035,0,29.9,.035,29.9,ground)

    # Natural terrain patches around the perimeter; keep the playable 8x8 clear.
    for sx,sz,scale in [(-6.0,-5.7,1.0),(6.1,-5.9,.82),(-6.2,5.8,.9),(6.0,5.9,1.1)]:
        sphere(sx,.02,sz,1.55*scale,.10,.95*scale,tile_b,14,6)
    for sx,sz in [(-5.4,-3.9),(5.5,-4.1),(-5.6,4.0),(5.4,4.2)]:
        sphere(sx,.035,sz,.55,.12,.48,accent,12,6)

    # Low, integrated foundation and a narrow carved perimeter — no tall chess plinth.
    box(0,.105,0,8.28,.16,8.28,ground)
    box(0,.19,0,8.16,.045,8.16,accent)
    for rank in range(8):
        for file in range(8):
            x=file-3.5; z=rank-3.5
            color=tile_a if (rank+file)%2==0 else tile_b
            # Thin dark grout under each tile, then a broad beveled-looking slab.
            box(x,.235,z,.992,.075,.992,ground)
            box(x,.273,z,.972,.055,.972,color)
            # Tiny corner studs add the carved stonework seen in the original arenas.
            if (rank+file)%3==0:
                for dx in (-.43,.43):
                    for dz in (-.43,.43):
                        sphere(x+dx,.304,z+dz,.018,.012,.018,accent,6,4)

    # Fine boundary rails, almost flush with the terrain.
    for sign in (-1,1):
        box(0,.235,sign*4.09,8.24,.10,.075,accent)
        box(sign*4.09,.235,0,.075,.10,8.24,accent)

    # Environmental set dressing: landmarks sit outside the legal squares.
    for side in (-1,1):
        for lane in (-1,1):
            px=side*5.65
            pz=lane*5.55
            if name in ("enchanted_forest","jungle_sanctuaries"):
                cylinder(px,.72,pz,.22,.15,1.40,ground,10)
                sphere(px,1.55,pz,.72,.72,.72,accent,12,8)
                sphere(px-.30,1.38,pz-.18,.40,.42,.40,tile_a,10,7)
                for vine in (-1,1):
                    box(px+vine*.36,.95,pz,.045,.95,.045,tile_b)
            elif name in ("frozen_wastes",):
                for shard in (-1,0,1):
                    box(px+shard*.20,.65+abs(shard)*.13,pz,.12,1.25+abs(shard)*.26,.14,tile_a)
                sphere(px,1.45,pz,.30,.34,.30,accent,10,7)
            elif name in ("graveyard","catacombs"):
                box(px,.64,pz,.48,1.18,.18,accent)
                sphere(px,.99,pz,.22,.18,.12,tile_a,10,6)
                box(px,.70,pz-.105,.09,.48,.035,tile_b)
                if name=="catacombs":
                    box(px-.40,1.10,pz,.16,2.1,.16,ground)
                    box(px+.40,1.10,pz,.16,2.1,.16,ground)
                    box(px,2.10,pz,.95,.16,.18,accent)
            elif name=="desert":
                # Weathered sandstone obelisks and eroded rock stacks.
                box(px,.72,pz,.38,1.45,.38,accent)
                sphere(px,1.53,pz,.38,.20,.38,tile_a,12,7)
                box(px+.22,.50,pz,.42,.20,.36,ground)
                cylinder(px-.42,.46,pz+.30,.18,.12,.82,tile_b,8)
            elif name=="ancient_temples":
                box(px,.95,pz,.42,1.95,.42,accent)
                box(px,1.98,pz,.72,.16,.72,tile_b)
                sphere(px,2.18,pz,.20,.20,.20,tile_a,10,7)
            elif name=="dragon_cave":
                box(px,.82,pz,.38,1.55,.38,ground)
                for horn in (-1,1):
                    box(px+horn*.18,1.62,pz,.09,.75,.09,accent)
                sphere(px,1.22,pz-.25,.30,.20,.25,tile_a,10,6)
            elif name=="volcanic_lava":
                cylinder(px,.82,pz,.32,.20,1.55,ground,8)
                sphere(px,1.67,pz,.29,.38,.29,accent,10,7)
                box(px,1.38,pz,.13,.72,.13,tile_a)
            elif name=="ruined_castle":
                box(px,.90,pz,.58,1.78,.52,accent)
                box(px+.20,1.90,pz,.18,.40,.18,tile_b)
                box(px-.20,1.90,pz,.18,.40,.18,tile_b)
                box(px,1.00,pz-.28,.18,.60,.04,ground)
            else:
                cylinder(px,.95,pz,.22,.14,1.90,accent,8)
                sphere(px,1.98,pz,.24,.30,.24,tile_a,12,8)

    # Distant biome-specific silhouettes create a horizon around the board.
    for side in (-1,1):
        for lane in (-1,1):
            px=side*6.75
            pz=lane*2.35
            if name=="desert":
                sphere(px,.12,pz,1.35,.20,1.05,accent,12,6)
                box(px+.48,.68,pz,.16,1.25,.16,ground)
            elif name in ("enchanted_forest","jungle_sanctuaries"):
                cylinder(px,1.15,pz,.28,.18,2.25,ground,10)
                sphere(px,2.30,pz,.92,.78,.92,accent,14,8)
                sphere(px-.38,2.05,pz-.24,.55,.52,.55,tile_a,10,7)
            elif name=="frozen_wastes":
                for shard in (-1,0,1):
                    box(px+shard*.22,1.0+abs(shard)*.22,pz,.13,1.8+abs(shard)*.35,.15,tile_a)
            elif name=="graveyard":
                box(px,.78,pz,.52,1.35,.18,accent)
                sphere(px,1.20,pz,.25,.20,.12,tile_a,10,6)
            elif name=="catacombs":
                box(px,.95,pz,.20,1.9,.20,accent)
                box(px,1.92,pz,.78,.18,.20,ground)
            elif name=="ancient_temples":
                box(px,1.05,pz,.52,2.1,.52,accent)
                box(px,2.15,pz,.82,.18,.82,tile_b)
            elif name=="dragon_cave":
                box(px,.80,pz,.28,1.6,.28,ground)
                sphere(px,1.60,pz,.42,.36,.42,accent,10,7)
            elif name=="volcanic_lava":
                cylinder(px,1.0,pz,.35,.18,2.0,ground,8)
                sphere(px,2.05,pz,.35,.42,.35,accent,10,7)
            elif name=="ruined_castle":
                box(px,1.0,pz,.62,2.0,.48,accent)
                for crenel in (-1,0,1):
                    box(px+crenel*.20,2.12,pz,.12,.28,.14,tile_b)
            else:
                cylinder(px,1.05,pz,.22,.14,2.1,accent,8)
                sphere(px,2.15,pz,.25,.32,.25,tile_a,12,8)

    # Broken stones, glowing mineral seams and small perimeter markers.
    for sign in (-1,1):
        for pos in (-3.9,-1.3,1.3,3.9):
            sphere(sign*4.72,.13,pos,.20,.12,.25,accent,8,5)
            box(sign*4.52,.11,pos,.28,.08,.12,ground)
    write_glb(os.path.join(out,"arena_"+name+".glb"))

def make_combat_effect(out, name, color, secondary):
    global VERTS,NORMALS,COLORS,INDICES
    VERTS=[]; NORMALS=[]; COLORS=[]; INDICES=[]
    if name in ("fire_blast","impact_burst"):
        for k in range(12):
            a=2*math.pi*k/12
            x=.32*math.cos(a); z=.32*math.sin(a)
            box(x,.16,z,.12,.42,.12,color)
            sphere(x*1.35,.20,z*1.35,.10,.10,.10,secondary,8,5)
        cylinder(0,.05,0,.48,.38,.08,secondary,24)
    elif name=="ice_shield":
        cylinder(0,.10,0,.48,.48,.10,color,24)
        for k in range(8):
            a=2*math.pi*k/8
            x=.38*math.cos(a); z=.38*math.sin(a)
            box(x,.34,z,.10,.58,.10,secondary)
    elif name=="holy_aura":
        cylinder(0,.05,0,.48,.48,.035,color,32)
        sphere(0,.20,0,.34,.12,.34,secondary,16,8)
    elif name=="shadow_veil":
        cylinder(0,.06,0,.46,.32,.08,color,24)
        for k in range(8):
            a=2*math.pi*k/8
            sphere(.30*math.cos(a),.25,.30*math.sin(a),.14,.28,.14,secondary,10,6)
    else:
        cylinder(0,.04,0,.46,.46,.05,color,32)
        for k in range(8):
            a=2*math.pi*k/8
            box(.42*math.cos(a),.05,.42*math.sin(a),.10,.08,.10,secondary)
    write_glb(os.path.join(out,"effect_"+name+".glb"))

def main():
    global VERTS,NORMALS,COLORS,INDICES
    out=os.path.join(os.path.dirname(os.path.abspath(__file__)),"..","androidApp","src","main","assets","models")
    os.makedirs(out,exist_ok=True)
    # A raised dark-stone platform with 64 individually colored inset squares.
    box(0,0,0,8.7,.28,8.7,(.10,.105,.13))
    box(0,.15,0,8.25,.12,8.25,(.34,.24,.15))
    for rank in range(8):
        for file in range(8):
            color=(.67,.57,.40) if (rank+file)%2==0 else (.19,.22,.27)
            box(file-3.5,.24,rank-3.5,.985,.08,.985,color)
    # Perimeter rails and corner pylons.
    for sign in (-1,1):
        box(0,.34,sign*4.12,8.45,.22,.18,(.60,.39,.15))
        box(sign*4.12,.34,0,.18,.22,8.45,(.60,.39,.15))
        for p in (-3.8,3.8):
            box(sign*4.05,.72,p,.22,.75,.22,(.24,.17,.14))
            sphere(sign*4.05,1.16,p,.16,.17,.16,(.95,.52,.16),10,6)
    # Keep the arena mesh independent from all chess figures.
    write_glb(os.path.join(out,"board_arena.glb"))

    # Six complete biome arena variants, each with a distinct palette and landmarks.
    make_biome_arena(out,"desert",(.30,.19,.10),(.78,.59,.32),(.39,.27,.17),(.80,.48,.17))
    make_biome_arena(out,"enchanted_forest",(.05,.13,.10),(.31,.48,.28),(.10,.23,.17),(.45,.67,.29))
    make_biome_arena(out,"frozen_wastes",(.12,.20,.29),(.67,.81,.91),(.25,.39,.53),(.47,.80,.96))
    make_biome_arena(out,"graveyard",(.10,.10,.13),(.40,.39,.39),(.17,.18,.21),(.50,.45,.43))
    make_biome_arena(out,"catacombs",(.08,.07,.08),(.34,.26,.22),(.14,.12,.13),(.62,.32,.17))
    make_biome_arena(out,"sky_sanctum",(.17,.18,.28),(.76,.72,.59),(.34,.39,.50),(.94,.73,.32))
    # Five reconstructed environments expand the selectable arena rotation to eleven.
    make_biome_arena(out,"jungle_sanctuaries",(.035,.12,.075),(.28,.43,.22),(.08,.20,.12),(.42,.63,.24))
    make_biome_arena(out,"ancient_temples",(.20,.15,.09),(.70,.56,.34),(.34,.25,.15),(.86,.68,.34))
    make_biome_arena(out,"dragon_cave",(.10,.055,.035),(.34,.22,.16),(.12,.08,.07),(.72,.22,.08))
    make_biome_arena(out,"volcanic_lava",(.16,.035,.012),(.38,.12,.045),(.12,.035,.025),(.98,.24,.025))
    make_biome_arena(out,"ruined_castle",(.12,.12,.14),(.48,.46,.42),(.22,.23,.25),(.68,.56,.34))
    # Keep a production-ready default arena asset at the established runtime path.
    import shutil
    shutil.copyfile(os.path.join(out,"arena_sky_sanctum.glb"),os.path.join(out,"board_arena.glb"))
    # Elemental combat meshes are authored as reusable board-space VFX assets.
    make_combat_effect(out,"fire_blast",(.95,.18,.035),(1.0,.62,.08))
    make_combat_effect(out,"ice_shield",(.18,.65,.95),(.76,.95,1.0))
    make_combat_effect(out,"holy_aura",(1.0,.75,.18),(1.0,.94,.62))
    make_combat_effect(out,"shadow_veil",(.10,.06,.18),(.48,.18,.78))
    make_combat_effect(out,"target_glow",(.08,.88,.68),(.62,1.0,.88))
    make_combat_effect(out,"impact_burst",(.95,.40,.08),(1.0,.82,.32))

    # Export twelve reusable, origin-centred models. Android creates one Filament
    # instance per live chess piece, so every figure can move independently.
    for white in (True, False):
        for kind in ("pawn", "rook", "knight", "bishop", "queen", "king"):
            VERTS=[]; NORMALS=[]; COLORS=[]; INDICES=[]
            make_piece(3.5,3.5,kind,white)
            side="white" if white else "black"
            write_glb(os.path.join(out,f"piece_{side}_{kind}.glb"))

    # Thin, high-contrast square frames for selection, legal moves and last-move feedback.
    for name,color in (
        ("highlight_selected", (1.0, 0.72, 0.16)),
        ("highlight_legal", (0.12, 0.88, 0.68)),
        ("highlight_last", (0.28, 0.72, 1.0)),
    ):
        VERTS=[]; NORMALS=[]; COLORS=[]; INDICES=[]
        thickness=0.035
        box(0.0,0.008,-0.46,0.92,0.016,thickness,color)
        box(0.0,0.008,0.46,0.92,0.016,thickness,color)
        box(-0.46,0.008,0.0,thickness,0.016,0.92,color)
        box(0.46,0.008,0.0,thickness,0.016,0.92,color)
        write_glb(os.path.join(out,name+".glb"))
    # Legacy Reborn faction assets are retained for compatibility; the faithful game UI uses only the two armies below.
    for faction in FACTIONS:
        for kind in ("pawn", "rook", "knight", "bishop", "queen", "king"):
            VERTS=[]; NORMALS=[]; COLORS=[]; INDICES=[]
            make_piece(3.5,3.5,kind,faction in ("celestial","emerald","frostborn","royal","stormweaver"),faction)
            write_glb(os.path.join(out,"faction_"+faction+"_"+kind+".glb"))
    for kind in ("pawn", "rook", "knight", "bishop", "queen", "king"):
        VERTS=[]; NORMALS=[]; COLORS=[]; INDICES=[]
        make_piece(3.5,3.5,kind,True,"celestial")
        write_glb(os.path.join(out,"piece_white_"+kind+".glb"))
        VERTS=[]; NORMALS=[]; COLORS=[]; INDICES=[]
        make_piece(3.5,3.5,kind,False,"infernal")
        write_glb(os.path.join(out,"piece_black_"+kind+".glb"))
    # Compatibility bundle retained for existing asset validation / tooling.
    VERTS=[]; NORMALS=[]; COLORS=[]; INDICES=[]
    order=["rook","knight","bishop","queen","king","bishop","knight","rook"]
    for f in range(8):
        make_piece(f,0,order[f],True); make_piece(f,1,"pawn",True)
        make_piece(f,6,"pawn",False); make_piece(f,7,order[f],False)
    write_glb(os.path.join(out,"pieces.glb"))

if __name__=="__main__": main()
