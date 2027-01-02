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

/**
 * Level 2 boss — Malgraven, the Eternal Executioner.
 * <p>
 * Fights with a chained greataxe and cycles through telegraphed patterns:
 * a multi-hit cleave chain, a ground chain sweep, delayed chain-lock explosions,
 * a counter stance that punishes close players, a crimson blink that repositions
 * next to the player, and a phase-3 whip storm. Later phases unlock extra follow-ups
 * and shorten telegraph windows.
 */
public class MalgravenBoss extends BossEntity {
    private static final Color CRIMSON = new Color(255, 98, 66);
    private static final Color CRIMSON_PALE = new Color(255, 186, 140);

    public MalgravenBoss(double x, double y) {
        super("MALGRAVEN", "THE ETERNAL EXECUTIONER", 2, 980, 1.44, 0.0,
                BossLook.of(new Color(44, 16, 20), new Color(34, 10, 14), new Color(214, 158, 92), CRIMSON,
                        new Color(74, 56, 54), CRIMSON_PALE, new Color(255, 224, 168)));
        setX(Math.max(GameLimits.MIN_X + 90, Math.min(GameLimits.MAX_X - 90, x)));
        setY(GameLimits.FLOOR_Y);
    }

    /**
     * Spawns the actual hitboxes/hazards when a telegraph finishes. Each action
     * string set by {@link #updateAttack} maps to one concrete attack payload.
     */
    @Override
    protected void onTelegraphRelease(PlayerEntity player, List<Projectile> projectiles, List<HazardZone> hazards) {
        counterStanceActive = false;
        switch (action) {
            case "cleave_a" -> {
                queueStrike(22, 184, 0.95, previewAim, 480, true, 42);
                actionTimer = 0.18;
            }
            case "cleave_b" -> {
                queueStrike(18, 176, 0.9, previewAim, 360, true, 36);
                actionTimer = 0.20;
            }
            case "cleave_c" -> {
                queueStrike(20, 190, 1.0, previewAim, 520, true, 44);
                double speed = phase == 3 ? 650 : 570;
                if (phase == 3) {
                    hazards.add(HazardZone.shockwave(getX() - 60, GameLimits.FLOOR_Y, -1, speed, scaleDamage(14), CRIMSON));
                    hazards.add(HazardZone.shockwave(getX() + 60, GameLimits.FLOOR_Y, 1, speed, scaleDamage(14), CRIMSON));
                } else {
                    hazards.add(HazardZone.shockwave(getX() + (facingRight ? 60 : -60), GameLimits.FLOOR_Y,
                            facingRight ? 1 : -1, speed, scaleDamage(14), CRIMSON));
                }
                actionTimer = 0.36;
            }
            case "chain_sweep" -> {
                double dir = facingRight ? 1.0 : -1.0;
                hazards.add(new HazardZone(HazardZone.Kind.CHAIN_BAND, getX() + dir * 240, GameLimits.FLOOR_Y - 26,
                        dir * 720, scaleDamage(16), 350, 48, 0.36, 2.2, CRIMSON));
                actionTimer = 0.60;
            }
            case "chain_lock" -> {
                double[] offs = {-98, 0, 98};
                double[] delays = {0.36, 0.56, 0.76};
                for (int i = 0; i < 3; i++) {
                    double cx = Math.max(80, Math.min(1200, player.getX() + offs[i]));
                    hazards.add(HazardZone.explosion(cx, GameLimits.FLOOR_Y, 68, scaleDamage(17), delays[i], CRIMSON));
                }
                actionTimer = 0.88;
            }
            case "counter" -> {
                counterStanceActive = true;
                actionTimer = 0.38;
            }
            case "crimson_blink" -> {
                teleportNear(player, 136);
                previewAim = aimAt(player);
                queueStrike(20, 186, 0.96, previewAim, 420, true, 40);
                actionTimer = 0.22;
            }
            case "whip_storm" -> {
                hazards.add(HazardZone.shockwave(getX() - 60, GameLimits.FLOOR_Y, -1, 660, scaleDamage(15), CRIMSON));
                hazards.add(HazardZone.shockwave(getX() + 60, GameLimits.FLOOR_Y, 1, 660, scaleDamage(15), CRIMSON));
                for (int i = 0; i < 2; i++) {
                    double cx = Math.max(80, Math.min(1200, player.getX() + (i == 0 ? -112 : 112)));
                    hazards.add(HazardZone.explosion(cx, GameLimits.FLOOR_Y, 64, scaleDamage(16), 0.42, CRIMSON));
                }
                actionTimer = 0.72;
            }
            default -> actionTimer = 0.20;
        }
    }

    /**
     * Boss AI state machine. While the "choose" action runs, Malgraven closes
     * distance and occasionally blinks; once in range it rotates through a
     * phase-dependent pattern count and chains the cleave sequence before recovering.
     */
    @Override
    protected void updateAttack(PlayerEntity player, double dt, List<Projectile> projectiles, List<HazardZone> hazards) {
        if (actionTimer > 0) actionTimer = Math.max(0.0, actionTimer - dt);
        if (telegraphTimer > 0) return;

        switch (action) {
            case "choose" -> {
                if (actionTimer > 0) {
                    moveToward(player.getX(), phase == 3 ? 430 : 355, dt);
                    break;
                }
                if (Math.abs(player.getX() - getX()) > 210) {
                    if (bossRng.nextDouble() < 0.22) {
                        action = "crimson_blink";
                        beginTelegraph(0.20);
                        break;
                    }
                    moveToward(player.getX(), phase == 3 ? 430 : 355, dt);
                    break;
                }
                int count = phase == 1 ? 3 : (phase == 2 ? 4 : 5);
                patternCounter++;
                int pattern = patternCounter % count;
                if (pattern == 0) {
                    action = "cleave_a";
                    beginMeleeTelegraph(player, phase == 1 ? 0.28 : (phase == 2 ? 0.24 : 0.20), 184, 0.95);
                } else if (pattern == 1) {
                    action = "chain_sweep";
                    beginTelegraph(0.30);
                } else if (pattern == 2) {
                    action = "crimson_blink";
                    beginTelegraph(0.22);
                } else if (pattern == 3) {
                    action = "counter";
                    beginTelegraph(0.20);
                } else {
                    action = "whip_storm";
                    beginTelegraph(0.28);
                }
            }
            case "cleave_a" -> {
                if (actionTimer <= 0) {
                    action = "cleave_b";
                    beginMeleeTelegraph(player, phase == 1 ? 0.20 : 0.17, 176, 0.9);
                }
            }
            case "cleave_b" -> {
                if (actionTimer <= 0) {
                    if (phase >= 2) {
                        action = "cleave_c";
                        beginMeleeTelegraph(player, phase == 3 ? 0.20 : 0.24, 190, 1.0);
                    } else {
                        action = "recover";
                        actionTimer = 0.26;
                    }
                }
            }
            case "counter" -> {
                if (actionTimer <= 0) {
                    counterStanceActive = false;
                    if (Math.abs(player.getX() - getX()) <= 200) {
                        action = "cleave_a";
                        beginMeleeTelegraph(player, 0.18, 188, 0.95);
                    } else {
                        action = "recover";
                        actionTimer = 0.18;
                    }
                }
            }
            case "cleave_c", "chain_sweep", "chain_lock", "whip_storm", "crimson_blink" -> {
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
                actionTimer = 0.16;
            }
        }
    }

    /**
     * Procedurally draws the executioner: chained limbs, glowing cracks, horned helm
     * and a greataxe whose pose is driven by the current action and telegraph ratio
     * (windup lifts the weapon, release swings it through).
     */
    @Override
    protected void drawBody(Graphics2D g2, double t, double tel) {
        boolean cleaving = action.startsWith("cleave");
        boolean sweep = action.equals("chain_sweep");
        boolean lock = action.equals("chain_lock");
        boolean storm = action.equals("whip_storm");
        boolean casting = cleaving || sweep || lock || storm;
        boolean winding = telegraphTimer > 0 && casting;
        boolean released = telegraphTimer <= 0 && actionTimer > 0 && casting;

        double handX = 66;
        double handY = -108;
        double axeAng = 0.6;
        if (counterStanceActive) {
            handX = 46;
            handY = -138;
            axeAng = -1.4;
        } else if (cleaving && winding) {
            double k = FighterArt.easeOut(getTelegraphRatio());
            handX = FighterArt.lerp(66, 2, k);
            handY = FighterArt.lerp(-108, -186, k);
            axeAng = FighterArt.lerp(0.6, -2.3, k);
        } else if (cleaving && released) {
            handX = 92;
            handY = -112;
            axeAng = 0.85;
        } else if ((sweep || storm) && winding) {
            double k = FighterArt.easeOut(getTelegraphRatio());
            handX = FighterArt.lerp(66, 4, k);
            handY = FighterArt.lerp(-108, -150, k);
            axeAng = FighterArt.lerp(0.6, -1.9, k);
        } else if (sweep && released) {
            handX = 90;
            handY = -118;
            axeAng = 0.55;
        } else if (storm && released) {
            handX = 76;
            handY = -96;
            axeAng = 1.05;
        } else if (lock && winding) {
            double k = FighterArt.easeOut(getTelegraphRatio());
            handX = FighterArt.lerp(66, 24, k);
            handY = FighterArt.lerp(-108, -190, k);
            axeAng = FighterArt.lerp(0.6, -1.55, k);
        } else if (lock && released) {
            handX = 54;
            handY = -96;
            axeAng = 1.25;
        }

        double bob = Math.sin(t * 1.8) * 2.4;
        double hipY = -100 + bob;
        double shY = -158 + bob;
        double lean = winding ? -0.10 : (released ? 0.22 : 0.04);
        double leanOff = lean * 28;
        double hx = 10 + leanOff * 1.2;
        double hy = shY - 27;

        FighterArt.drawCape(g2, -26, shY + 18, -1, 142, 24 + Math.sin(t * 2.4) * 7 + (released ? 20 : 0),
                t * 3.6, look.cloth, look.trim);

        for (int i = 0; i < 2; i++) {
            boolean back = i == 0;
            double hipX = back ? -12 : 12;
            double fx = back ? -34 : 32;
            double[] knee = FighterArt.joint(hipX, hipY, fx, 0, 52, 52, -1);
            drawLimb(g2, hipX, hipY, knee[0], knee[1], 24, back ? look.armorDark : look.armor);
            drawLimb(g2, knee[0], knee[1], fx, -9, 20, back ? look.armorDark : look.armor);
            g2.setColor(look.glow);
            g2.fill(new Ellipse2D.Double(knee[0] - 3, knee[1] - 3, 6, 6));
            FighterArt.drawArmoredBoot(g2, fx, -5, 0.0, 1.65, back ? look.armorDark : look.armor, look.trim, look.glow);
        }

        FighterArt.drawChain(g2, -46 + leanOff, shY + 18, -66, -50 + Math.sin(t * 2.3) * 10, 22, 8, 15,
                look.steel, look.glow);
        FighterArt.drawChain(g2, -40 + leanOff, shY + 8, 30, shY + 52, 18, 5, 14, look.steel, null);

        double supportX = FighterArt.lerp(34, handX, 0.60);
        double supportY = FighterArt.lerp(shY + 12, handY, 0.60) + 10;
        drawLimb(g2, -32, shY + 16, -34, shY + 58, 21, look.armorDark);
        drawLimb(g2, -34, shY + 58, supportX, supportY, 18, look.armorDark);

        Path2D torso = new Path2D.Double();
        torso.moveTo(-29, hipY + 6);
        torso.quadTo(-38 + leanOff * 0.4, (hipY + shY) * 0.5, -50 + leanOff, shY + 10);
        torso.quadTo(leanOff, shY - 15, 50 + leanOff, shY + 10);
        torso.quadTo(38 + leanOff * 0.4, (hipY + shY) * 0.5, 29, hipY + 6);
        torso.closePath();
        g2.setPaint(new GradientPaint((float) leanOff, (float) shY, look.armorLight, 0, (float) hipY, look.armorDark));
        g2.fill(torso);
        g2.setColor(new Color(8, 6, 10, 240));
        g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(torso);

        g2.setColor(look.armorDark);
        g2.setStroke(new BasicStroke(6.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(-28, hipY - 4, 28, hipY - 4));
        g2.setColor(new Color(28, 12, 16));
        g2.fill(new RoundRectangle2D.Double(-8, hipY - 8, 16, 10, 3, 3));
        g2.setColor(FighterArt.alpha(look.trim, 120));
        g2.draw(new RoundRectangle2D.Double(-8, hipY - 8, 16, 10, 3, 3));
        g2.setColor(FighterArt.alpha(look.glow, 175));
        g2.fill(new Ellipse2D.Double(leanOff - 3.5, shY + 35, 7, 7));

        glowCracks(g2, leanOff, 0, new double[][]{
                {-26, shY + 22}, {-14, shY + 38}, {-22, shY + 54}, {-10, shY + 70}
        }, 215, 2.5f);
        glowCracks(g2, leanOff, 0, new double[][]{
                {18, shY + 24}, {28, shY + 40}, {20, shY + 56}, {30, shY + 72}
        }, 195, 2.2f);

        Path2D pL = new Path2D.Double();
        pL.moveTo(-70 + leanOff, shY + 24);
        pL.quadTo(-66 + leanOff, shY - 12, -46 + leanOff, shY - 22);
        pL.quadTo(-30 + leanOff, shY - 8, -32 + leanOff, shY + 22);
        pL.quadTo(-52 + leanOff, shY + 28, -70 + leanOff, shY + 24);
        pL.closePath();
        g2.setPaint(new GradientPaint((float) (-52 + leanOff), (float) (shY - 18), new Color(42, 16, 20),
                (float) (-52 + leanOff), (float) (shY + 24), new Color(10, 6, 9)));
        g2.fill(pL);
        g2.setColor(FighterArt.alpha(look.trim, 120));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(pL);

        Path2D pR = new Path2D.Double();
        pR.moveTo(70 + leanOff, shY + 24);
        pR.quadTo(66 + leanOff, shY - 12, 46 + leanOff, shY - 22);
        pR.quadTo(30 + leanOff, shY - 8, 32 + leanOff, shY + 22);
        pR.quadTo(52 + leanOff, shY + 28, 70 + leanOff, shY + 24);
        pR.closePath();
        g2.setPaint(new GradientPaint((float) (52 + leanOff), (float) (shY - 18), new Color(42, 16, 20),
                (float) (52 + leanOff), (float) (shY + 24), new Color(10, 6, 9)));
        g2.fill(pR);
        g2.setColor(FighterArt.alpha(look.trim, 120));
        g2.draw(pR);

        FighterArt.drawChain(g2, 54 + leanOff, shY + 22, 66, -66 + Math.sin(t * 2.3 + 1.2) * 10, 16, 7, 13,
                look.steel, look.glow);

        drawLimb(g2, leanOff + 3, shY + 2, hx - 1, hy + 15, 16, look.armorDark);
        Path2D helm = new Path2D.Double();
        helm.moveTo(hx - 14, hy + 14);
        helm.quadTo(hx - 16, hy - 4, hx - 13, hy - 14);
        helm.quadTo(hx, hy - 26, hx + 13, hy - 12);
        helm.quadTo(hx + 16, hy, hx + 14, hy + 12);
        helm.lineTo(hx + 2, hy + 18);
        helm.closePath();
        g2.setPaint(new GradientPaint((float) hx, (float) (hy - 26), new Color(48, 16, 20), (float) hx, (float) (hy + 14), new Color(10, 6, 9)));
        g2.fill(helm);
        g2.setColor(new Color(8, 5, 8, 235));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(helm);

        Path2D hornL = new Path2D.Double();
        hornL.moveTo(hx - 9, hy - 14);
        hornL.quadTo(hx - 20, hy - 26, hx - 18, hy - 38);
        hornL.quadTo(hx - 11, hy - 24, hx - 5, hy - 16);
        hornL.closePath();
        g2.setColor(new Color(26, 14, 18));
        g2.fill(hornL);
        Path2D hornR = new Path2D.Double();
        hornR.moveTo(hx + 7, hy - 14);
        hornR.quadTo(hx + 18, hy - 25, hx + 16, hy - 37);
        hornR.quadTo(hx + 10, hy - 22, hx + 3, hy - 16);
        hornR.closePath();
        g2.fill(hornR);

        g2.setColor(look.glow);
        g2.fill(new Ellipse2D.Double(hx - 6, hy - 4, 6.5, 2.8));
        g2.fill(new Ellipse2D.Double(hx + 4, hy - 4, 6.5, 2.8));

        double shFX = 38 + leanOff;
        double shFY = shY + 14;
        double[] elbow = FighterArt.joint(shFX, shFY, handX, handY, 40, 40, 1);
        drawLimb(g2, shFX, shFY, elbow[0], elbow[1], 22, look.armor);
        drawLimb(g2, elbow[0], elbow[1], handX, handY, 19, look.armorLight);

        int glowAlpha = (int) (100 + 55 * tel + 25 * Math.sin(t * 3.0) + (phase >= 3 ? 40 : 0));
        FighterArt.drawBlade(g2, handX, handY, axeAng, 146, 18, 5, look.steel, look.edge, look.glow, glowAlpha);
        FighterArt.drawGauntletHand(g2, handX, handY, axeAng, 1.75, look.armor, look.trim, look.glow);

        double c = Math.cos(axeAng);
        double s = Math.sin(axeAng);
        FighterArt.drawChain(g2, handX + c * 36, handY + s * 36, handX + c * 96, handY + s * 96 + 16, 14, 4, 11,
                look.steel, null);
        glowCracks(g2, handX, handY, new double[][]{
                {c * 30 - s * 4, s * 30 + c * 4},
                {c * 62 - s * -5, s * 62 + c * -5},
                {c * 92 - s * 4, s * 92 + c * 4}
        }, 205, 2.5f);
    }
}
