package quarry.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;

/** Match the original lightning pass, but never let transparent edges occlude later sprites. */
final class EspLight {
    static final RenderLayer LAYER=create();

    private static RenderLayer create(){
        try {
            var shader=Identifier.of("minecraft","core/rendertype_lightning");
            var pipeline=RenderPipeline.builder()
                .withLocation(Identifier.of("quarry_client","pipeline/esp_light"))
                .withVertexShader(shader).withFragmentShader(shader)
                .withUniform("DynamicTransforms",UniformType.UNIFORM_BUFFER)
                .withUniform("Projection",UniformType.UNIFORM_BUFFER)
                .withUniform("Fog",UniformType.UNIFORM_BUFFER)
                .withVertexFormat(VertexFormats.POSITION_COLOR,VertexFormat.DrawMode.QUADS)
                .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                .withDepthWrite(false).withCull(true).withBlend(BlendFunction.LIGHTNING).build();
            // The 1.21.11 factory is package private. Resolve by signature across mappings.
            var constructor=RenderLayer.class.getDeclaredConstructor(String.class,RenderSetup.class);
            constructor.setAccessible(true);
            return constructor.newInstance("quarry_esp_light",RenderSetup.builder(pipeline).build());
        } catch(ReflectiveOperationException | RuntimeException e){
            org.slf4j.LoggerFactory.getLogger("Quarry").warn("ESP using original lightning layer",e);
            return RenderLayers.lightning();
        }
    }
}
