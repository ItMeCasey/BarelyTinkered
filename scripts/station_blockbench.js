// Runs inside Blockbench (mcp risky_eval): builds the cubes of art/stations/<name>_spec.json into the open java_block project.
// The atlas texture must already be added to the project (create_texture with the PNG path). Set globalThis.__STATION first.
(function () {
    const fs = require('fs');
    const dir = 'C:/Users/casey/Desktop/Minecraft Projects/BarelyTinkered/art/stations/';
    const name = globalThis.__STATION;
    const spec = JSON.parse(fs.readFileSync(dir + name + '_spec.json', 'utf8'));
    Project.texture_width = spec.texture_size;
    Project.texture_height = spec.texture_size;
    const tex = Texture.all[Texture.all.length - 1];
    Undo.initEdit({ elements: [], outliner: true });
    const made = [];
    for (const c of spec.cubes) {
        const cube = new Cube({ name: c.name, from: c.from, to: c.to, box_uv: false, autouv: 0 });
        if (c.rot) {
            cube.origin = c.rot.origin.slice();
            cube.rotation = [c.rot.axis === 'x' ? c.rot.angle : 0, c.rot.axis === 'y' ? c.rot.angle : 0, c.rot.axis === 'z' ? c.rot.angle : 0];
        }
        cube.init();
        for (const f of ['north', 'south', 'east', 'west', 'up', 'down']) {
            const uv = c.faces[f];
            if (uv) {
                cube.faces[f].uv = uv.slice();
                cube.faces[f].texture = tex.uuid;
            } else {
                cube.faces[f].uv = [0, 0, 0, 0];
                cube.faces[f].texture = null;
            }
        }
        made.push(cube);
    }
    Undo.finishEdit('Build ' + name, { elements: made, outliner: true });
    Canvas.updateAll();
    return { cubes: made.length, texture: tex.name, size: [Project.texture_width, Project.texture_height] };
})();
