package org.confluence.lib.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

@org.jspecify.annotations.NullMarked
public class DummyVertexConsumer implements VertexConsumer {
    public static final VertexConsumer INSTANCE = new DummyVertexConsumer();

    @Override
    public VertexConsumer setColor(int argb) {
        return this;
    }

    @Override
    public VertexConsumer setUv3(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        return this;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z){
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha){
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v){
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v){
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v){
        return this;
    }

    @Override
    public VertexConsumer setNormal(float normalX, float normalY, float normalZ){
        return this;
    }
}
