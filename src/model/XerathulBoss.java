package model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * Final boss — Xerathul, the Architect of Infinity.
 * <p>
 * A floating glaive-wielding boss whose kit is built around geometry: prism slashes
 * that fire crescent projectiles, a spatial shift that teleports and sweeps, cube
 * barrages, ground tesseract beams, and orbiting cubes. Phase 3 widens barrages
 * and adds extra beams, while phases 2+ chain a second prism strike.
 */
public class XerathulBoss extends BossEntity {
    private static final Color PRISM = new Color(142, 224, 255);
    private static final Color PRISM_PALE = new Color(232, 248, 255);

    public XerathulBoss(double x, double y) {
        super("XERATHUL", "THE ARCHITECT OF INFINITY", 3, 1120, 1.30, 24.0,
                BossLook.of(new Color(26, 40, 68), new Color(18, 28, 52), new Color(196, 226, 250), PRISM,
                        new Color(140, 184, 222), PRISM_PALE, new Color(232, 250, 255)));
        setX(Math.max(GameLimits.MIN_X + 90, Math.min(GameLimits.MAX_X - 90, x)));
        setY(GameLimits.FLOOR_Y);
    }

    @Override
    public void beginCombat() {
        super.beginCombat();
    }

    /**
     * Spawns projectiles and hazards once the current telegraph completes.
     * Offsets are clamped to the arena bounds so patterns never spawn off-screen.
     */
    @Override
    protected void onTelegraphRelease(PlayerEntity player, List<Projectile> projectiles, List<HazardZone> hazards) {
        switch (action) {
            case "prism_a" -> {
                queueStrike(19, 172, 0.8, previewAim, 360, true, 30);
                double ox = getX() + Math.cos(previewAim) * 44;
                double oy = getBodyCenterY() + Math.sin(previewAim) * 44;
                projectiles.add(new Projectile(ox, oy, Math.cos(previewAim) * 720, Math.sin(previewAim) * 720,
                        scaleDamage(12), false, PRISM, 36, Projectile.Kind.CRESCENT, 1.5, previewAim, 0.0));
                actionTimer = phase == 1 ? 0.30 : 0.20;
            }
            case "prism_b" -> {
                queueStrike(16, 178, 0.85, previewAim, 300, true, 28);
                actionTimer = 0.26;
            }
            case "spatial_shift" -> {
                teleportNear(player, 176);
                double aim = aimAt(player);
                double ox = getX() + Math.cos(aim) * 44;
                double oy = getBodyCenterY() + Math.sin(aim) * 44;
                projectiles.add(new Projectile(ox, oy, Math.cos(aim) * 740, Math.sin(aim) * 740,
                        scaleDamage(14), false, PRISM_PALE, 32, Projectile.Kind.CRESCENT, 1.4, aim, 0.0));
                double dir = player.getX() >= getX() ? 1.0 : -1.0;
                hazards.add(new HazardZone(HazardZone.Kind.CHAIN_BAND, getX() + dir * 130, GameLimits.FLOOR_Y - 56,
                        dir * 540, scaleDamage(14), 56, 130, 0.30, 1.9, PRISM));
                actionTimer = 0.34;
            }
            case "cube_barrage" -> {
                double[] offs = phase == 3 ? new double[]{-240, -120, 0, 120, 240} : new double[]{-120, 0, 120};
                for (double off : offs) {
                    double cx = Math.max(76, Math.min(1204, player.getX() + off));
                    hazards.add(HazardZone.cubeFall(cx, GameLimits.FLOOR_Y, 78, scaleDamage(16), 0.52, PRISM));
                }
                actionTimer = 0.62;
            }
            case "tesseract_beam" -> {
                double[] offs = phase == 3 ? new double[]{-150, 0, 150} : new double[]{0};
                for (double off : offs) {
                    double cx = Math.max(70, Math.min(1210, player.getX() + off));
                    hazards.add(HazardZone.beam(cx, GameLimits.FLOOR_Y, 76, scaleDamage(20), 0.42, PRISM));
                }
                actionTimer = 0.68;
            }
            case "cube_orbit" -> {
                double cx = getX();
                double cy = getBodyCenterY();
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3.0 + 0.32;
                    projectiles.add(new Projectile(cx + Math.cos(a) * 40, cy + Math.sin(a) * 40,
                            Math.cos(a) * 460, Math.sin(a) * 460, scaleDamage(13), false, PRISM, 15,
                            Projectile.Kind.CUBE, 2.5, i * 0.5, 2.6));
                }
                hazards.add(HazardZone.cubeFall(Math.max(76, player.getX() - 150), GameLimits.FLOOR_Y, 74,
                        scaleDamage(15), 0.50, PRISM));
                hazards.add(HazardZone.cubeFall(Math.min(1204, player.getX() + 150), GameLimits.FLOOR_Y, 74,
                        scaleDamage(15), 0.50, PRISM));
                actionTimer = 0.62;
            }
            default -> actionTimer = 0.18;
        }
    }

    /**
     * Boss AI state machine. Xerathul keeps a preferred spacing, randomly spatial-shifts
     * when the player is far, and otherwise cycles through its geometric attacks with
     * a shorter rotation in earlier phases.
     */
    @Override
    protected void updateAttack(PlayerEntity player, double dt, List<Projectile> projectiles, List<HazardZone> hazards) {
        if (actionTimer > 0) actionTimer = Math.max(0.0, actionTimer - dt);
        if (telegraphTimer > 0) return;

        switch (action) {
            case "choose" -> {
                if (actionTimer > 0) {
                    moveToward(player.getX() > getX() ? player.getX() - 220 : player.getX() + 220, phase == 3 ? 510 : 420, dt);
                    break;
                }
                if (Math.abs(player.getX() - getX()) > 240) {
                    if (bossRng.nextDouble() < 0.28) {
                        action = "spatial_shift";
                        beginTelegraph(0.18);
                        break;
                    }
                    moveToward(player.getX() > getX() ? player.getX() - 220 : player.getX() + 220, phase == 3 ? 510 : 420, dt);
                    break;
                }
                int count = phase == 1 ? 3 : (phase == 2 ? 4 : 5);
                patternCounter++;
                int pattern = patternCounter % count;
                if (pattern == 0) {
                    action = "prism_a";
                    beginMeleeTelegraph(player, phase == 1 ? 0.24 : 0.18, 172, 0.8);
                } else if (pattern == 1) {
                    action = "cube_barrage";
                    beginTelegraph(0.34);
                } else if (pattern == 2) {
                    action = "spatial_shift";
                    beginTelegraph(0.20);
                } else if (pattern == 3) {
                    action = "tesseract_beam";
                    beginTelegraph(0.30);
                } else {
                    action = "cube_orbit";
                    beginTelegraph(0.30);
                }
            }
            case "prism_a" -> {
                if (actionTimer <= 0) {
                    if (phase >= 2) {
                        action = "prism_b";
                        beginMeleeTelegraph(player, 0.16, 178, 0.85);
                    } else {
                        action = "recover";
                        actionTimer = 0.22;
                    }
                }
            }
            case "prism_b", "spatial_shift", "cube_barrage", "tesseract_beam", "cube_orbit" -> {
                if (actionTimer <= 0) {
                    action = "recover";
                    actionTimer = 0.14;
                }
            }
            case "recover" -> {
                if (actionTimer <= 0) {
                    action = "choose";
                    actionTimer = patternPause();
                }
            }
            default -> {
                action = "choose";
                actionTimer = 0.15;
            }
        }
    }

    /**
     * Draws the robed, polygonal boss together with its halo, orbiting cubes and
     * prism glaive. Arm and weapon transforms react to prism/casting actions and
     * the windup ratio of the active telegraph.
     */
    @Override
    protected void drawBody(Graphics2D g2, double t, double tel) {
        boolean prism = action.startsWith("prism");
        boolean casting = action.equals("cube_barrage") || action.equals("tesseract_beam")
                || action.equals("cube_orbit") || action.equals("spatial_shift");
        boolean winding = telegraphTimer > 0 && (prism || casting);
        boolean released = telegraphTimer <= 0 && actionTimer > 0 && (prism || casting);

        double handX = 60;
        double handY = -112;
        double glaiveAng = 0.55;
        if (prism && winding) {
            double k = FighterArt.easeOut(getTelegraphRatio());
            handX = FighterArt.lerp(60, 4, k);
            handY = FighterArt.lerp(-112, -186, k);
            glaiveAng = FighterArt.lerp(0.55, -2.35, k);
        } else if (prism && released) {
            handX = 92;
            handY = -108;
            glaiveAng = 0.8;
        } else if (casting && winding) {
            double k = FighterArt.easeOut(getTelegraphRatio());
            handX = FighterArt.lerp(60, 22, k);
            handY = FighterArt.lerp(-112, -198, k);
            glaiveAng = FighterArt.lerp(0.55, -1.5, k);
        } else if (casting && released) {
            handX = 56;
            handY = -122;
            glaiveAng = -0.22;
        }

        double bob = Math.sin(t * 1.7) * 3.2;
        double hipY = -98 + bob;
        double shY = -152 + bob;
        double lean = prism ? (released ? 0.24 : (winding ? -0.10 : 0.03)) : (casting && winding ? -0.07 : 0.03);
        double leanOff = lean * 24;
        double hx = 8 + leanOff * 1.2;
        double hy = shY - 27;

        drawHalo(g2, 0, hy - 4, t, 1.0);
        FighterArt.drawCape(g2, -26 + leanOff, shY + 16, -1, 126, 22 + Math.sin(t * 2.2) * 5,
                t * 3.2, look.cloth, look.trim);

        Path2D robe = new Path2D.Double();
        robe.moveTo(-18, hipY);
        robe.quadTo(-34, -54, -44, -4 + Math.sin(t * 2.0) * 4);
        robe.lineTo(-26, -10);
        robe.lineTo(-12, -3 + Math.sin(t * 2.0 + 1.0) * 4);
        robe.lineTo(2, -10);
        robe.lineTo(16, -3 + Math.sin(t * 2.0 + 2.0) * 4);
        robe.lineTo(30, -10);
        robe.lineTo(42, -4 + Math.sin(t * 2.0 + 0.7) * 4);
        robe.quadTo(28, -56, 18, hipY);
        robe.closePath();
        g2.setPaint(new GradientPaint(0, (float) hipY, look.armorLight, 0, 0, look.armorDark));
        g2.fill(robe);
        g2.setColor(new Color(8, 10, 18, 235));
        g2.setStroke(new BasicStroke(2.0f));
        g2.draw(robe);
        g2.setColor(look.trim);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(new Line2D.Double(-14, hipY + 12, -30, -16));
        g2.draw(new Line2D.Double(14, hipY + 12, 30, -16));

        double backHandX = casting ? 30 : -16;
        double backHandY = casting && winding ? -172 : -104;
        drawLimb(g2, -20 + leanOff, shY + 12, -30 + leanOff, shY + 44, 13, look.armorDark);
        drawLimb(g2, -30 + leanOff, shY + 44, backHandX, backHandY, 11, look.armorDark);
        FighterArt.drawGauntletHand(g2, backHandX, backHandY, 0.2, 1.15, look.armorDark, look.trim, PRISM_PALE);

        Path2D torso = new Path2D.Double();
        torso.moveTo(-17, hipY + 4);
        torso.lineTo(-30 + leanOff, shY + 8);
        torso.lineTo(-8 + leanOff, shY - 10);
        torso.lineTo(8 + leanOff, shY - 10);
        torso.lineTo(30 + leanOff, shY + 8);
        torso.lineTo(17, hipY + 4);
        torso.closePath();
        g2.setPaint(new GradientPaint((float) leanOff, (float) shY, look.armorLight, 0, (float) hipY, look.armorDark));
        g2.fill(torso);
        g2.setColor(new Color(8, 10, 18, 235));
        g2.setStroke(new BasicStroke(2.0f));
        g2.draw(torso);

        double gx = leanOff + 1;
        double gy = shY + 26;
        Path2D core = new Path2D.Double();
        core.moveTo(gx, gy - 13);
        core.lineTo(gx + 10, gy);
        core.lineTo(gx, gy + 13);
        core.lineTo(gx - 10, gy);
        core.closePath();
        g2.setColor(look.armorDark);
        g2.fill(core);
        g2.setColor(look.trim);
        g2.draw(core);
        double pulse = 0.7 + 0.3 * Math.sin(t * 4.0 + tel * 4.0);
        g2.setColor(new Color(look.glow.getRed(), look.glow.getGreen(), look.glow.getBlue(), (int) (210 * pulse)));
        g2.fill(new Ellipse2D.Double(gx - 5, gy - 5, 10, 10));
        g2.setColor(PRISM_PALE);
        g2.fill(new Ellipse2D.Double(gx - 2.4, gy - 2.4, 4.8, 4.8));
        glowCracks(g2, leanOff, 0, new double[][]{{-16, shY + 18}, {-8, shY + 38}, {-16, shY + 54}}, 160, 1.8f);
        glowCracks(g2, leanOff, 0, new double[][]{{16, shY + 18}, {9, shY + 40}, {15, shY + 58}}, 150, 1.6f);

        Path2D shL = new Path2D.Double();
        shL.moveTo(-42 + leanOff, shY + 16);
        shL.lineTo(-34 + leanOff, shY - 16);
        shL.lineTo(-16 + leanOff, shY + 4);
        shL.lineTo(-22 + leanOff, shY + 20);
        shL.closePath();
        g2.setColor(look.armorLight);
        g2.fill(shL);
        Path2D shR = new Path2D.Double();
        shR.moveTo(42 + leanOff, shY + 16);
        shR.lineTo(34 + leanOff, shY - 16);
        shR.lineTo(16 + leanOff, shY + 4);
        shR.lineTo(22 + leanOff, shY + 20);
        shR.closePath();
        g2.fill(shR);
        g2.setColor(look.trim);
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(shL);
        g2.draw(shR);

        drawLimb(g2, leanOff + 2, shY + 2, hx - 1, hy + 14, 11, look.armorDark);
        Path2D collar = new Path2D.Double();
        collar.moveTo(hx - 16, hy + 12);
        collar.lineTo(hx - 20, hy - 8);
        collar.lineTo(hx - 8, hy + 2);
        collar.lineTo(hx + 8, hy + 2);
        collar.lineTo(hx + 18, hy - 8);
        collar.lineTo(hx + 14, hy + 12);
        collar.closePath();
        g2.setColor(look.armorDark);
        g2.fill(collar);
        g2.setColor(look.trim);
        g2.draw(collar);

        Path2D polyHead = new Path2D.Double();
        polyHead.moveTo(hx, hy - 22);
        polyHead.lineTo(hx + 14, hy - 6);
        polyHead.lineTo(hx + 8, hy + 11);
        polyHead.lineTo(hx - 8, hy + 11);
        polyHead.lineTo(hx - 14, hy - 6);
        polyHead.closePath();
        g2.setPaint(new GradientPaint((float) hx, (float) (hy - 22), look.armorLight, (float) hx, (float) (hy + 11), look.armorDark));
        g2.fill(polyHead);
        g2.setColor(PRISM_PALE);
        g2.setStroke(new BasicStroke(1.8f));
        g2.draw(polyHead);
        g2.draw(new Line2D.Double(hx, hy - 22, hx, hy + 11));
        g2.draw(new Line2D.Double(hx - 14, hy - 6, hx + 14, hy - 6));
        g2.setColor(PRISM);
        g2.fill(new Ellipse2D.Double(hx - 4.5, hy - 9, 9, 9));
        g2.setColor(PRISM_PALE);
        g2.fill(new Ellipse2D.Double(hx - 2, hy - 6.5, 4, 4));

        double shFX = 22 + leanOff;
        double shFY = shY + 12;
        double[] elbow = FighterArt.joint(shFX, shFY, handX, handY, 32, 32, 1);
        drawLimb(g2, shFX, shFY, elbow[0], elbow[1], 14, look.armor);
        drawLimb(g2, elbow[0], elbow[1], handX, handY, 12, look.armorLight);

        int glowAlpha = (int) (95 + 65 * tel + 25 * Math.sin(t * 3.2));
        FighterArt.drawWeapon(g2, FighterArt.Weapon.GLAIVE, handX, handY, glaiveAng, 1.42,
                look.steel, look.edge, look.glow, glowAlpha);
        FighterArt.drawGauntletHand(g2, handX, handY, glaiveAng, 1.35, look.armor, look.trim, PRISM_PALE);

        double c = Math.cos(glaiveAng);
        double s = Math.sin(glaiveAng);
        Path2D bladeTip = new Path2D.Double();
        double bx = handX + c * 96;
        double by = handY + s * 96;
        bladeTip.moveTo(bx + c * 26, by + s * 26);
        bladeTip.lineTo(bx - s * 24, by + c * 24);
        bladeTip.lineTo(bx + c * 40, by + s * 40);
        bladeTip.lineTo(bx + s * 14, by - c * 14);
        bladeTip.closePath();
        g2.setColor(new Color(PRISM.getRed(), PRISM.getGreen(), PRISM.getBlue(), 200));
        g2.fill(bladeTip);
        FighterArt.drawGlint(g2, bx + c * 30, by + s * 30, (11 + 10 * tel) * (0.8 + 0.2 * Math.sin(t * 7)),
                0.6 + 0.4 * tel, PRISM_PALE);

        for (int i = 0; i < 4; i++) {
            double a = t * 1.4 + i * Math.PI * 0.5;
            if (Math.sin(a) > 0) {
                drawOrbitCube(g2, Math.cos(a) * 76, -116 + Math.sin(a) * 44, 13, a, t, i);
            }
        }
        if (casting && winding) {
            double k = getTelegraphRatio();
            drawHalo(g2, 0, handY, t * 2.2, 0.4 + 0.6 * k);
        }
    }

    /**
     * Paints two counter-rotating geometric halos around the given center point.
     */
    private void drawHalo(Graphics2D g2, double cx, double cy, double t, double strength) {
        for (int i = 0; i < 2; i++) {
            AffineTransform old = g2.getTransform();
            g2.translate(cx, cy);
            g2.rotate(t * (i == 0 ? 0.55 : -0.4) + i * 0.5);
            double r = i == 0 ? 58 : 78;
            g2.setColor(new Color(PRISM.getRed(), PRISM.getGreen(), PRISM.getBlue(), (int) ((i == 0 ? 115 : 75) * strength)));
            g2.setStroke(new BasicStroke(i == 0 ? 2.6f : 1.8f));
            g2.draw(new Rectangle2D.Double(-r, -r, r * 2, r * 2));
            g2.setColor(new Color(look.trim.getRed(), look.trim.getGreen(), look.trim.getBlue(), (int) (170 * strength)));
            g2.fill(new Ellipse2D.Double(-r - 3, -3, 6, 6));
            g2.fill(new Ellipse2D.Double(r - 3, -3, 6, 6));
            g2.fill(new Ellipse2D.Double(-3, -r - 3, 6, 6));
            g2.fill(new Ellipse2D.Double(-3, r - 3, 6, 6));
            g2.setTransform(old);
        }
    }

    /**
     * Draws one spinning cube in the boss's orbiting set, bobbing with a per-index phase.
     */
    private void drawOrbitCube(Graphics2D g2, double x, double y, double size, double angle, double t, int idx) {
        AffineTransform old = g2.getTransform();
        g2.translate(x, y + Math.sin(t * 2.4 + idx) * 2.5);
        g2.rotate(angle * 1.2 + t * 0.9);
        g2.setColor(look.armorLight);
        g2.fill(new Rectangle2D.Double(-size, -size, size * 2, size * 2));
        g2.setColor(new Color(14, 24, 42, 235));
        g2.fill(new Rectangle2D.Double(-size * 0.62, -size * 0.62, size * 1.24, size * 1.24));
        g2.setColor(PRISM_PALE);
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(new Rectangle2D.Double(-size, -size, size * 2, size * 2));
        g2.setColor(look.glow);
        g2.fill(new Ellipse2D.Double(-size * 0.25, -size * 0.25, size * 0.5, size * 0.5));
        g2.setTransform(old);
    }
}
