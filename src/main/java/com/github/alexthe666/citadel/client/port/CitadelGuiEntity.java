package com.github.alexthe666.citadel.client.port;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;

/** Captures a GUI preview without changing the live entity or global renderer settings. */
public final class CitadelGuiEntity {
    private CitadelGuiEntity() { }
    public static void draw(GuiGraphicsExtractor graphics, Entity entity, int x, int y, float scale,
                            Quaternionf rotation, float bodyYaw, float pitch) {
        draw(graphics, entity, x, y, scale, rotation, bodyYaw, pitch, 0);
    }
    public static void draw(GuiGraphicsExtractor graphics, Entity entity, int x, int y, float scale,
                            Quaternionf rotation, float bodyYaw, float pitch, float headYaw) {
        var state = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity).createRenderState(entity, 1);
        if (com.github.alexthe666.citadel.ClientProxy.hideFollower && state instanceof FollowerSnapshotHolder holder)
            holder.citadel$follower(null);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = bodyYaw;
            living.yRot = headYaw;
            living.xRot = pitch;
        }
        float width = Math.max(1, state.boundingBoxWidth * scale);
        float height = Math.max(1, state.boundingBoxHeight * scale);
        Vector2f min = graphics.pose().transformPosition(x - width / 2 - 2, y - height - 2, new Vector2f());
        Vector2f max = graphics.pose().transformPosition(x + width / 2 + 2, y + 2, new Vector2f());
        float guiScale = (float)Math.hypot(graphics.pose().m00(), graphics.pose().m01());
        graphics.entity(state, scale * guiScale, new Vector3f(0, state.boundingBoxHeight / 2, 0),
                new Quaternionf(rotation), null, (int)Math.floor(min.x), (int)Math.floor(min.y),
                (int)Math.ceil(max.x), (int)Math.ceil(max.y));
    }
}
