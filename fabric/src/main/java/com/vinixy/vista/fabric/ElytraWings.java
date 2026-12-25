package com.vinixy.vista.fabric;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.object.equipment.ElytraModel;

/** The game's elytra, except that the right wing takes its picture from further down. See ElytraArt. */
public final class ElytraWings {
    private static final float FOLD = 0.2617994F;
    private static ElytraModel model;

    private ElytraWings() {
    }

    public static ElytraModel model() {
        if (model == null) {
            MeshDefinition mesh = new MeshDefinition();
            CubeDeformation larger = new CubeDeformation(1);
            mesh.getRoot().addOrReplaceChild("left_wing",
                    CubeListBuilder.create().texOffs(22, 0).addBox(-10, 0, 0, 10, 20, 2, larger),
                    PartPose.offsetAndRotation(5, 0, 0, FOLD, 0, -FOLD));
            mesh.getRoot().addOrReplaceChild("right_wing",
                    CubeListBuilder.create().texOffs(22, 32).mirror().addBox(0, 0, 0, 10, 20, 2, larger),
                    PartPose.offsetAndRotation(-5, 0, 0, FOLD, 0, FOLD));
            model = new ElytraModel(LayerDefinition.create(mesh, 64, 64).bakeRoot());
        }
        return model;
    }
}
