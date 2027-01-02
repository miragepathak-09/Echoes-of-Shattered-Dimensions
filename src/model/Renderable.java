package model;

import java.awt.Graphics2D;

/**
 * Common contract for every game object that paints itself onto the 2D canvas.
 * <p>
 * The render loop passes an already-configured {@link Graphics2D}, so implementations
 * only need to draw in their own local coordinate space without caring about camera,
 * scaling, or panel size.
 */
public interface Renderable {

    /**
     * Paints this object onto the supplied graphics context.
     *
     * @param g2 the target graphics context prepared by the current render pass
     */
    void render(Graphics2D g2);
}
