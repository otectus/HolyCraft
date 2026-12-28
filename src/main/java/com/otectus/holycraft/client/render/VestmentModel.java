package com.otectus.holycraft.client.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

/** Original geometry at vanilla texel density. No vanilla helmet or armor cubes are retained. */
public final class VestmentModel extends HumanoidModel<LivingEntity> {
    public VestmentModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition layer(String garment) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5, 2, 0));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5, 2, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12, 0));

        if ("mitre".equals(garment)) {
            mitre(head);
        } else if ("dalmatic".equals(garment) || "chasuble".equals(garment)) {
            garment(body, rightArm, leftArm, "chasuble".equals(garment));
        } else {
            throw new IllegalArgumentException("Unknown vestment model: " + garment);
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static void mitre(PartDefinition head) {
        // The scalp is y=-8. Only the band reaches the upper forehead, leaving eyes and ears clear.
        head.addOrReplaceChild("band", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -9, -4, 8, 2, 8, new CubeDeformation(0.2F)), PartPose.ZERO);
        crown(head, "front", -4.25F);
        crown(head, "back", 3.25F);
        head.addOrReplaceChild("left_lappet", CubeListBuilder.create().texOffs(40, 0)
                .addBox(-1, 0, 0, 2, 7, 1), PartPose.offsetAndRotation(-2, -8, 4.3F, 0.10F, 0, -0.07F));
        head.addOrReplaceChild("right_lappet", CubeListBuilder.create().texOffs(40, 0)
                .addBox(-1, 0, 0, 2, 7, 1), PartPose.offsetAndRotation(2, -8, 4.3F, 0.10F, 0, 0.07F));
    }

    private static void crown(PartDefinition head, String name, float z) {
        // Two stepped peaks with open space between them, rather than a tall solid helmet.
        head.addOrReplaceChild(name, CubeListBuilder.create()
                .texOffs(0, 12).addBox(-4, -11, z, 8, 3, 1)
                .texOffs(18, 12).addBox(-3, -13, z, 6, 2, 1)
                .texOffs(32, 12).addBox(-2, -14, z, 4, 1, 1)
                .texOffs(42, 12).addBox(-1, -15, z, 2, 1, 1), PartPose.ZERO);
    }

    private static void garment(PartDefinition body, PartDefinition rightArm, PartDefinition leftArm,
                                boolean chasuble) {
        body.addOrReplaceChild("tunic", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, 0, -2, 8, 12, 4, new CubeDeformation(chasuble ? 0.65F : 0.4F)), PartPose.ZERO);
        body.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(40, 0)
                .addBox(-3.5F, -0.4F, -2.5F, 7, 1, 5, new CubeDeformation(0.15F)), PartPose.ZERO);
        // Short flared hem, with room at the knees for the ordinary walking animation.
        body.addOrReplaceChild("hem", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-5, 10.5F, -3, 10, 4, 6, new CubeDeformation(0.1F)), PartPose.ZERO);
        if (chasuble) {
            body.addOrReplaceChild("front_orphrey", CubeListBuilder.create().texOffs(32, 16)
                    .addBox(-4, 0.5F, -3.0F, 8, 12, 1), PartPose.ZERO);
            body.addOrReplaceChild("back_orphrey", CubeListBuilder.create().texOffs(32, 16)
                    .addBox(-4, 0.5F, 2.0F, 8, 12, 1), PartPose.ZERO);
        }
        sleeve(rightArm, -3, chasuble);
        sleeve(leftArm, -1, chasuble);
    }

    private static void sleeve(PartDefinition arm, float x, boolean chasuble) {
        int length = chasuble ? 5 : 8;
        float flare = chasuble ? 0.75F : 0.55F;
        arm.addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(24, 0)
                .addBox(x, -2, -2, 4, length, 4, new CubeDeformation(flare)), PartPose.ZERO);
        if (!chasuble) {
            arm.addOrReplaceChild("cuff", CubeListBuilder.create().texOffs(40, 7)
                    .addBox(x, 5, -2, 4, 1, 4, new CubeDeformation(0.7F)), PartPose.ZERO);
        }
    }
}
