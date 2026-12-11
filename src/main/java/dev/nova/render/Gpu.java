package dev.nova.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Tiny immediate-mode helper for the 1.21.11 render pipeline API.
 * Pattern copied from the Fabric docs ("Rendering in the World", 1.21.11).
 */
public final class Gpu {
    private Gpu() {}

    private static RenderPipeline make(String path, BlendFunction blend, DepthTestFunction depth) {
        return RenderPipelines.register(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("nova_client", "pipeline/" + path))
                .withBlend(blend)
                .withDepthTestFunction(depth)
                .withDepthWrite(false)
                .withCull(false)
                .build());
    }

    /** Alpha blended, depth tested (hidden behind terrain). */
    public static final RenderPipeline ALPHA = make("alpha", BlendFunction.TRANSLUCENT, DepthTestFunction.LEQUAL_DEPTH_TEST);
    /** Additive, depth tested. */
    public static final RenderPipeline ADD = make("add", BlendFunction.ADDITIVE, DepthTestFunction.LEQUAL_DEPTH_TEST);
    /** Alpha blended, visible through walls. */
    public static final RenderPipeline XRAY = make("xray", BlendFunction.TRANSLUCENT, DepthTestFunction.NO_DEPTH_TEST);

    private static final ByteBufferBuilder ALLOCATOR = new ByteBufferBuilder(RenderType.SMALL_BUFFER_SIZE);
    private static final Vector4f COLOR_MODULATOR = new Vector4f(1f, 1f, 1f, 1f);
    private static final Vector3f MODEL_OFFSET = new Vector3f();
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    private static MappableRingBuffer vertexBuffer;

    /** Call once at startup so pipelines are registered early. */
    public static void init() {}

    public static BufferBuilder begin(RenderPipeline pipeline) {
        return new BufferBuilder(ALLOCATOR, pipeline.getVertexFormatMode(), pipeline.getVertexFormat());
    }

    public static void end(RenderPipeline pipeline, BufferBuilder buffer) {
        MeshData built = buffer.build();
        if (built == null) return;
        Minecraft client = Minecraft.getInstance();
        MeshData.DrawState ds = built.drawState();
        VertexFormat format = ds.format();

        // upload vertices
        int size = ds.vertexCount() * format.getVertexSize();
        if (vertexBuffer == null || vertexBuffer.size() < size) {
            if (vertexBuffer != null) vertexBuffer.close();
            vertexBuffer = new MappableRingBuffer(() -> "nova_client vertices", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_MAP_WRITE, size);
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (GpuBuffer.MappedView view = encoder.mapBuffer(vertexBuffer.currentBuffer().slice(0, built.vertexBuffer().remaining()), false, true)) {
            MemoryUtil.memCopy(built.vertexBuffer(), view.data());
        }
        GpuBuffer vertices = vertexBuffer.currentBuffer();

        // sequential index buffer (quads) - keeps our emission order, no sorting
        RenderSystem.AutoStorageIndexBuffer shapeIndex = RenderSystem.getSequentialBuffer(pipeline.getVertexFormatMode());
        GpuBuffer indices = shapeIndex.getBuffer(ds.indexCount());
        VertexFormat.IndexType indexType = shapeIndex.type();

        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "nova_client draw", client.getMainRenderTarget().getColorTextureView(), OptionalInt.empty(),
                client.getMainRenderTarget().getDepthTextureView(), OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setVertexBuffer(0, vertices);
            pass.setIndexBuffer(indices, indexType);
            pass.drawIndexed(0 / format.getVertexSize(), 0, ds.indexCount(), 1);
        }
        built.close();
        vertexBuffer.rotate();
    }
}
