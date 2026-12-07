# Layered GIMP projects

One file per gear type: `pickaxe.xcf`, `axe.xcf`, `shovel.xcf`, `hammer.xcf`, `warhammer.xcf`, `spear.xcf`, `javelin.xcf`, `sword.xcf`,
`scimitar.xcf`, `cleaver.xcf`, `throwing_knife.xcf`, `bow.xcf`, `crossbow.xcf`, `arrow.xcf`, `bolt.xcf`, `helmet.xcf`, `chestplate.xcf`,
`leggings.xcf`, `boots.xcf`. The same layered files are also saved as `.ora` (OpenRaster) in case another editor is easier.

- Canvas 32 x 32, transparent, every part on its own layer, greyscale (the game tints each part with its own material).
- The same drawing is used for the same part in every file (tool_handle, long_shaft, binding_collar, sword_crossguard).
- `tool_handle` and `long_shaft` are full length so you can trim them. Layers marked "(alternative ...)" are hidden: show one to check
  the other handle or head choice.
- Heads sit where my alignment put them; move them as needed. Layer names are the part ids.
- Save over the same `.xcf` file when done; the build reads each layer's pixels and position from these files.
