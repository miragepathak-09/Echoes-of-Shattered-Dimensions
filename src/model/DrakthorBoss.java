package model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

public class DrakthorBoss extends BossEntity {
    private static final Color EMBER = new Color(255, 140, 62);

    public DrakthorBoss(double x, double y) {
        super("DRAKTHOR", "THE ASHEN KING", 0, 620, 1.32, 0.0,
                BossLook.of(new Color(28, 22, 24), new Color(110, 24, 22), new Color(196, 130, 74), EMBER,
                        new Color(52, 42, 40), new Color(255, 174, 96), new Color(255, 224, 152)));
        setX(Math.max(GameLimits.MIN_X + 80, Math.min(GameLimits.MAX_X - 80, x)));
        setY(GameLimits.FLOOR_Y);
    }

    @Override
    public void beginCombat() {
        super.beginCombat();
    }

    @Override
    protected void onTelegraphRelease(PlayerEntity player, List<Projectile> projectiles, List<HazardZone> hazards) {
        counterStanceActive = false;
        switch (action) {
            case "cleave_a" -> {
                queueStrike(16, 154, 0.85, previewAim, 320, true, 32);
                actionTimer = phase == 3 ? 0.14 : 0.20;
            }
            case "cleave_b" -> {
                queueStrike(14, 150, 0.9, previewAim, 280, true, 28);
                actionTimer = 0.20;
            }
            case "cleave_c" -> {
                queueStrike(16, 158, 0.95, previewAim, 430, true, 34);
                actionTimer = 0.26;
            }
            case "erupt" -> {
                int columns = phase == 1 ? 3 : (phase == 2 ? 4 : 5);
                double spacing = 96;
                double start = player.getX() - spacing * (columns - 1) / 2.0;
                for (int i = 0; i < columns; i++) {
                    double cx = Math.max(76, Math.min(1204, start + spacing * i));
                    hazards.add(HazardZone.explosion(cx, GameLimits.FLOOR_Y, 60, scaleDamage(14), 0.42, EMBER));
                }
                actionTimer = 0.55;
            }
            case "shock" -> {
                double speed = phase == 3 ? 640 : 560;
                hazards.add(HazardZone.shockwave(getX() - 46, GameLimits.FLOOR_Y, -1, speed, scaleDamage(15), EMBER));
                hazards.add(HazardZone.shockwave(getX() + 46, GameLimits.FLOOR_Y, 1, speed, scaleDamage(15), EMBER));
                actionTimer = 0.48;
            }
            case "meteor" -> {
                double[] xs = {player.getX(), player.getX() - 150, player.getX() + 150};
                for (double mx : xs) {
                    double cx = Math.max(80, Math.min(1200, mx));
                    hazards.add(HazardZone.meteor(cx, GameLimits.FLOOR_Y, 58, scaleDamage(16), 0.54, EMBER));
                }
                actionTimer = 0.65;
            }
            case "counter" -> {
                counterStanceActive = true;
                actionTimer = 0.40;
            }
            case "ash_blink" -> {
                teleportNear(player, 118);
                previewAim = aimAt(player);
                queueStrike(16, 162, 0.92, previewAim, 360, true, 34);
                actionTimer = 0.22;
            }
            default -> actionTimer = 0.14;
        }
    }

    @Override
    protected void updateAttack(PlayerEntity player, double dt, List<Projectile> projectiles, List<HazardZone> hazards) {
        if (actionTimer > 0) actionTimer = Math.max(0.0, actionTimer - dt);
        if (telegraphTimer > 0) return;

        switch (action) {
            case "choose" -> {
                if (actionTimer > 0) {
                    moveToward(player.getX(), phase == 3 ? 440 : 370, dt);
                    break;
                }
                if (Math.abs(player.getX() - getX()) > 195) {
                    if (bossRng.nextDouble() < 0.20) {
                        action = "ash_blink";
                        beginTelegraph(0.20);
                        break;
                    }
                    moveToward(player.getX(), phase == 3 ? 440 : 370, dt);
                    break;
                }
                int count = phase == 1 ? 3 : (phase == 2 ? 4 : 5);
                patternCounter++;
                int pattern = patternCounter % count;
                if (pattern == 0) {
                    action = "cleave_a";
                    beginMeleeTelegraph(player, phase == 1 ? 0.26 : (phase == 2 ? 0.22 : 0.18), 154, 0.85);
                } else if (pattern == 1) {
                    action = "erupt";
                    beginTelegraph(phase == 1 ? 0.34 : 0.26);
                } else if (pattern == 2) {
                    action = "ash_blink";
                    beginTelegraph(0.20);
                } else if (pattern == 3) {
                    action = "counter";
                    beginTelegraph(0.18);
                } else {
                    action = "shock";
                    beginTelegraph(0.28);
                }
            }
            case "cleave_a" -> {
                if (actionTimer <= 0) {
                    action = "cleave_b";
                    beginMeleeTelegraph(player, phase == 1 ? 0.20 : 0.16, 150, 0.9);
                }
            }
            case "cleave_b" -> {
                if (actionTimer <= 0) {
                    if (phase >= 3) {
                        action = "cleave_c";
                        beginMeleeTelegraph(player, 0.16, 158, 0.95);
                    } else {
                        action = "recover";
                        actionTimer = phase == 1 ? 0.24 : 0.18;
                    }
                }
            }
            case "counter" -> {
                if (actionTimer <= 0) {
                    counterStanceActive = false;
                    if (Math.abs(player.getX() - getX()) <= 185) {
                        action = "cleave_a";
                        beginMeleeTelegraph(player, 0.18, 158, 0.92);
                    } else {
                        action = "recover";
                        actionTimer = 0.16;
                    }
                }
            }
            case "cleave_c", "erupt", "shock", "meteor", "ash_blink" -> {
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
                actionTimer = 0.14;
            }
        }
    }

    @Override
    protected void drawBody(Graphics2D g2, double t, double tel) {
        boolean cleaving = action.startsWith("cleave");
        boolean casting = action.startsWith("erupt") || action.startsWith("shock") || action.startsWith("meteor");
        double handX = 56;
        double handY = -96;
        double bladeAng = 0.55;
        boolean winding = telegraphTimer > 0 && (cleaving || casting);
        boolean released = telegraphTimer <= 0 && actionTimer > 0 && (cleaving || casting);

        if (counterStanceActive) {
            handX = 36;
            handY = -124;
            bladeAng = -1.45;
        } else if (cleaving && winding) {
            double k = FighterArt.easeOut(getTelegraphRatio());
            handX = FighterArt.lerp(56, 4, k);
            handY = FighterArt.lerp(-96, -152, k);
            bladeAng = FighterArt.lerp(0.55, -2.35, k);
        } else if (cleaving && released) {
            handX = 72;
            handY = -88;
            bladeAng = 0.85;
        } else if (casting && winding) {
            double k = FighterArt.easeOut(getTelegraphRatio());
            handX = FighterArt.lerp(56, 12, k);
            handY = FighterArt.lerp(-96, -156, k);
            bladeAng = FighterArt.lerp(0.55, -1.55, k);
        } else if (casting && released) {
            handX = 54;
            handY = -76;
            bladeAng = 1.18;
        }

        double bob = Math.sin(t * 2.0) * 2.0;
        double hipY = -88 + bob;
        double shY = -142 + bob;
        double lean = cleaving && winding ? -0.10 : (cleaving && released ? 0.24 : 0.04);
        double leanOff = lean * 26;

        FighterArt.drawCape(g2, -16, shY + 10, -1, 122, 22 + Math.sin(t * 2.6) * 6 + (released ? 20 : 0),
                t * 4.0, look.cloth, look.trim);

        for (int i = 0; i < 2; i++) {
            boolean back = i == 0;
            double hipX = back ? -9 : 9;
            double fx = back ? -26 : 24;
            double[] knee = FighterArt.joint(hipX, hipY, fx, 0, 46, 46, -1);
            drawLimb(g2, hipX, hipY, knee[0], knee[1], 21, back ? look.armorDark : look.armor);
            drawLimb(g2, knee[0], knee[1], fx, -7, 17, back ? look.armorDark : look.armor);
            g2.setColor(look.glow);
            g2.fill(new Ellipse2D.Double(knee[0] - 2.4, knee[1] - 2.4, 4.8, 4.8));
            FighterArt.drawArmoredBoot(g2, fx, -4, 0.0, 1.45, back ? look.armorDark : look.armor, look.trim, look.glow);
        }

        double supportX = FighterArt.lerp(22, handX, 0.62);
        double supportY = FighterArt.lerp(shY + 10, handY, 0.62) + 8;
        drawLimb(g2, -22, shY + 12, -18, shY + 50, 17, look.armorDark);
        drawLimb(g2, -18, shY + 50, supportX, supportY, 15, look.armorDark);

        Path2D torso = new Path2D.Double();
        torso.moveTo(-21, hipY + 4);
        torso.quadTo(-26 + leanOff * 0.4, (hipY + shY) * 0.5, -36 + leanOff, shY + 6);
        torso.quadTo(leanOff, shY - 14, 36 + leanOff, shY + 6);
        torso.quadTo(26 + leanOff * 0.4, (hipY + shY) * 0.5, 21, hipY + 4);
        torso.closePath();
        g2.setPaint(new GradientPaint((float) leanOff, (float) shY, look.armorLight, 0, (float) hipY, look.armorDark));
        g2.fill(torso);
        g2.setColor(new Color(8, 6, 10, 240));
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(torso);

        g2.setColor(look.armorDark);
        g2.setStroke(new BasicStroke(4.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(-20, hipY - 2, 20, hipY - 2));
        g2.setColor(look.armorDark);
        g2.fill(new RoundRectangle2D.Double(-9, hipY - 8, 18, 10, 3, 3));
        g2.setColor(FighterArt.alpha(look.trim, 140));
        g2.draw(new RoundRectangle2D.Double(-9, hipY - 8, 18, 10, 3, 3));
        g2.setColor(look.glow);
        g2.fill(new Ellipse2D.Double(leanOff + 1, shY + 22, 6, 6));

        glowCracks(g2, leanOff, 0, new double[][]{
                {-16, shY + 16}, {-8, shY + 30}, {-13, shY + 42}, {-4, shY + 54}
        }, 210, 2.2f);
        glowCracks(g2, leanOff, 0, new double[][]{
                {12, shY + 20}, {19, shY + 34}, {14, shY + 48}, {21, shY + 60}
        }, 190, 1.9f);

        Path2D pL = new Path2D.Double();
        pL.moveTo(-54 + leanOff, shY + 16);
        pL.lineTo(-42 + leanOff, shY - 18);
        pL.lineTo(-22 + leanOff, shY - 4);
        pL.lineTo(-28 + leanOff, shY + 22);
        pL.closePath();
        g2.setPaint(new GradientPaint((float) (-42 + leanOff), (float) (shY - 16), new Color(46, 34, 34),
                (float) (-42 + leanOff), (float) (shY + 20), look.armorDark));
        g2.fill(pL);
        g2.setColor(FighterArt.alpha(look.trim, 115));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(pL);

        Path2D pR = new Path2D.Double();
        pR.moveTo(54 + leanOff, shY + 16);
        pR.lineTo(42 + leanOff, shY - 18);
        pR.lineTo(22 + leanOff, shY - 4);
        pR.lineTo(28 + leanOff, shY + 22);
        pR.closePath();
        g2.setPaint(new GradientPaint((float) (42 + leanOff), (float) (shY - 16), new Color(46, 34, 34),
                (float) (42 + leanOff), (float) (shY + 20), look.armorDark));
        g2.fill(pR);
        g2.setColor(FighterArt.alpha(look.trim, 115));
        g2.draw(pR);

        for (int i = 0; i < 3; i++) {
            Path2D spike = new Path2D.Double();
            double bx = -46 + leanOff + i * 9;
            spike.moveTo(bx, shY);
            spike.lineTo(bx - 7, shY - 22 + i * 3);
            spike.lineTo(bx + 7, shY - 3);
            spike.closePath();
            g2.setColor(look.armorDark);
            g2.fill(spike);
            g2.setColor(look.trim);
            g2.draw(spike);
        }

        double hx = 9 + leanOff * 1.25;
        double hy = shY - 25;
        drawLimb(g2, leanOff + 2, shY + 2, hx - 1, hy + 13, 12, look.armorDark);

        Path2D helm = new Path2D.Double();
        helm.moveTo(hx - 13, hy + 12);
        helm.lineTo(hx - 14, hy - 10);
        helm.lineTo(hx - 20, hy - 34);
        helm.lineTo(hx - 8, hy - 17);
        helm.lineTo(hx - 3, hy - 32);
        helm.lineTo(hx + 3, hy - 17);
        helm.lineTo(hx + 12, hy - 30);
        helm.lineTo(hx + 14, hy - 10);
        helm.lineTo(hx + 13, hy + 11);
        helm.lineTo(hx + 2, hy + 16);
        helm.closePath();
        g2.setPaint(new GradientPaint((float) hx, (float) (hy - 32), new Color(48, 34, 34), (float) hx, (float) (hy + 14), look.armorDark));
        g2.fill(helm);
        g2.setColor(look.trim);
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(helm);

        g2.setColor(look.glow);
        g2.fill(new RoundRectangle2D.Double(hx + 1, hy - 4, 11, 3.6, 2, 2));
        g2.setColor(new Color(255, 244, 214, 235));
        g2.fill(new RoundRectangle2D.Double(hx + 3, hy - 3, 6, 1.8, 1, 1));
        glowCracks(g2, hx + 2, hy + 3, new double[][]{{0, 0}, {-3, 6}, {1, 11}}, 190, 1.6f);

        double shFX = 24 + leanOff;
        double shFY = shY + 12;
        double[] elbow = FighterArt.joint(shFX, shFY, handX, handY, 34, 34, 1);
        drawLimb(g2, shFX, shFY, elbow[0], elbow[1], 18, look.armor);
        drawLimb(g2, elbow[0], elbow[1], handX, handY, 16, look.armorLight);

        int glowAlpha = (int) (55 + 45 * tel + 20 * Math.sin(t * 3.1));
        FighterArt.drawBlade(g2, handX, handY, bladeAng, 144, 11, 7, look.steel, look.edge, look.glow, glowAlpha);
        FighterArt.drawGauntletHand(g2, handX, handY, bladeAng, 1.5, look.armor, look.trim, look.glow);

        double c = Math.cos(bladeAng);
        double s = Math.sin(bladeAng);
        double[] crackXs = new double[4];
        double[] crackYs = new double[4];
        double[] along = {34, 62, 92, 118};
        double[] off = {3, -4, 3, -2};
        for (int i = 0; i < 4; i++) {
            crackXs[i] = handX + c * along[i] - s * off[i];
            crackYs[i] = handY + s * along[i] + c * off[i];
        }
        FighterArt.glowLine(g2, crackXs, crackYs, look.glow, (int) (175 + 60 * tel), 2.5f);
    }
}
