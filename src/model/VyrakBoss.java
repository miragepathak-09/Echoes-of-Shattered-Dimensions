package model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

public class VyrakBoss extends BossEntity {
    private static final Color VOID = new Color(178, 112, 255);
    private static final Color VOID_PALE = new Color(224, 196, 255);

    public VyrakBoss(double x, double y) {
        super("VYRAK", "THE VOID EMPEROR", 1, 780, 1.28, 20.0,
                BossLook.of(new Color(28, 20, 50), new Color(24, 16, 44), new Color(168, 134, 240), VOID,
                        new Color(74, 62, 126), VOID_PALE, new Color(240, 226, 255)));
        setX(Math.max(GameLimits.MIN_X + 80, Math.min(GameLimits.MAX_X - 80, x)));
        setY(GameLimits.FLOOR_Y);
    }

    @Override
    protected void onTelegraphRelease(PlayerEntity player, List<Projectile> projectiles, List<HazardZone> hazards) {
        switch (action) {
            case "thrust_a" -> {
                queueStrike(17, 182, 0.34, previewAim, 330, false, 24);
                actionTimer = phase == 1 ? 0.26 : 0.18;
            }
            case "thrust_b" -> {
                queueStrike(14, 182, 0.36, previewAim, 290, false, 22);
                actionTimer = 0.26;
            }
            case "void_blink" -> {
                teleportNear(player, 152);
                previewAim = aimAt(player);
                queueStrike(16, 184, 0.42, previewAim, 310, true, 26);
                actionTimer = 0.24;
            }
            case "volley_a" -> {
                fireFan(player, phase >= 2 ? 4 : 3, 0.24, phase == 3 ? 600 : 520, 12, 13, projectiles);
                actionTimer = phase == 1 ? 0.52 : 0.36;
            }
            case "volley_b" -> {
                fireFan(player, phase >= 3 ? 5 : 4, 0.22, phase == 3 ? 640 : 560, 11, 12, projectiles);
                actionTimer = 0.50;
            }
            case "singularity" -> {
                double cx = Math.max(110, Math.min(1170, player.getX()));
                hazards.add(HazardZone.singularity(cx, GameLimits.FLOOR_Y, scaleDamage(14), 0.62, VOID));
                actionTimer = 0.85;
            }
            case "shards" -> {
                for (int i = 0; i < 4; i++) {
                    double sx = Math.max(70, Math.min(1210, player.getX() + (i - 1.5) * 96));
                    double vx = (player.getX() - sx) * 0.45;
                    projectiles.add(new Projectile(sx, -24 - i * 36, vx, 640, scaleDamage(13), false,
                            VOID_PALE, 11, Projectile.Kind.SHARD, 2.4, 1.57, 0.0));
                }
                actionTimer = 0.72;
            }
            default -> actionTimer = 0.16;
        }
    }

    private void fireFan(PlayerEntity player, int count, double step, double speed, int damage, double radius,
                         List<Projectile> projectiles) {
        double aim = aimAt(player);
        double ox = getX() + Math.cos(aim) * 36;
        double oy = getBodyCenterY() + Math.sin(aim) * 36;
        int half = count / 2;
        for (int i = -half; i <= half; i++) {
            double a = aim + i * step;
            projectiles.add(new Projectile(ox, oy, Math.cos(a) * speed, Math.sin(a) * speed,
                    scaleDamage(damage), false, VOID, radius, Projectile.Kind.ORB, 3.4, 0.0, 0.0));
        }
    }

    @Override
    protected void updateAttack(PlayerEntity player, double dt, List<Projectile> projectiles, List<HazardZone> hazards) {
        if (actionTimer > 0) actionTimer = Math.max(0.0, actionTimer - dt);
        if (telegraphTimer > 0) return;

        switch (action) {
            case "choose" -> {
                moveToward(player.getX() > getX() ? player.getX() - 200 : player.getX() + 200, phase == 3 ? 490 : 410, dt);
                if (actionTimer > 0) break;
                boolean inSpearReach = Math.abs(player.getX() - getX()) <= 250;
                int count = phase == 1 ? 3 : (phase == 2 ? 4 : 5);
                patternCounter++;
                int pattern = patternCounter % count;
                if (pattern == 0 && !inSpearReach) {
                    pattern = 2;
                }
                if (pattern == 0) {
                    action = "thrust_a";
                    beginMeleeTelegraph(player, phase == 1 ? 0.22 : 0.17, 182, 0.34);
                } else if (pattern == 1) {
                    action = "volley_a";
                    beginTelegraph(phase == 1 ? 0.30 : 0.24);
                } else if (pattern == 2) {
                    action = "void_blink";
                    beginTelegraph(0.18);
                } else if (pattern == 3) {
                    action = "singularity";
                    beginTelegraph(0.32);
                } else {
                    action = "shards";
                    beginTelegraph(0.28);
                }
            }
            case "thrust_a" -> {
                if (actionTimer <= 0) {
                    if (phase >= 2) {
                        action = "thrust_b";
                        beginMeleeTelegraph(player, 0.16, 182, 0.36);
                    } else {
                        action = "recover";
                        actionTimer = 0.22;
                    }
                }
            }
            case "volley_a" -> {
                if (actionTimer <= 0) {
                    if (phase >= 2) {
                        action = "volley_b";
                        beginTelegraph(0.24);
                    } else {
                        action = "recover";
                        actionTimer = 0.22;
                    }
                }
            }
            case "thrust_b", "void_blink", "volley_b", "singularity", "shards" -> {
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

    @Override
    protected void drawBody(Graphics2D g2, double t, double tel) {
        boolean thrusting = action.startsWith("thrust") || action.equals("void_blink");
        boolean volley = action.startsWith("volley");
        boolean casting = volley || action.startsWith("singularity") || action.startsWith("shards");
        boolean winding = telegraphTimer > 0 && (thrusting || casting);
        boolean released = telegraphTimer <= 0 && actionTimer > 0 && (thrusting || casting);

        double handX = 44;
        double handY = -110;
        double spearAng = -0.14;
        if (thrusting && winding) {
            double k = FighterArt.easeOut(getTelegraphRatio());
            handX = FighterArt.lerp(44, 2, k);
            handY = FighterArt.lerp(-110, -104, k);
            spearAng = -0.02;
        } else if (thrusting && released) {
            handX = 88;
            handY = -102;
            spearAng = 0.02;
        } else if (casting && winding) {
            double k = FighterArt.easeOut(getTelegraphRatio());
            handX = FighterArt.lerp(44, 22, k);
            handY = FighterArt.lerp(-110, -158, k);
            spearAng = FighterArt.lerp(-0.14, -1.3, k);
        } else if (casting && released) {
            handX = 58;
            handY = -124;
            spearAng = 0.18;
        }

        double bob = Math.sin(t * 1.9) * 3.0;
        double hipY = -96 + bob;
        double shY = -136 + bob;
        double lean = thrusting && released ? 0.26 : (casting && winding ? -0.08 : 0.03);
        double leanOff = lean * 24;
        double hx = 7 + leanOff * 1.2;
        double hy = shY - 24;

        FighterArt.drawSlash(g2, -2, hy - 4, 48, Math.PI - 0.25, 2.9, 1.0, 0.78 + 0.2 * Math.sin(t * 2.2),
                VOID, 11);
        FighterArt.drawSlash(g2, -2, hy - 4, 42, Math.PI - 0.2, 2.65, 1.0, 0.92, VOID_PALE, 5);
        g2.setColor(FighterArt.alpha(VOID_PALE, 200));
        g2.setStroke(new BasicStroke(1.8f));
        g2.draw(new Ellipse2D.Double(hx - 14, hy - 22, 28, 28));

        for (int i = 0; i < 4; i++) {
            double a = t * 1.25 + i * Math.PI * 0.5;
            if (Math.sin(a) <= 0) {
                drawShard(g2, -6 + Math.cos(a) * 66, -118 + Math.sin(a) * 50, 10, a * 1.6, t, i);
            }
        }

        g2.setPaint(new GradientPaint(0, (float) hipY, look.armorLight, 0, 0, look.armorDark));
        Path2D robe = new Path2D.Double();
        robe.moveTo(-17, hipY);
        robe.quadTo(-30, -50, -40, -6 + Math.sin(t * 2.1) * 4);
        robe.lineTo(-22, -1);
        robe.lineTo(-8, -6 + Math.sin(t * 2.1 + 1.2) * 4);
        robe.lineTo(6, -1);
        robe.lineTo(20, -6 + Math.sin(t * 2.1 + 2.4) * 4);
        robe.lineTo(34, -4 + Math.sin(t * 2.1 + 0.6) * 4);
        robe.quadTo(26, -52, 17, hipY);
        robe.closePath();
        g2.fill(robe);
        g2.setColor(new Color(8, 6, 12, 235));
        g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(robe);
        g2.setColor(look.trim);
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(new Line2D.Double(-15, hipY + 10, -28, -12));
        g2.draw(new Line2D.Double(15, hipY + 10, 24, -12));
        glowCracks(g2, 0, 0, new double[][]{{-12, hipY + 20}, {-4, -58}, {-10, -34}, {-2, -18}}, 175, 1.9f);
        glowCracks(g2, 0, 0, new double[][]{{12, hipY + 18}, {5, -52}, {11, -30}, {4, -14}}, 155, 1.7f);

        drawLimb(g2, -18, shY + 12, -22, shY + 42, 13, look.armorDark);
        drawLimb(g2, -22, shY + 42, -4, -104, 11, look.armorDark);
        FighterArt.drawGauntletHand(g2, -4, -104, 0.2, 1.1, look.armorDark, look.trim, VOID_PALE);

        Path2D torso = new Path2D.Double();
        torso.moveTo(-15, hipY + 4);
        torso.quadTo(-20 + leanOff * 0.4, (hipY + shY) * 0.5, -27 + leanOff, shY + 6);
        torso.quadTo(leanOff, shY - 9, 27 + leanOff, shY + 6);
        torso.quadTo(20 + leanOff * 0.4, (hipY + shY) * 0.5, 15, hipY + 4);
        torso.closePath();
        g2.setPaint(new GradientPaint((float) leanOff, (float) shY, look.armorLight, 0, (float) hipY, look.armorDark));
        g2.fill(torso);
        g2.setColor(new Color(8, 6, 12, 235));
        g2.setStroke(new BasicStroke(2.0f));
        g2.draw(torso);

        Path2D gem = new Path2D.Double();
        double gx = leanOff + 2;
        double gy = shY + 24;
        gem.moveTo(gx, gy - 9);
        gem.lineTo(gx + 7, gy);
        gem.lineTo(gx, gy + 9);
        gem.lineTo(gx - 7, gy);
        gem.closePath();
        g2.setColor(look.trim);
        g2.fill(gem);
        g2.setColor(look.glow);
        g2.fill(new Ellipse2D.Double(gx - 3, gy - 3, 6, 6));

        Path2D collarL = new Path2D.Double();
        collarL.moveTo(-26 + leanOff, shY + 4);
        collarL.lineTo(-38 + leanOff, shY - 28);
        collarL.lineTo(-14 + leanOff, shY - 8);
        collarL.closePath();
        g2.setColor(look.armorDark);
        g2.fill(collarL);
        Path2D collarR = new Path2D.Double();
        collarR.moveTo(26 + leanOff, shY + 4);
        collarR.lineTo(34 + leanOff, shY - 30);
        collarR.lineTo(12 + leanOff, shY - 8);
        collarR.closePath();
        g2.fill(collarR);
        g2.setColor(look.trim);
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(collarL);
        g2.draw(collarR);

        drawLimb(g2, leanOff + 2, shY + 2, hx - 1, hy + 12, 10, look.armorDark);
        Path2D helm = new Path2D.Double();
        helm.moveTo(hx - 10, hy + 10);
        helm.lineTo(hx - 11, hy - 8);
        helm.lineTo(hx - 1, hy - 22);
        helm.lineTo(hx + 11, hy - 8);
        helm.lineTo(hx + 10, hy + 9);
        helm.lineTo(hx, hy + 14);
        helm.closePath();
        g2.setPaint(new GradientPaint((float) hx, (float) (hy - 20), look.armorLight, (float) hx, (float) (hy + 12), look.armorDark));
        g2.fill(helm);
        g2.setColor(new Color(8, 6, 12, 230));
        g2.draw(helm);
        g2.setColor(look.glow);
        g2.fill(new RoundRectangle2D.Double(hx - 1, hy - 5, 6, 3.0, 2, 2));
        g2.fill(new RoundRectangle2D.Double(hx + 6, hy - 5, 5, 3.0, 2, 2));

        double shFX = 20 + leanOff;
        double shFY = shY + 10;
        double[] elbow = FighterArt.joint(shFX, shFY, handX, handY, 30, 30, 1);
        drawLimb(g2, shFX, shFY, elbow[0], elbow[1], 13, look.armor);
        drawLimb(g2, elbow[0], elbow[1], handX, handY, 11, look.armorLight);

        int glowAlpha = (int) (105 + 60 * tel + 25 * Math.sin(t * 3.4));
        FighterArt.drawWeapon(g2, FighterArt.Weapon.SPEAR, handX, handY, spearAng, 1.14,
                look.steel, look.edge, look.glow, glowAlpha);
        FighterArt.drawGauntletHand(g2, handX, handY, spearAng, 1.25, look.armor, look.trim, VOID_PALE);

        double c = Math.cos(spearAng);
        double s = Math.sin(spearAng);
        double tipX = handX + c * 130 * 1.14 / 1.25;
        double tipY = handY + s * 130 * 1.14 / 1.25;
        FighterArt.drawGlint(g2, tipX, tipY, (12 + 10 * tel) * (0.8 + 0.2 * Math.sin(t * 6)), 0.65 + 0.35 * tel, VOID_PALE);

        for (int i = 0; i < 3; i++) {
            double a = t * 1.25 + i * Math.PI * 0.5;
            if (Math.sin(a) > 0) {
                drawShard(g2, -6 + Math.cos(a) * 66, -118 + Math.sin(a) * 50, 10, a * 1.6, t, i);
            }
        }
    }

    private void drawShard(Graphics2D g2, double x, double y, double size, double angle, double t, int idx) {
        AffineTransform old = g2.getTransform();
        g2.translate(x, y + Math.sin(t * 2.6 + idx) * 3);
        g2.rotate(angle);
        Path2D shard = new Path2D.Double();
        shard.moveTo(0, -size * 1.4);
        shard.lineTo(size * 0.72, 0);
        shard.lineTo(0, size * 1.4);
        shard.lineTo(-size * 0.72, 0);
        shard.closePath();
        g2.setColor(look.armorDark);
        g2.fill(shard);
        g2.setColor(VOID_PALE);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(shard);
        g2.setColor(look.glow);
        g2.fill(new Ellipse2D.Double(-size * 0.2, -size * 0.2, size * 0.4, size * 0.4));
        g2.setTransform(old);
    }
}
