package com.github.alexthe666.citadel.client.render;

import com.github.alexthe666.citadel.server.block.CitadelLecternBlockEntity;
import com.github.alexthe666.citadel.server.block.LecternBooks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.phys.Vec3;

/** All book identity and color data is captured before deferred model submission. */
public class CitadelLecternRenderer implements BlockEntityRenderer<CitadelLecternBlockEntity, CitadelLecternRenderer.State> {
    private final BookModel bookModel;
    public static final Identifier BOOK_PAGE_TEXTURE = Identifier.parse("citadel:textures/entity/lectern_book_pages.png");
    public static final Identifier BOOK_BINDING_TEXTURE = Identifier.parse("citadel:textures/entity/lectern_book_binding.png");
    private static final LecternBooks.BookData EMPTY_BOOK_DATA = new LecternBooks.BookData(0XC58439, 0XF4E9BF);
    public static final class State extends BlockEntityRenderState {
        boolean hasBook;
        float rotation;
        int pageColor, bindingColor;
    }
    public CitadelLecternRenderer(BlockEntityRendererProvider.Context context) {
        bookModel = new BookModel(context.bakeLayer(ModelLayers.BOOK));
    }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(CitadelLecternBlockEntity entity, State state, float partialTick,
            Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTick, camera, breaking);
        var block = entity.getBlockState();
        state.hasBook = block.getValue(LecternBlock.HAS_BOOK);
        state.rotation = block.getValue(LecternBlock.FACING).getClockWise().toYRot();
        var data = LecternBooks.BOOKS.getOrDefault(BuiltInRegistries.ITEM.getKey(entity.getBook().getItem()), EMPTY_BOOK_DATA);
        state.pageColor = data.getPageColor() | 0xff000000;
        state.bindingColor = data.getBindingColor() | 0xff000000;
    }
    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector output, CameraRenderState camera) {
        if (!state.hasBook) return;
        pose.pushPose();
        try {
            pose.translate(.5, 1.0625, .5);
            pose.mulPose(Axis.YP.rotationDegrees(-state.rotation));
            pose.mulPose(Axis.ZP.rotationDegrees(67.5f));
            pose.translate(0, -.125, 0);
            var animation = BookModel.State.forAnimation(0, .1f, .9f, 1.2f);
            output.submitModel(bookModel, animation, pose, RenderTypes.entityCutout(BOOK_PAGE_TEXTURE),
                    state.lightCoords, OverlayTexture.NO_OVERLAY, state.pageColor, null, 0, state.breakProgress);
            output.submitModel(bookModel, animation, pose, RenderTypes.entityCutout(BOOK_BINDING_TEXTURE),
                    state.lightCoords, OverlayTexture.NO_OVERLAY, state.bindingColor, null, 0, state.breakProgress);
        } finally { pose.popPose(); }
    }
}
