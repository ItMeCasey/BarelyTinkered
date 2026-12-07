// Runs inside Blockbench (mcp risky_eval, direct eval with `fs` in scope): writes the open station project into the mod.
//   model   -> common/src/main/resources/assets/barelytinkered/models/block/<name>.json
//   texture -> common/src/main/resources/assets/barelytinkered/textures/block/<name>.png (the atlas)
//   source  -> art/stations/<name>.bbmodel
(function () {
    const root = 'C:/Users/casey/Desktop/Minecraft Projects/BarelyTinkered/';
    const assets = root + 'common/src/main/resources/assets/barelytinkered/';
    const name = globalThis.__STATION;
    const model = JSON.parse(Codecs.java_block.compile({ raw: false }));
    delete model.credit;
    delete model.format_version;
    model.textures = { '0': 'barelytinkered:block/' + name, particle: 'barelytinkered:block/' + name };
    model.gui_light = 'side';
    model.display = {
        gui: { rotation: [30, 225, 0], translation: [0, 0, 0], scale: [0.625, 0.625, 0.625] },
        ground: { rotation: [0, 0, 0], translation: [0, 3, 0], scale: [0.25, 0.25, 0.25] },
        fixed: { rotation: [0, 0, 0], translation: [0, 0, 0], scale: [0.5, 0.5, 0.5] },
        thirdperson_righthand: { rotation: [75, 45, 0], translation: [0, 2.5, 0], scale: [0.375, 0.375, 0.375] },
        firstperson_righthand: { rotation: [0, 45, 0], translation: [0, 0, 0], scale: [0.4, 0.4, 0.4] },
        firstperson_lefthand: { rotation: [0, 225, 0], translation: [0, 0, 0], scale: [0.4, 0.4, 0.4] }
    };
    fs.writeFileSync(assets + 'models/block/' + name + '.json', JSON.stringify(model, null, 2));
    const tex = Texture.all[Texture.all.length - 1];
    const b64 = tex.getBase64 ? tex.getBase64() : tex.source.split(',')[1];
    fs.writeFileSync(assets + 'textures/block/' + name + '.png', Buffer.from(b64, 'base64'));
    fs.mkdirSync(root + 'art/stations', { recursive: true });
    fs.writeFileSync(root + 'art/stations/' + name + '.bbmodel', JSON.stringify(Codecs.project.compile({ raw: true })));
    return { elements: model.elements.length, texture: assets + 'textures/block/' + name + '.png' };
})();
