# Aligned parts sprite sheet: prompt for Gemini

Upload `parts_template.png` (same folder) with the prompt below. Ask for the result at the same size, 2048 x 1280.

```
Fill in the attached template as ONE sprite sheet of Minecraft-style pixel-art item parts. The template is 8 columns x 5 rows = 40 cells. Each cell is a 32x32-pixel canvas shown at 8x (256 px per cell). Keep the sheet exactly 2048 x 1280 and keep every part inside its own cell. Each cell has a label in its top left; use the label to know which part to draw.

WHY THIS MATTERS: these parts are stacked on top of each other in the game to make one finished tool, like Tinkers' Construct. A handle, a head and a guard from different cells must line up perfectly when overlaid, so follow the guides exactly.

GUIDES IN EACH CELL
- Cyan line: the diagonal the tool lies on, from the bottom-left corner to the top-right corner. Handles, shafts and blades lie ON this line.
- Red ring: the socket, where the head or guard attaches. S1 (the higher ring) is for pickaxe, axe, shovel, hammer, warhammer, spear and javelin heads: the head is built around that ring and the handle of the same type ends under it. S2 (the lower ring) is for sword, scimitar, cleaver and throwing-knife blades: the blade starts at that ring and runs up the line to the top right.
- Bow and crossbow cells use a vertical or horizontal cyan center line instead.
- DELETE all guides, labels and grid lines in the final image. Keep only the pixel art on the flat magenta (#FF00FF) background.

STYLE (match the base game's item textures)
- True low-res pixel art: hard square pixels, no anti-aliasing, no blur, no gradients, no glow, no drop shadows. Every art pixel is exactly 8x8 screen pixels in the 2048 x 1280 image.
- 1-pixel outline around every part in a dark grey, not pure black.
- Light from the top left: top and left edges lighter, bottom and right edges darker.
- GREYSCALE ONLY. Use only neutral greys (about 4 shades plus the dark outline, no color at all). The game tints each part with its material color, so a wooden handle, a steel head and a leather binding all start as grey.
- Each cell holds ONE part and nothing else. Heads, blades, guards and collars (cells 05-21) must NOT include any handle, grip, shaft, pommel or hilt: draw only the head, blade, guard or collar itself, and leave everything below the red ring empty magenta (a blade or head may have a tiny 1-2 pixel tang or socket right at the ring, no more). The handles are separate parts in cells 01-04 and get stacked under the heads in the game. Cells 28-33 are the same: a shaft cell has only the shaft, a tip cell only the tip, a fletching cell only the feathers.

SIZES (in the 32x32 canvas)
- Handles and shafts: 2 pixels thick (tool_handle may be 3 with a ribbed grip look). tool_handle is short and thick; long_shaft is thin and runs nearly corner to corner. "ends at S1" means the handle reaches the S1 ring; "ends at S2" means it reaches the S2 ring. A pommel or end cap at the bottom-left end is fine.
- Heads on S1 (cells 09-16): about 14 to 18 pixels across, built around the S1 ring so the handle appears to enter them. Pickaxe head: a curved pick across the top. Axe blade: a bearded axe blade on one side. Shovel head: a rounded spade. Heavy plate: a blocky hammer head across the handle. Warhammer heads: a big blocky hammer head (the heavy one larger). Spear tip and javelin head: a leaf-shaped point pointing up and to the right, with a short socket where the shaft enters.
- Blades on S2 (cells 17-21): start at the S2 ring and run up the cyan line to the top right, about 18 to 20 pixels long. Blade only, no grip and no guard. Sword: straight double-edged blade. Scimitar: curved blade. Cleaver: a wide rectangular blade. Throwing blade and throwing-knife head: short slim blades.
- Cell 07 sword_crossguard: a small crossguard about 10 pixels wide, drawn across the cyan line (perpendicular to it) centered on the S2 ring.
- Cells 05 and 06 binding_collar: a small 4 to 5 pixel wide ring or wrap around the cyan line at S1 and S2 (where a head meets a handle).
- Bow (cells 22-24), vertical, center line in the middle: bow_limbs is the curved wooden bow frame without string; bowstring is just the straight string; bow_grip is the small grip wrap in the middle. Each fills most of the 32-pixel height.
- Crossbow (cells 25-27), horizontal: crossbow_stock is the stock and tiller, crossbow_prod is the curved bow arms across the front, crossbow_string is just the string.
- Ammo (cells 28-33), on the diagonal: arrow_shaft and bolt_shaft are thin shafts corner to corner; arrow_tip and bolt_tip are small pointed heads at the top right end; arrow_fletching and bolt_fletching are the feathers at the bottom-left end. Bolts are shorter and stubbier than arrows.
- Armor item icons (cells 34-39): helmet, chestplate, leggings, boots, a flat armor plate, and an inner lining/padding piece, each filling about 26 x 26 pixels of the cell, centered.
- Cells 08 and 40: leave empty (just magenta).

OUTPUT: one image, 2048 x 1280, art only, on flat magenta.
```

## If the result is off
- A blade or head came with a handle: "redo cells N, N with only the blade/head above the red ring, no handle, grip, hilt or shaft anywhere below it".
- Parts not on the diagonal or ring: say "re-align cells N, N to the cyan line and the red ring in the template exactly".
- Blurry or smooth: "redo with perfectly crisp square pixels, no smoothing, 8x8 screen pixels per art pixel".
- Colored parts: "greyscale only, no hue".
- Only some cells wrong: regenerate those and send them as separate images with the cell numbers.
