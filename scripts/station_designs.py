"""Cube layouts for the four stations (second pass: slimmer, finer parts, a few angled pieces).

Front is -Z (north). Each cube is C(name, from, to, material, **opts). Options:
  top=<material>          material of the up face
  mats={"n": <material>}  per-face override (n s e w u)
  rot=("x"|"y"|"z", angle, (ox, oy, oz))  one-axis rotation, angle a multiple of 22.5 up to 45
"""


def C(name, a, b, mat, **opts):
    return dict(name=name, **{"from": list(a), "to": list(b)}, mat=mat, **opts)


def box(name, cx, cz, y0, y1, half, mat, **opts):
    """A square post centered at (cx, cz)."""
    return C(name, (cx - half, y0, cz - half), (cx + half, y1, cz + half), mat, **opts)


STATIONS = {}

# ------------------------------------------------------------------ forging anvil
# Just an anvil, standing on the floor, horn pointing east.
def _anvil():
    cubes = [
        C("foot_base", (1.8, 0, 3.6), (10.2, 1.2, 12.4), "anvil_dark"),
        C("foot_edge", (2.3, 1.2, 4.1), (9.7, 1.8, 11.9), "anvil_dark"),
    ]
    # waist: a concave profile in 0.8 slices
    y = 1.8
    n = 0
    while y < 7.8 - 1e-6:
        t = (y - 1.8) / 6.0
        hx = 2.0 + 3.6 * (t - 0.4) ** 2 + 0.2
        hz = 2.1 + 4.2 * (t - 0.4) ** 2 + 0.3
        cubes.append(C(f"waist_{n}", (round(6.0 - hx, 2), round(y, 2), round(8.0 - hz, 2)), (round(6.0 + hx, 2), round(y + 0.8, 2), round(8.0 + hz, 2)), "anvil_smooth"))
        y += 0.8
        n += 1
    cubes += [
        C("body", (2.2, 7.8, 4.2), (10.0, 9.8, 11.8), "anvil_dark"),
        C("body_band", (1.9, 9.2, 4.0), (10.3, 9.9, 12.0), "anvil_dark"),
        C("face", (1.4, 9.9, 4.2), (10.2, 11.7, 11.8), "anvil_dark", top="anvil_steel"),
        C("face_plate", (1.6, 11.7, 4.5), (10.2, 12.1, 11.5), "anvil_steel", top="anvil_steel"),
        C("heel", (0.4, 10.2, 5.4), (1.4, 11.8, 10.6), "anvil_dark"),
        C("heel_cap", (0.2, 10.6, 6.0), (0.4, 11.6, 10.0), "anvil_dark"),
    ]
    # horn: eight slices narrowing in width, rising underneath, top sloping very slightly down
    for k in range(8):
        x0 = 10.2 + 0.74 * k
        hw = 3.0 - 0.34 * k
        bottom = 9.9 + 0.012 * k * k * 10 * 0.1 + 0.26 * k
        top = 12.1 - 0.05 * k
        cubes.append(C(f"horn_{k}", (round(x0, 2), round(min(bottom, top - 0.5), 2), round(8.0 - hw, 2)),
                       (round(min(16, x0 + 0.78), 2), round(top, 2), round(8.0 + hw, 2)), "anvil_smooth", top="anvil_steel"))
    cubes += [
        C("hardy_hole", (2.6, 12.1, 7.4), (3.8, 12.15, 8.6), "blackiron", mats={"u": "blackiron"}),
        C("pritchel_hole", (4.6, 12.1, 7.7), (5.2, 12.15, 8.3), "blackiron", mats={"u": "blackiron"}),
        C("cutting_table", (7.6, 12.1, 4.5), (9.9, 12.35, 5.7), "anvil_steel", top="anvil_steel"),
    ]
    return cubes


STATIONS["forging_anvil"] = _anvil()

# ------------------------------------------------------------------ sewing machine
# A treadle machine: slim cast-iron stand, narrow wooden top, machine with an arm, a hand wheel, thread and cloth.
STATIONS["sewing_machine"] = [
    # cast iron side frames
    C("frame_l_leg_f", (1.6, 0.0, 3), (2.8, 8.8, 4.2), "blackiron"),
    C("frame_l_leg_b", (1.6, 0.0, 11.8), (2.8, 8.8, 13), "blackiron"),
    C("frame_l_foot", (1.2, 0.0, 2.6), (3.2, 0.68, 13.4), "blackiron"),
    C("frame_l_bar", (1.8, 4.23, 4.2), (2.6, 4.91, 11.8), "blackiron"),
    C("frame_l_scroll", (1.7, 6.6, 4.2), (2.7, 7.11, 11.8), "brass"),
    C("frame_r_leg_f", (13.2, 0.0, 3), (14.4, 8.8, 4.2), "blackiron"),
    C("frame_r_leg_b", (13.2, 0.0, 11.8), (14.4, 8.8, 13), "blackiron"),
    C("frame_r_foot", (12.8, 0.0, 2.6), (14.8, 0.68, 13.4), "blackiron"),
    C("frame_r_bar", (13.4, 4.23, 4.2), (14.2, 4.91, 11.8), "blackiron"),
    C("frame_r_scroll", (13.3, 6.6, 4.2), (14.3, 7.11, 11.8), "brass"),
    # treadle: slanted plate and a rod up to the wheel
    C("treadle_axle", (2.6, 1.02, 7.6), (13.4, 1.52, 8.4), "steel"),
    C("treadle_plate", (4.2, 1.18, 4.4), (11.8, 1.69, 11.6), "blackiron", rot=("x", 22.5, (8, 1.44, 8))),
    C("belt", (13.2, 1.69, 7.8), (13.7, 10.66, 8.2), "leather"),
    # top
    C("top", (0.4, 8.8, 2), (15.6, 9.81, 14), "wood", top="wood"),
    C("top_edge", (0.2, 8.8, 1.8), (15.8, 9.22, 14.2), "wood_dark"),
    C("drawer", (4.6, 7.78, 2.1), (11.4, 8.8, 2.5), "wood_dark"),
    C("drawer_knob", (7.4, 8.04, 1.8), (8.6, 8.54, 2.1), "brass"),
    # machine: bed, bobbin plate, pillar, arm, head
    C("bed", (3.4, 9.8, 4.6), (13.4, 10.78, 11.4), "blackiron", top="blackiron"),
    C("bed_end", (13.4, 9.8, 5.2), (14.1, 10.64, 10.8), "blackiron"),
    C("stitch_plate", (3.8, 10.78, 6.4), (7.2, 10.92, 9.6), "steel"),
    C("bobbin_cover", (8.0, 10.78, 5.2), (10.6, 10.99, 7.4), "steel"),
    C("pillar", (11.0, 10.78, 6.6), (13.0, 14.3, 9.4), "blackiron"),
    C("arm", (4.2, 12.8, 6.7), (13.0, 14.6, 9.3), "blackiron"),
    C("arm_curve", (4.7, 14.6, 7.0), (12.5, 15.4, 9.0), "blackiron"),
    C("arm_stripe", (4.2, 13.5, 6.5), (13.0, 13.9, 6.7), "brass"),
    C("head", (3.7, 11.4, 6.9), (5.7, 14.6, 9.1), "blackiron"),
    C("head_face", (3.7, 11.8, 6.7), (5.7, 13.6, 6.9), "steel"),
    C("needle_bar", (4.3, 10.9, 7.7), (4.9, 12.2, 8.3), "steel"),
    C("needle", (4.5, 10.8, 7.9), (4.7, 11.6, 8.1), "steel"),
    C("presser_bar", (5.0, 11.0, 7.7), (5.5, 13.4, 8.3), "steel"),
    C("presser_foot", (4.9, 10.8, 6.9), (6.0, 11.2, 9.1), "steel"),
    C("tension_dial", (7.6, 13.4, 6.3), (8.8, 14.2, 6.7), "brass"),
    C("thread_guide", (5.8, 15.4, 7.6), (6.2, 15.9, 8.4), "steel"),
    C("spool_pin", (9.0, 15.4, 7.7), (9.4, 15.9, 8.3), "steel"),
    C("spool", (8.5, 15.4, 7.2), (9.9, 15.96, 8.8), "cloth"),
    # hand wheel (octagon from two crossed discs) on the right end
    C("wheel_a", (13.6, 10.08, 6.6), (14.4, 13.72, 9.2), "brass"),
    C("wheel_b", (13.6, 10.64, 6.2), (14.4, 13.16, 9.6), "brass"),
    C("wheel_hub", (14.4, 11.34, 7.5), (15.0, 12.46, 8.3), "steel"),
    C("wheel_handle", (14.4, 12.74, 8.6), (15.2, 13.3, 9.0), "wood_dark"),
    # thread run: spool -> tension -> guide -> needle
    C("thread_a", (8.4, 15.33, 7.95), (9.0, 15.43, 8.05), "cloth"),
    C("thread_b", (6.2, 15.54, 7.95), (8.4, 15.64, 8.05), "cloth"),
    C("thread_c", (4.5, 11.6, 7.95), (4.58, 15.7, 8.05), "cloth", mats={"n": "cloth"}),
    # cloth on the bed with a seam
    C("fabric", (4.8, 10.92, 4.4), (9.6, 11.34, 10.9), "cloth"),
    C("fabric_drape", (4.8, 9.8, 4.1), (9.6, 11.34, 4.4), "cloth"),
    C("seam", (7.0, 11.34, 4.4), (7.3, 11.41, 10.9), "blackiron"),
]

# ------------------------------------------------------------------ part bench
# A joiner's bench: slim top and legs, vise, tool rack with hanging tools, mold plate, small ingot tray, lower shelf.
STATIONS["part_bench"] = [
    # legs and rails
    box("leg_nw", 1.6, 2.6, 0, 10, 0.8, "wood_dark"),
    box("leg_ne", 14.4, 2.6, 0, 10, 0.8, "wood_dark"),
    box("leg_sw", 1.6, 12.4, 0, 10, 0.8, "wood_dark"),
    box("leg_se", 14.4, 12.4, 0, 10, 0.8, "wood_dark"),
    C("rail_n", (2.4, 7.6, 2.0), (13.6, 9.2, 3.2), "wood"),
    C("rail_s", (2.4, 7.6, 11.8), (13.6, 9.2, 13.0), "wood"),
    C("rail_w", (0.8, 7.6, 3.2), (2.4, 9.2, 11.8), "wood"),
    C("rail_e", (13.6, 7.6, 3.2), (15.2, 9.2, 11.8), "wood"),
    C("shelf", (2.4, 2.4, 3.2), (13.6, 3.2, 11.8), "wood_dark"),
    C("shelf_crate", (3.4, 3.2, 4.2), (7.6, 5.6, 9.6), "wood"),
    C("shelf_crate_band", (3.3, 4.2, 4.1), (7.7, 4.6, 9.7), "iron"),
    C("shelf_ingot_a", (8.4, 3.2, 4.6), (12.2, 4.2, 6.2), "steel"),
    C("shelf_ingot_b", (8.4, 3.2, 6.6), (12.2, 4.2, 8.2), "brass"),
    C("shelf_ingot_c", (8.4, 4.2, 5.2), (11.6, 5.1, 7.0), "steel"),
    # bench top: planks with an iron edge strip
    C("top", (0, 10, 1.4), (16, 11.4, 13.6), "wood", top="wood_dark"),
    C("top_trim", (0, 10, 1.2), (16, 10.5, 1.4), "iron"),
    C("dog_hole_a", (11.4, 11.4, 9.2), (12.0, 11.45, 9.8), "blackiron"),
    C("dog_hole_b", (13.4, 11.4, 9.2), (14.0, 11.45, 9.8), "blackiron"),
    # back rack: two uprights, a rail with tools hanging from pegs
    C("upright_l", (0.8, 11.4, 12.8), (2.0, 16, 14.0), "wood_dark"),
    C("upright_r", (14.0, 11.4, 12.8), (15.2, 16, 14.0), "wood_dark"),
    C("rack_board", (2.0, 12.4, 13.2), (14.0, 15.6, 13.8), "wood", mats={"n": "wood_v"}),
    C("rack_rail", (1.2, 15.2, 12.6), (14.8, 15.9, 14.2), "iron"),
    C("peg_a", (3.2, 13.6, 12.7), (3.8, 14.0, 13.2), "wood_dark"),
    C("peg_b", (7.2, 13.6, 12.7), (7.8, 14.0, 13.2), "wood_dark"),
    C("peg_c", (11.2, 13.6, 12.7), (11.8, 14.0, 13.2), "wood_dark"),
    C("saw_blade", (3.0, 12.4, 12.3), (3.9, 15.0, 12.6), "steel", mats={"n": "steel"}),
    C("saw_grip", (3.0, 15.0, 12.2), (3.9, 15.7, 12.7), "leather"),
    C("chisel_blade", (7.0, 12.6, 12.3), (7.6, 14.6, 12.6), "steel"),
    C("chisel_grip", (6.9, 14.6, 12.2), (7.7, 15.6, 12.7), "wood"),
    C("file_blade", (9.2, 12.6, 12.3), (9.8, 14.8, 12.6), "iron"),
    C("file_grip", (9.1, 14.8, 12.2), (9.9, 15.6, 12.7), "leather"),
    C("mallet_head", (11.0, 13.2, 12.2), (12.6, 14.4, 12.8), "wood_dark"),
    C("mallet_haft", (11.6, 12.4, 12.3), (12.0, 13.2, 12.7), "wood"),
    # vise on the left front edge
    C("vise_base", (0.6, 11.4, 2.4), (2.6, 12.0, 6.6), "iron"),
    C("vise_jaw_fixed", (0.8, 12.0, 2.6), (2.0, 14.0, 6.4), "iron"),
    C("vise_jaw_move", (3.6, 12.0, 2.6), (4.8, 13.8, 6.4), "iron"),
    C("vise_rail", (2.0, 12.4, 3.4), (3.6, 12.8, 3.8), "steel"),
    C("vise_screw", (4.8, 12.8, 4.2), (7.4, 13.3, 4.8), "steel"),
    C("vise_handle", (7.4, 12.6, 3.6), (7.9, 13.6, 5.4), "steel"),
    # mold plate with cavities and a hammer
    C("mold_plate", (8.6, 11.4, 3.4), (14.2, 11.9, 8.4), "blackiron", top="blackiron"),
    C("mold_a", (9.2, 11.9, 4.0), (11.0, 11.95, 7.8), "stone", mats={"u": "stone"}),
    C("mold_b", (11.4, 11.9, 4.0), (13.6, 11.95, 5.8), "stone", mats={"u": "stone"}),
    C("mold_c", (11.4, 11.9, 6.2), (13.6, 11.95, 7.8), "glow", mats={"u": "glow"}),
    C("hammer_haft", (5.0, 11.4, 9.8), (10.4, 11.9, 10.4), "wood", rot=("y", -22.5, (7.7, 11.6, 10.1))),
    C("hammer_head", (10.2, 11.4, 9.2), (11.6, 12.4, 11.0), "iron", rot=("y", -22.5, (7.7, 11.6, 10.1))),
]

# ------------------------------------------------------------------ assembly table
# A drafting and assembly table: slim iron legs, thin top with a blueprint inlay and brass frame, drawers, a jointed lamp-lens arm.
STATIONS["assembly_table"] = [
    box("leg_nw", 1.4, 1.6, 0, 10.4, 0.7, "iron"),
    box("leg_ne", 14.6, 1.6, 0, 10.4, 0.7, "iron"),
    box("leg_sw", 1.4, 14.4, 0, 10.4, 0.7, "iron"),
    box("leg_se", 14.6, 14.4, 0, 10.4, 0.7, "iron"),
    C("foot_front", (0.4, 0.2, 1.0), (15.6, 0.9, 2.2), "iron"),
    C("foot_back", (0.4, 0.2, 13.8), (15.6, 0.9, 15.0), "iron"),
    C("stretch_l", (0.8, 3.4, 2.2), (2.0, 4.2, 13.8), "iron"),
    C("stretch_r", (14.0, 3.4, 2.2), (15.2, 4.2, 13.8), "iron"),
    # lower shelf with a rolled drawing and a parts tray
    C("shelf", (2.0, 3.2, 2.4), (14.0, 3.8, 13.6), "wood_dark"),
    C("roll", (3.0, 3.8, 4.0), (9.2, 5.2, 5.4), "leather"),
    C("roll_end", (2.8, 3.9, 4.2), (3.0, 5.0, 5.2), "brass"),
    C("tray", (9.8, 3.8, 3.8), (13.2, 4.6, 8.8), "wood"),
    C("tray_parts", (10.4, 4.6, 4.4), (12.6, 5.0, 8.2), "steel"),
    # drawer bank under the top
    C("carcass", (2.2, 6.4, 2.2), (13.8, 10.2, 13.8), "wood_dark"),
    C("drawer_a", (2.8, 8.2, 1.8), (13.2, 10.0, 2.3), "wood"),
    C("drawer_b", (2.8, 6.5, 1.8), (13.2, 8.0, 2.3), "wood"),
    C("pull_a", (6.4, 8.8, 1.3), (9.6, 9.3, 1.8), "brass"),
    C("pull_b", (6.4, 7.0, 1.3), (9.6, 7.5, 1.8), "brass"),
    C("label_a", (3.6, 8.7, 1.7), (5.2, 9.5, 1.8), "brass"),
    C("label_b", (3.6, 6.9, 1.7), (5.2, 7.7, 1.8), "brass"),
    # top and the inlay
    C("top", (0, 10.2, 0.6), (16, 11.2, 15.4), "wood_dark", top="wood_dark"),
    C("top_lip", (-0.2, 10.2, 0.4), (16.2, 10.6, 15.6), "iron"),
    C("inlay_frame", (1.2, 11.2, 1.6), (14.8, 11.5, 12.4), "brass"),
    C("blueprint", (1.8, 11.5, 2.2), (14.2, 11.7, 11.8), "blueprint", mats={"u": "blueprint"}),
    C("ruler", (1.4, 11.5, 12.6), (12.6, 11.7, 13.4), "brass", mats={"u": "brass"}),
    # pencil, square and calipers resting on the plan
    C("pencil", (3.0, 11.7, 4.0), (6.6, 12.1, 4.5), "wood", rot=("y", 22.5, (4.8, 11.9, 4.2))),
    C("pencil_tip", (2.6, 11.7, 4.0), (3.0, 12.1, 4.5), "blackiron", rot=("y", 22.5, (4.8, 11.9, 4.2))),
    C("square_a", (8.0, 11.7, 5.0), (12.6, 12.0, 5.5), "steel"),
    C("square_b", (12.1, 11.7, 5.0), (12.6, 12.0, 8.6), "steel"),
    C("caliper_a", (5.0, 11.7, 8.0), (8.8, 12.0, 8.4), "steel", rot=("y", -22.5, (6.9, 11.8, 8.2))),
    C("caliper_b", (5.0, 11.7, 8.0), (5.4, 12.0, 10.4), "steel"),
    # clamp at the back edge
    C("clamp_base", (2.0, 11.2, 12.8), (7.6, 12.0, 14.8), "iron"),
    C("clamp_post", (2.4, 12.0, 13.2), (3.4, 14.6, 14.4), "steel"),
    C("clamp_arm", (2.4, 14.4, 13.2), (7.0, 15.2, 14.4), "iron"),
    C("clamp_screw", (6.0, 12.0, 13.5), (6.6, 14.4, 14.1), "steel"),
    C("clamp_knob", (5.6, 14.9, 13.2), (7.0, 15.6, 14.4), "brass"),
    # jointed lens arm on the back right
    C("arm_base", (11.4, 11.2, 12.8), (14.8, 11.9, 15.0), "brass"),
    C("arm_post", (12.6, 11.9, 13.4), (13.6, 14.4, 14.4), "brass"),
    C("arm_joint", (12.4, 14.0, 13.2), (13.8, 14.8, 14.6), "steel"),
    C("arm_swing", (9.0, 14.2, 13.6), (13.0, 14.6, 14.2), "brass", rot=("z", -22.5, (13, 14.4, 13.9))),
    C("lens_ring", (7.4, 12.8, 13.0), (10.2, 15.0, 14.8), "brass"),
    C("lens_glass", (7.8, 13.2, 12.9), (9.8, 14.6, 13.0), "glass", mats={"n": "glass"}),
]
