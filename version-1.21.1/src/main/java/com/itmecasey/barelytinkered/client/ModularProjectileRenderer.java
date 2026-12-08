package com.itmecasey.barelytinkered.client;

import com.itmecasey.barelytinkered.entity.ModularProjectileEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Renders modular arrows, bolts, throwing knives, and javelins. */
public class ModularProjectileRenderer extends ArrowRenderer<ModularProjectileEntity> {
    private static final ResourceLocation ARROW_TEX = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");

    public ModularProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ModularProjectileEntity entity) {
        return ARROW_TEX;
    }
}
