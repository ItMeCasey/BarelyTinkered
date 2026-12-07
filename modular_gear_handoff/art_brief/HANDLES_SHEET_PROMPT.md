# Handle sheet: prompt for Gemini

Upload `handles_template.png` (same folder) with the prompt below. Ask for the result at the same size, 1024 x 1024.

```
Fill in the attached template as ONE sprite sheet of pixel-art tool handles. The template is a 2 x 2 grid of square cells. Each cell is a 32 x 32 pixel-art canvas shown at 16x (every art pixel is exactly 16 x 16 pixels in the 1024 x 1024 image). Keep the image exactly 1024 x 1024 and square.

THE ONE RULE THAT MATTERS: in every cell, the handle must fill EXACTLY the cyan stripe and nothing else. The stripe is a 45 degree diagonal going from the bottom left to the top right, and it is exactly 6 pixels wide in every pixel row. It is in exactly the same place in all four cells. Do not make the handle thicker or thinner, do not shift it, do not curve it, do not make it longer or shorter. These handles are stacked under different tool heads in a game and every head was drawn for a shaft exactly this wide, so the width and position have to be identical in all four cells.

HOW MANY PIXELS PER ROW: because the stripe is diagonal, every row of pixels contains exactly 6 handle pixels and the whole run slides one pixel to the right for each row you go up. Inside those 6: a dark outline on each side, then the handle's body in the middle, like this (# = dark outline, + = mid grey, o = light grey):
   ..........##++##
   .........##++##.
   ........##++##..
(that is a 1 pixel thick outline all the way round the handle, which looks like 2 dark pixels on each side in a diagonal row.)

THE FOUR HANDLES
- Cell 01, tool_handle version A: a short wrapped grip, like a leather or cord wrap on a tool handle. Along the handle, alternate lighter and darker bands about 3 rows apart that run across the handle (perpendicular to it), so it looks ribbed or wrapped. A small rounded end cap (pommel) at the bottom left end, drawn inside the stripe. The top right end is simply cut off flat along the stripe.
- Cell 02, long_shaft version A: a plain smooth wooden shaft: no ribbing, just one light highlight pixel line along its upper left side and a darker shade along the lower right. A small flat end cap at the bottom left. The top right end is cut off flat.
- Cell 03, tool_handle version B: a different wrapped grip: the wrap runs diagonally like a spiral, or in wider bands about 4 rows apart, so it clearly looks different from cell 01, but it is still exactly the same stripe.
- Cell 04, long_shaft version B: a plain shaft with a few tiny knots or one slight segment line, so it looks different from cell 02, but exactly the same stripe.

STYLE (match Minecraft item textures)
- True low-res pixel art: hard square pixels, no anti-aliasing, no blur, no gradients, no glow, no shadows.
- GREYSCALE ONLY: neutral greys, no color at all. The game tints each handle with its material color afterwards, so a wooden handle and an iron handle both start as grey.
- Light comes from the top left: the upper left side lighter, the lower right side darker.
- 1 pixel dark grey outline all round (not pure black), as in the example rows above.

OUTPUT: one image, 1024 x 1024. In each cell draw ONLY the handle, nothing else. DELETE the cyan stripe, the pink grid lines, the labels and the cell borders. Everything that is not the handle is flat magenta (#FF00FF).
```

## If the result is off
- Wrong width or position: "the handle in each cell must fill exactly the cyan stripe of the template: 6 pixels wide in every pixel row, same place in all four cells."
- Blurry or smooth: "redo with perfectly crisp square pixels, 16 x 16 screen pixels per art pixel, no smoothing."
- Colored: "greyscale only."
- Only one cell wrong: regenerate that cell and send it as its own image with the cell number.
