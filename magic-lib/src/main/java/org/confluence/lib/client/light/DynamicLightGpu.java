package org.confluence.lib.client.light;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import org.confluence.lib.client.DynamicLightDispatcher.LightSource;
import org.joml.Matrix4f;
import net.minecraft.world.phys.Vec3;

/**
 * GPU terrain-light injection is temporarily disabled for Minecraft 26.4.
 *
 * The old Program/ShaderInstance hooks were removed by the 26.4 rendering
 * pipeline migration. Dynamic lights continue to use DynamicLightDispatcher's
 * CPU light sampling path until the new RenderPipeline integration is ready.
 */
public final class DynamicLightGpu {
    private DynamicLightGpu() {}

    public static boolean terrainGpu() {
        return false;
    }

    public static boolean prepare() {
        return false;
    }

    public static void begin(Long2ObjectMap<LightSource[]> sources, Vec3 camera, Matrix4f view) {
        // CPU compatibility backend: no GPU upload is required.
    }

    public static void end() {
    }

    public static void clearWorld() {
    }

    public static void close() {
    }
}
