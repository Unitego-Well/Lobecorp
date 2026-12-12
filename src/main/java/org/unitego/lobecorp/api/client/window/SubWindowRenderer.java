package org.unitego.lobecorp.api.client.window;

@FunctionalInterface
public interface SubWindowRenderer {
    void render(SubWindowRenderContext context);
}
