package win.demistorm.visual_health.client.renderer;

import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import win.demistorm.visual_health.VisualHealth;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class RenderTypeHelper {

    private RenderTypeHelper() {
    }

    private static final int MAX_GROUPS = 4096;
    private static final Map<RenderType, Unwrapped> UNWRAPPED = new ConcurrentHashMap<>();
    private static final Map<SwapGroup, RenderType> SWAP_GROUPS = new ConcurrentHashMap<>();

    @Nullable
    public static ResourceLocation extractTexture(RenderType renderType) {
        if (!(unwrap(renderType).inner() instanceof RenderType.CompositeRenderType composite)) {
            return null;
        }

        RenderType.CompositeState state = composite.state();
        RenderStateShard.EmptyTextureStateShard texState = state.textureState;

        if (texState instanceof RenderStateShard.TextureStateShard tss) {
            return tss.texture.orElse(null);
        }

        return null;
    }

    public static RenderType createWithTexture(RenderType original, ResourceLocation originalTexture, ResourceLocation newTexture) {
        SwapGroup group = new SwapGroup(original, newTexture);
        RenderType grouped = SWAP_GROUPS.get(group);
        if (grouped != null) return grouped;

        Unwrapped analysis = unwrap(original);
        if (SWAP_GROUPS.size() >= MAX_GROUPS) {
            VisualHealth.LOGGER.debug("Dropping {} swapped render type groups, cap reached", SWAP_GROUPS.size());
            SWAP_GROUPS.clear();
        }

        return SWAP_GROUPS.computeIfAbsent(group, key -> buildSwapped(analysis, originalTexture, newTexture));
    }

    private static Unwrapped unwrap(RenderType renderType) {
        Unwrapped analysis = UNWRAPPED.get(renderType);
        if (analysis != null) return analysis;

        if (UNWRAPPED.size() >= MAX_GROUPS) {
            VisualHealth.LOGGER.debug("Dropping {} unwrapped render types, cap reached", UNWRAPPED.size());
            UNWRAPPED.clear();
            SWAP_GROUPS.clear();
        }

        return UNWRAPPED.computeIfAbsent(renderType, RenderTypeHelper::analyze);
    }

    private static Unwrapped analyze(RenderType renderType) {
        List<WrapperLayer> layers = new ArrayList<>();
        RenderType inner = renderType;

        try {
            for (int depth = 0; depth < 8; depth++) {
                Method unwrapMethod = inner.getClass().getMethod("unwrap");
                RenderType unwrapped = (RenderType) unwrapMethod.invoke(inner);
                if (unwrapped == inner || unwrapped == null) break;

                layers.add(new WrapperLayer(inner.getClass(), inner.name, findExtraShard(inner)));
                inner = unwrapped;
            }
        } catch (Exception ignored) {}

        return new Unwrapped(inner, List.copyOf(layers));
    }

    private static RenderStateShard findExtraShard(RenderType wrapper) {
        for (Field f : wrapper.getClass().getDeclaredFields()) {
            if (f.getType() == RenderStateShard.class) {
                try {
                    f.setAccessible(true);
                    return (RenderStateShard) f.get(wrapper);
                } catch (Exception ignored) {}
            }
        }
        return null;
    }

    private static RenderType rewrap(RenderType inner, List<WrapperLayer> layers) {
        if (layers.isEmpty()) return inner;

        RenderType current = inner;
        for (int i = layers.size() - 1; i >= 0; i--) {
            WrapperLayer layer = layers.get(i);
            if (layer.extra == null) {
                VisualHealth.LOGGER.debug("VH rewrap: no extra shard for layer {}, skipping rewrap", layer.name);
                return inner;
            }
            try {
                Constructor<? extends RenderType> ctor = layer.wrapperClass
                        .getConstructor(String.class, RenderType.class, RenderStateShard.class);
                current = ctor.newInstance(layer.name, current, layer.extra);
            } catch (Exception e) {
                VisualHealth.LOGGER.debug("VH rewrap failed for {}: {}", layer.name, e.getMessage());
                return inner;
            }
        }
        return current;
    }

    private static RenderType buildSwapped(Unwrapped analysis, ResourceLocation originalTexture, ResourceLocation newTexture) {
        RenderType inner = analysis.inner();
        if (!(inner instanceof RenderType.CompositeRenderType composite)) {
            VisualHealth.LOGGER.debug("VH createWithTexture: unwrapped type is not CompositeRenderType, falling back");
            return inner;
        }

        RenderType.CompositeState origState = composite.state();

        RenderStateShard.EmptyTextureStateShard newTexState;
        if (origState.textureState instanceof RenderStateShard.TextureStateShard tss) {
            newTexState = new EtfAwareTextureStateShard(originalTexture, newTexture, tss.blur, tss.mipmap);
        } else {
            newTexState = new EtfAwareTextureStateShard(originalTexture, newTexture, false, false);
        }

        RenderType.CompositeState newState = RenderType.CompositeState.builder()
                .setTextureState(newTexState)
                .setShaderState(origState.shaderState)
                .setTransparencyState(origState.transparencyState)
                .setDepthTestState(origState.depthTestState)
                .setCullState(origState.cullState)
                .setLightmapState(origState.lightmapState)
                .setOverlayState(origState.overlayState)
                .setLayeringState(origState.layeringState)
                .setOutputState(origState.outputState)
                .setTexturingState(origState.texturingState)
                .setWriteMaskState(origState.writeMaskState)
                .setLineState(origState.lineState)
                .setColorLogicState(origState.colorLogicState)
                .createCompositeState(origState.outlineProperty);

        String name = composite.name;
        VertexFormat format = composite.format();
        VertexFormat.Mode mode = composite.mode();
        int bufferSize = composite.bufferSize();
        boolean affectsCrumbling = composite.affectsCrumbling();
        boolean sortOnUpload = shouldSortOnUpload(composite);

        RenderType.CompositeRenderType replacement =
                new RenderType.CompositeRenderType(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, newState);

        return rewrap(replacement, analysis.layers());
    }

    private static boolean shouldSortOnUpload(RenderType type) {
        try {
            for (Field f : RenderType.class.getDeclaredFields()) {
                if (f.getType() == boolean.class) {
                    f.setAccessible(true);
                    String fname = f.getName();
                    if (fname.contains("sort") || fname.contains("upload")) {
                        return f.getBoolean(type);
                    }
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    public static boolean shouldSkipRenderType(RenderType renderType) {
        RenderType unwrapped = unwrap(renderType).inner();

        if (!(unwrapped instanceof RenderType.CompositeRenderType)) {
            return true;
        }

        String name = unwrapped.name;

        return switch (name) {
            case "eyes", "entity_shadow", "beacon_beam", "energy_swirl",
                 "leash", "lightning", "armor_glint", "armor_entity_glint",
                 "glint_translucent", "glint", "glint_direct",
                 "entity_glint", "entity_glint_direct",
                 "end_portal", "end_gateway" -> true;
            default -> false;
        };
    }

    private record WrapperLayer(Class<? extends RenderType> wrapperClass, String name, RenderStateShard extra) {}

    private record Unwrapped(RenderType inner, List<WrapperLayer> layers) {}

    private record SwapGroup(RenderType original, ResourceLocation replacement) {}

    private static class EtfAwareTextureStateShard extends RenderStateShard.TextureStateShard {
        private final Optional<ResourceLocation> originalTexture;

        EtfAwareTextureStateShard(ResourceLocation original, ResourceLocation composited, boolean blur, boolean mipmap) {
            super(composited, blur, mipmap);
            this.originalTexture = Optional.of(original);
        }

        @Override
        public Optional<ResourceLocation> cutoutTexture() {
            return originalTexture;
        }
    }
}
