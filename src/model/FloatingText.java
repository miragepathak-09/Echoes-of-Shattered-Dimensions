package model;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

public class FloatingText {
    private static final Font FONT = new Font("SansSerif", Font.BOLD, 13);
    private double x;
    private double y;
    private final String text;
    private final Color color;
    private double life = 0.75;
    private final double maxLife = 0.75;

    public FloatingText(double x, double y, String text, Color color) {
        this.x = x;
        this.y = y;
        this.text = text;
        this.color = color;
    }

    public boolean update(double dt) {
        y -= 34.0 * dt;
        life -= dt;
        return life > 0;
    }

    public void render(Graphics2D g2) {
        int alpha = (int) Math.max(0, Math.min(255, (life / maxLife) * 255));
        g2.setFont(FONT);
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
        g2.drawString(text, (float) x, (float) y);
    }
}
