package com.itmecasey.barelytinkered.client;

import com.itmecasey.barelytinkered.entity.ModularProjectileEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.resources.Identifier;

/** Renders modular arrows, bolts, throwing knives, and javelins. */
public class ModularProjectileRenderer extends ArrowRenderer<ModularProjectileEntity, ArrowRenderState> {
    private static final Identifier ARROW_TEX = Identifier.withDefaultNamespace("textures/entity/projectiles/arrow.png");

    public ModularProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ArrowRenderState createRenderState() {
        return new ArrowRenderState();
    }

    @Override
    protected Identifier getTextureLocation(ArrowRenderState state) {
        return ARROW_TEX;
    }
}
