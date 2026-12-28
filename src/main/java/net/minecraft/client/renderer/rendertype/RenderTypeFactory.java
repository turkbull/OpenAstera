package net.minecraft.client.renderer.rendertype;

public final class RenderTypeFactory {
    private RenderTypeFactory() {
    }

    public static RenderType create(String name, RenderSetup setup) {
        return RenderType.create(name, setup);
    }
}
