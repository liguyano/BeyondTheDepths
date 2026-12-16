package org.confluence.lib.util;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.resources.Identifier;

import static java.lang.Math.min;

/**
 * GUI工具类，提供各种绘制精灵图的方法
 */
public final class LibGuiUtils {
    /**
     * 绘制精灵图
     *
     * @param guiGraphics GUI图形上下文
     * @param sprite      精灵图资源位置
     * @param x           绘制位置x坐标
     * @param y           绘制位置y坐标
     * @param width       绘制宽度
     * @param height      绘制高度
     */
    public static void blitSprite(GuiGraphicsExtractor guiGraphics, Identifier sprite, float x, float y, float width, float height) {
        blitSprite(guiGraphics, sprite, x, y, 0f, width, height);
    }

    /**
     * 绘制精灵图
     *
     * @param guiGraphics GUI图形上下文
     * @param sprite      精灵图资源位置
     * @param x           绘制位置x坐标
     * @param y           绘制位置y坐标
     * @param blitOffset  绘制偏移量
     * @param width       绘制宽度
     * @param height      绘制高度
     */
    public static void blitSprite(GuiGraphicsExtractor guiGraphics, Identifier sprite, float x, float y, float blitOffset, float width, float height) {
        TextureAtlasSprite textureAtlasSprite = guiGraphics.getSprite(new net.minecraft.client.resources.model.sprite.SpriteId(net.minecraft.data.AtlasIds.GUI, sprite));
        GuiSpriteScaling guiSpriteScaling = textureAtlasSprite.contents().getAdditionalMetadata(net.minecraft.client.resources.metadata.gui.GuiMetadataSection.TYPE).orElse(net.minecraft.client.resources.metadata.gui.GuiMetadataSection.DEFAULT).scaling();

        switch (guiSpriteScaling) {
            case GuiSpriteScaling.Stretch stretch ->
                    blitSprite(guiGraphics, textureAtlasSprite, x, y, blitOffset, width, height);
            case GuiSpriteScaling.Tile(int width1, int height1) -> {
                float spriteWidth = (float) width1;
                float spriteHeight = (float) height1;
                blitTiledSprite(
                        guiGraphics,
                        textureAtlasSprite,
                        x,
                        y,
                        blitOffset,
                        width,
                        height,
                        0f,
                        0f,
                        spriteWidth,
                        spriteHeight,
                        spriteWidth,
                        spriteHeight
                );
            }
            case GuiSpriteScaling.NineSlice nineSlice -> blitNineSlicedSprite(
                    guiGraphics,
                    textureAtlasSprite,
                    nineSlice,
                    x,
                    y,
                    blitOffset,
                    width,
                    height
            );
            default -> {
            }
        }
    }

    /**
     * 绘制九宫格缩放精灵图
     *
     * @param guiGraphics GUI图形上下文
     * @param sprite      纹理图集精灵
     * @param nineSlice   九宫格缩放信息
     * @param x           绘制位置x坐标
     * @param y           绘制位置y坐标
     * @param blitOffset  绘制偏移量
     * @param width       绘制宽度
     * @param height      绘制高度
     */
    public static void blitNineSlicedSprite(
            GuiGraphicsExtractor guiGraphics,
            TextureAtlasSprite sprite,
            GuiSpriteScaling.NineSlice nineSlice,
            float x,
            float y,
            float blitOffset,
            float width,
            float height
    ) {
        var border = nineSlice.border();
        float i = min((float) border.left(), width / 2);
        float j = min((float) border.right(), width / 2);
        float k = min((float) border.top(), height / 2);
        float l = min((float) border.bottom(), height / 2);

        if (width == (float) nineSlice.width() && height == (float) nineSlice.height()) {
            blitSprite(
                    guiGraphics,
                    sprite,
                    (float) nineSlice.width(),
                    (float) nineSlice.height(),
                    0f,
                    0f,
                    x,
                    y,
                    blitOffset,
                    width,
                    height
            );
            return;
        }

        // 处理高度相等的情况
        if (height == (float) nineSlice.height()) {
            blitSprite(
                    guiGraphics,
                    sprite,
                    (float) nineSlice.width(),
                    (float) nineSlice.height(),
                    0f,
                    0f,
                    x,
                    y,
                    blitOffset,
                    i,
                    height
            );
            blitTiledSprite(
                    guiGraphics,
                    sprite,
                    x + i,
                    y,
                    blitOffset,
                    width - j - i,
                    height,
                    i,
                    0f,
                    (float) nineSlice.width() - j - i,
                    (float) nineSlice.height(),
                    (float) nineSlice.width(),
                    (float) nineSlice.height()
            );
            blitSprite(
                    guiGraphics,
                    sprite,
                    (float) nineSlice.width(),
                    (float) nineSlice.height(),
                    (float) nineSlice.width() - j,
                    0f,
                    x + width - j,
                    y,
                    blitOffset,
                    j,
                    height
            );
            return;
        }

        // 处理宽度相等的情况
        if (width == (float) nineSlice.width()) {
            blitSprite(
                    guiGraphics,
                    sprite,
                    (float) nineSlice.width(),
                    (float) nineSlice.height(),
                    0f,
                    0f,
                    x,
                    y,
                    blitOffset,
                    width,
                    k
            );
            blitTiledSprite(
                    guiGraphics,
                    sprite,
                    x,
                    y + k,
                    blitOffset,
                    width,
                    height - l - k,
                    0f,
                    k,
                    (float) nineSlice.width(),
                    (float) nineSlice.height() - l - k,
                    (float) nineSlice.width(),
                    (float) nineSlice.height()
            );
            blitSprite(
                    guiGraphics,
                    sprite,
                    (float) nineSlice.width(),
                    (float) nineSlice.height(),
                    0f,
                    (float) nineSlice.height() - l,
                    x,
                    y + height - l,
                    blitOffset,
                    width,
                    l
            );
            return;
        }

        // 处理一般情况，分别绘制九个区域
        blitSprite(
                guiGraphics,
                sprite,
                (float) nineSlice.width(),
                (float) nineSlice.height(),
                0f,
                0f,
                x,
                y,
                blitOffset,
                i,
                k
        );
        blitTiledSprite(
                guiGraphics,
                sprite,
                x + i,
                y,
                blitOffset,
                width - j - i,
                k,
                i,
                0f,
                (float) nineSlice.width() - j - i,
                k,
                (float) nineSlice.width(),
                (float) nineSlice.height()
        );
        blitSprite(
                guiGraphics,
                sprite,
                (float) nineSlice.width(),
                (float) nineSlice.height(),
                (float) nineSlice.width() - j,
                0f,
                x + width - j,
                y,
                blitOffset,
                j,
                k
        );
        blitSprite(
                guiGraphics,
                sprite,
                (float) nineSlice.width(),
                (float) nineSlice.height(),
                0f,
                (float) nineSlice.height() - l,
                x,
                y + height - l,
                blitOffset,
                i,
                l
        );
        blitTiledSprite(
                guiGraphics,
                sprite,
                x + i,
                y + height - l,
                blitOffset,
                width - j - i,
                l,
                i,
                (float) nineSlice.height() - l,
                (float) nineSlice.width() - j - i,
                l,
                (float) nineSlice.width(),
                (float) nineSlice.height()
        );
        blitSprite(
                guiGraphics,
                sprite,
                (float) nineSlice.width(),
                (float) nineSlice.height(),
                (float) nineSlice.width() - j,
                (float) nineSlice.height() - l,
                x + width - j,
                y + height - l,
                blitOffset,
                j,
                l
        );
        blitTiledSprite(
                guiGraphics,
                sprite,
                x,
                y + k,
                blitOffset,
                i,
                height - l - k,
                0f,
                k,
                i,
                (float) nineSlice.height() - l - k,
                (float) nineSlice.width(),
                (float) nineSlice.height()
        );
        blitTiledSprite(
                guiGraphics,
                sprite,
                x + i,
                y + k,
                blitOffset,
                width - j - i,
                height - l - k,
                i,
                k,
                (float) nineSlice.width() - j - i,
                (float) nineSlice.height() - l - k,
                (float) nineSlice.width(),
                (float) nineSlice.height()
        );
        blitTiledSprite(
                guiGraphics,
                sprite,
                x + width - j,
                y + k,
                blitOffset,
                i,
                height - l - k,
                (float) nineSlice.width() - j,
                k,
                j,
                (float) nineSlice.height() - l - k,
                (float) nineSlice.width(),
                (float) nineSlice.height()
        );
    }

    /**
     * 平铺绘制精灵图
     *
     * @param guiGraphics     GUI图形上下文
     * @param sprite          纹理图集精灵
     * @param x               绘制位置x坐标
     * @param y               绘制位置y坐标
     * @param blitOffset      绘制偏移量
     * @param width           绘制宽度
     * @param height          绘制高度
     * @param uPosition       UV坐标的u起始位置
     * @param vPosition       UV坐标的v起始位置
     * @param spriteWidth     精灵图宽度
     * @param spriteHeight    精灵图高度
     * @param nineSliceWidth  九宫格切片宽度
     * @param nineSliceHeight 九宫格切片高度
     */
    public static void blitTiledSprite(
            GuiGraphicsExtractor guiGraphics,
            TextureAtlasSprite sprite,
            float x,
            float y,
            float blitOffset,
            float width,
            float height,
            float uPosition,
            float vPosition,
            float spriteWidth,
            float spriteHeight,
            float nineSliceWidth,
            float nineSliceHeight
    ) {
        if (width <= 0 || height <= 0) {
            return;
        }

        if (spriteWidth <= 0 || spriteHeight <= 0) {
            throw new IllegalArgumentException("Tiled sprite texture size must be positive, got " + spriteWidth + "x" + spriteHeight);
        }

        float i = 0f;
        while (i < width) {
            float j = min(spriteWidth, width - i);

            float k = 0f;
            while (k < height) {
                float l = min(spriteHeight, height - k);
                blitSprite(
                        guiGraphics,
                        sprite,
                        nineSliceWidth,
                        nineSliceHeight,
                        uPosition,
                        vPosition,
                        x + i,
                        y + k,
                        blitOffset,
                        j,
                        l
                );
                k += spriteHeight;
            }
            i += spriteWidth;
        }
    }

    /**
     * 绘制精灵图
     *
     * @param guiGraphics   GUI图形上下文
     * @param sprite        精灵图资源位置
     * @param textureWidth  纹理宽度
     * @param textureHeight 纹理高度
     * @param uPosition     UV坐标的u起始位置
     * @param vPosition     UV坐标的v起始位置
     * @param x             绘制位置x坐标
     * @param y             绘制位置y坐标
     * @param uWidth        UV坐标的u宽度
     * @param vHeight       UV坐标的v高度
     */
    public static void blitSprite(
            GuiGraphicsExtractor guiGraphics,
            Identifier sprite,
            float textureWidth,
            float textureHeight,
            float uPosition,
            float vPosition,
            float x,
            float y,
            float uWidth,
            float vHeight
    ) {
        blitSprite(guiGraphics, sprite, textureWidth, textureHeight, uPosition, vPosition, x, y, 0f, uWidth, vHeight);
    }

    /**
     * 绘制精灵图
     *
     * @param guiGraphics   GUI图形上下文
     * @param sprite        精灵图资源位置
     * @param textureWidth  纹理宽度
     * @param textureHeight 纹理高度
     * @param uPosition     UV坐标的u起始位置
     * @param vPosition     UV坐标的v起始位置
     * @param x             绘制位置x坐标
     * @param y             绘制位置y坐标
     * @param blitOffset    绘制偏移量
     * @param uWidth        UV坐标的u宽度
     * @param vHeight       UV坐标的v高度
     */
    public static void blitSprite(
            GuiGraphicsExtractor guiGraphics,
            Identifier sprite,
            float textureWidth,
            float textureHeight,
            float uPosition,
            float vPosition,
            float x,
            float y,
            float blitOffset,
            float uWidth,
            float vHeight
    ) {
        TextureAtlasSprite textureAtlasSprite = guiGraphics.getSprite(new net.minecraft.client.resources.model.sprite.SpriteId(net.minecraft.data.AtlasIds.GUI, sprite));
        GuiSpriteScaling guiSpriteScaling = textureAtlasSprite.contents().getAdditionalMetadata(net.minecraft.client.resources.metadata.gui.GuiMetadataSection.TYPE).orElse(net.minecraft.client.resources.metadata.gui.GuiMetadataSection.DEFAULT).scaling();

        if (guiSpriteScaling instanceof GuiSpriteScaling.Stretch) {
            blitSprite(
                    guiGraphics,
                    textureAtlasSprite,
                    textureWidth,
                    textureHeight,
                    uPosition,
                    vPosition,
                    x,
                    y,
                    blitOffset,
                    uWidth,
                    vHeight
            );
            return;
        }

        blitSprite(guiGraphics, textureAtlasSprite, x, y, blitOffset, uWidth, vHeight);
    }

    /**
     * 绘制精灵图
     *
     * @param guiGraphics   GUI图形上下文
     * @param sprite        纹理图集精灵
     * @param textureWidth  纹理宽度
     * @param textureHeight 纹理高度
     * @param uPosition     UV坐标的u起始位置
     * @param vPosition     UV坐标的v起始位置
     * @param x             绘制位置x坐标
     * @param y             绘制位置y坐标
     * @param blitOffset    绘制偏移量
     * @param uWidth        UV坐标的u宽度
     * @param vHeight       UV坐标的v高度
     */
    public static void blitSprite(
            GuiGraphicsExtractor guiGraphics,
            TextureAtlasSprite sprite,
            float textureWidth,
            float textureHeight,
            float uPosition,
            float vPosition,
            float x,
            float y,
            float blitOffset,
            float uWidth,
            float vHeight
    ) {
        if (uWidth == 0f || vHeight == 0f) {
            return;
        }
        innerBlit(
                guiGraphics,
                sprite.atlasLocation(),
                x,
                x + uWidth,
                y,
                y + vHeight,
                blitOffset,
                sprite.getU(uPosition / textureWidth),
                sprite.getU((uPosition + uWidth) / textureWidth),
                sprite.getV(vPosition / textureHeight),
                sprite.getV((vPosition + vHeight) / textureHeight)
        );
    }

    /**
     * 内部绘制方法，执行实际的顶点绘制操作
     *
     * @param guiGraphics   GUI图形上下文
     * @param atlasLocation 图集资源位置
     * @param x1            左侧x坐标
     * @param x2            右侧x坐标
     * @param y1            上方y坐标
     * @param y2            下方y坐标
     * @param blitOffset    绘制偏移量
     * @param minU          最小U坐标
     * @param maxU          最大U坐标
     * @param minV          最小V坐标
     * @param maxV          最大V坐标
     */
    private static void innerBlit(
            GuiGraphicsExtractor guiGraphics,
            Identifier atlasLocation,
            float x1,
            float x2,
            float y1,
            float y2,
            float blitOffset,
            float minU,
            float maxU,
            float minV,
            float maxV
    ) {
        if (x1 == x2 || y1 == y2) return;
        var pose = guiGraphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(x1, y1);
            pose.scale(x2 - x1, y2 - y1);
            guiGraphics.blit(atlasLocation, 0, 0, 1, 1, minU, maxU, minV, maxV);
        } finally {
            pose.popMatrix();
        }
    }

    /**
     * 绘制精灵图
     *
     * @param guiGraphics GUI图形上下文
     * @param sprite      纹理图集精灵
     * @param x           绘制位置x坐标
     * @param y           绘制位置y坐标
     * @param blitOffset  绘制偏移量
     * @param width       绘制宽度
     * @param height      绘制高度
     */
    public static void blitSprite(
            GuiGraphicsExtractor guiGraphics,
            TextureAtlasSprite sprite,
            float x,
            float y,
            float blitOffset,
            float width,
            float height
    ) {
        if (width == 0f || height == 0f) {
            return;
        }
        innerBlit(
                guiGraphics,
                sprite.atlasLocation(),
                x,
                x + width,
                y,
                y + height,
                blitOffset,
                sprite.getU0(),
                sprite.getU1(),
                sprite.getV0(),
                sprite.getV1()
        );
    }

    public static void fill(GuiGraphicsExtractor guiGraphics, float minX, float minY, float maxX, float maxY, int color) {
        fill(guiGraphics, minX, minY, maxX, maxY, 0f, color);
    }

    public static void fill(GuiGraphicsExtractor guiGraphics, float minX, float minY, float maxX, float maxY, float z, int color) {
        if (minX == maxX || minY == maxY) return;
        var pose = guiGraphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(Math.min(minX, maxX), Math.min(minY, maxY));
            pose.scale(Math.abs(maxX - minX), Math.abs(maxY - minY));
            guiGraphics.fill(0, 0, 1, 1, color);
        } finally {
            pose.popMatrix();
        }
    }

    public static void fill(
            GuiGraphicsExtractor guiGraphics,
            GuiPipeline renderType,
            float minX,
            float minY,
            float maxX,
            float maxY,
            float z,
            int color
    ) {
        submitQuad(guiGraphics, renderType, new float[]{minX, minY, minX, maxY, maxX, maxY, maxX, minY}, new int[]{color, color, color, color});
    }

    public static void fill(
            GuiGraphicsExtractor guiGraphics,
            GuiPipeline renderType,
            float minX,
            float minY,
            float maxX,
            float maxY,
            int color
    ) {
        fill(guiGraphics, renderType, minX, minY, maxX, maxY, 0f, color);
    }

    public static void fillGradient(
            GuiGraphicsExtractor guiGraphics,
            float x1,
            float y1,
            float x2,
            float y2,
            int colorFrom,
            int colorTo
    ) {
        fillGradient(guiGraphics, x1, y1, x2, y2, 0f, colorFrom, colorTo);
    }

    public static void fillGradient(
            GuiGraphicsExtractor guiGraphics,
            float x1,
            float y1,
            float x2,
            float y2,
            float z,
            int colorFrom,
            int colorTo
    ) {
        if (x1 == x2 || y1 == y2) return;
        var pose = guiGraphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(x1, y1);
            pose.scale(x2 - x1, y2 - y1);
            guiGraphics.fillGradient(0, 0, 1, 1, colorFrom, colorTo);
        } finally {
            pose.popMatrix();
        }
    }

    public static void fillGradient(
            GuiGraphicsExtractor guiGraphics,
            GuiPipeline renderType,
            float x1,
            float y1,
            float x2,
            float y2,
            int colorFrom,
            int colorTo,
            float z
    ) {
        submitQuad(guiGraphics, renderType, new float[]{x1, y1, x1, y2, x2, y2, x2, y1}, new int[]{colorFrom, colorTo, colorTo, colorFrom});
    }

    public static void fillGradient(
            GuiGraphicsExtractor guiGraphics,
            VertexConsumer consumer,
            float x1,
            float y1,
            float x2,
            float y2,
            float z,
            int colorFrom,
            int colorTo
    ) {
        var matrix4f = guiPoseMatrix(guiGraphics);
        consumer.addVertex(matrix4f, x1, y1, z).setColor(colorFrom);
        consumer.addVertex(matrix4f, x1, y2, z).setColor(colorTo);
        consumer.addVertex(matrix4f, x2, y2, z).setColor(colorTo);
        consumer.addVertex(matrix4f, x2, y1, z).setColor(colorFrom);
    }

    public static void fillRenderType(
            GuiGraphicsExtractor guiGraphics,
            GuiPipeline renderType,
            float x1,
            float y1,
            float x2,
            float y2,
            float z
    ) {
        submitQuad(guiGraphics, renderType, new float[]{x1, y1, x1, y2, x2, y2, x2, y1}, null);
    }

    public static void lineRenderType(
            GuiGraphicsExtractor guiGraphics,
            GuiPipeline renderType,
            float x1,
            float y1,
            float x2,
            float y2,
            float width,
            float z
    ) {
        // 计算线条的方向向量
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);

        if (len == 0) {
            return; // 避免除以零
        }

        // 计算垂直于线条方向的单位向量
        float nx = -dy / len * width / 2;
        float ny = dx / len * width / 2;

        // 绘制矩形的四个顶点（将线条视为有宽度的矩形）
        submitQuad(guiGraphics, renderType, new float[]{x1 - nx, y1 - ny, x1 + nx, y1 + ny, x2 + nx, y2 + ny, x2 - nx, y2 - ny}, null);
    }

    /**
     * 使用 Bresenham 直线算法绘制像素线。
     * 该函数通过计算像素点路径并逐个填充的方式，在两点之间绘制直线。
     *
     * @param guiGraphics 用于渲染的 GuiGraphicsExtractor 上下文对象
     * @param x0          起点的 X 坐标
     * @param y0          起点的 Y 坐标
     * @param x1          终点的 X 坐标
     * @param y1          终点的 Y 坐标
     * @param width       线条宽度（当前实现固定为单像素绘制，此参数暂未参与计算）
     * @param color       线条的颜色值
     */
    public static void drawPixelLine(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1, float width, int color) {
        // 初始化 Bresenham 算法所需的差值和步进方向
        int dx = Math.abs(x1 - x0); // 横坐标差
        int sx = x0 < x1 ? 1 : -1; // 横坐标步进方向
        int dy = -Math.abs(y1 - y0); // 纵坐标差
        int sy = y0 < y1 ? 1 : -1; // 纵坐标步进方向
        // 初始化误差累积项
        int err = dx + dy;

        // 遍历路径上的每个像素点
        while (true) {
            guiGraphics.fill(x0, y0, x0 + 1, y0 + 1, color);
            if (x0 == x1 && y0 == y1) {
                break;
            }

            // 根据误差项决定在 X 轴或 Y 轴方向的步进
            int e2 = err * 2;
            if (e2 >= dy) {
                err += dy;
                x0 += sx;
            }
            if (e2 <= dx) {
                err += dx;
                y0 += sy;
            }
        }
    }

    /**
     * Submit a position-only or position/color quad to the 26.4 GUI extraction queue.
     * The caller supplies a GUI pipeline compatible with the vertex attributes.
     * GUI ordering is now controlled by extraction order/strata rather than vertex Z.
     */
    private static void submitQuad(GuiGraphicsExtractor graphics, GuiPipeline pipeline, float[] points, int[] colors) {
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.peekScissorStack();
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
        Vector2f point = new Vector2f();
        for (int i = 0; i < 8; i += 2) {
            pose.transformPosition(points[i], points[i + 1], point);
            minX = Math.min(minX, point.x);
            minY = Math.min(minY, point.y);
            maxX = Math.max(maxX, point.x);
            maxY = Math.max(maxY, point.y);
        }
        int left = (int) Math.floor(minX), top = (int) Math.floor(minY);
        ScreenRectangle area = new ScreenRectangle(left, top, (int) Math.ceil(maxX) - left, (int) Math.ceil(maxY) - top);
        ScreenRectangle bounds = scissor == null ? area : scissor.intersection(area);
        if (bounds == null) return;
        graphics.submitGuiElementRenderState(new GuiElementRenderState() {
            @Override public GuiPipeline pipeline() { return pipeline; }
            @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
            @Override public ScreenRectangle scissorArea() { return scissor; }
            @Override public ScreenRectangle bounds() { return bounds; }
            @Override public void buildVertices(VertexConsumer consumer) {
                for (int i = 0; i < 4; i++) {
                    VertexConsumer vertex = consumer.addVertexWith2DPose(pose, points[i * 2], points[i * 2 + 1]);
                    if (colors != null) vertex.setColor(colors[i]);
                }
            }
        });
    }

    private static org.joml.Matrix4f guiPoseMatrix(GuiGraphicsExtractor graphics) {
        var p = graphics.pose();
        return new org.joml.Matrix4f()
                .m00(p.m00()).m01(p.m01())
                .m10(p.m10()).m11(p.m11())
                .m30(p.m20()).m31(p.m21());
    }
}