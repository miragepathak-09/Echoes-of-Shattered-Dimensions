package controller;

import model.ArenaObstacle;
import model.Combatant;
import model.EnemyEntity;
import model.GameEntity;
import model.PlayerEntity;
import model.Projectile;

import java.awt.geom.Rectangle2D;
import java.util.List;

public final class CollisionSystem {
    private CollisionSystem() {}

    public static void resolvePlatformerPhysics(
            Combatant entity,
            double prevY,
            double arenaLeft,
            double arenaTop,
            double arenaRight,
            double floorY,
            List<ArenaObstacle> obstacles) {
        if (entity == null || !entity.isActive()) return;
        double r = entity.getRadius();

        entity.setX(Math.max(arenaLeft + r, Math.min(arenaRight - r, entity.getX())));

        if (entity.getY() - r < arenaTop) {
            entity.setY(arenaTop + r);
            if (entity.getVy() < 0) entity.setVy(0);
        }

        boolean landed = false;

        if (entity.getY() + r >= floorY) {
            entity.setY(floorY - r);
            if (entity.getVy() >= 0) entity.setVy(0);
            landed = true;
        }

        if (obstacles != null) {
            boolean dropThrough = (entity instanceof PlayerEntity p) && p.isDroppingThrough();
            for (ArenaObstacle obs : obstacles) {
                Rectangle2D.Double rect = obs.getRect();
                if (obs.isOneWayPlatform()) {
                    if (!dropThrough && entity.getVy() >= 0) {
                        boolean withinX = (entity.getX() + r * 0.65) > rect.x
                                && (entity.getX() - r * 0.65) < (rect.x + rect.width);
                        double prevBottom = prevY + r;
                        double currBottom = entity.getY() + r;
                        if (withinX && prevBottom <= rect.y + 8.0 && currBottom >= rect.y) {
                            entity.setY(rect.y - r);
                            entity.setVy(0);
                            landed = true;
                        }
                    }
                } else {
                    resolveSolidRect(entity, rect);
                }
            }
        }

        if (entity instanceof PlayerEntity p) {
            p.setGrounded(landed);
        } else if (entity instanceof EnemyEntity e) {
            e.setGrounded(landed);
        }
    }

    public static void resolveArenaBoundsAndObstacles(
            GameEntity entity,
            double arenaLeft,
            double arenaTop,
            double arenaRight,
            double arenaBottom,
            List<ArenaObstacle> obstacles) {
        if (entity == null || !entity.isActive()) return;
        double r = entity.getRadius();
        entity.setX(Math.max(arenaLeft + r, Math.min(arenaRight - r, entity.getX())));
        entity.setY(Math.max(arenaTop + r, Math.min(arenaBottom - r, entity.getY())));
        if (obstacles != null) {
            for (ArenaObstacle obs : obstacles) {
                if (!obs.isOneWayPlatform()) {
                    resolveSolidRect(entity, obs.getRect());
                }
            }
        }
    }

    private static void resolveSolidRect(GameEntity entity, Rectangle2D.Double rect) {
        double r = entity.getRadius();
        double x = entity.getX();
        double y = entity.getY();
        double closestX = Math.max(rect.x, Math.min(x, rect.x + rect.width));
        double closestY = Math.max(rect.y, Math.min(y, rect.y + rect.height));
        double dx = x - closestX;
        double dy = y - closestY;
        double distSq = dx * dx + dy * dy;
        if (distSq < r * r) {
            double dist = Math.sqrt(distSq);
            if (dist > 0.0001) {
                double push = r - dist;
                entity.setX(x + (dx / dist) * push);
                entity.setY(y + (dy / dist) * push);
            }
        }
    }

    public static boolean hitsArenaOrObstacle(
            Projectile p,
            double arenaLeft,
            double arenaTop,
            double arenaRight,
            double arenaBottom,
            List<ArenaObstacle> obstacles) {
        if (p == null || !p.isActive()) return false;
        double r = p.getRadius();
        if (p.getX() - r < arenaLeft || p.getX() + r > arenaRight
                || p.getY() - r < arenaTop || p.getY() + r > arenaBottom) {
            return true;
        }
        if (obstacles != null) {
            for (ArenaObstacle obs : obstacles) {
                if (obs.isOneWayPlatform()) continue;
                Rectangle2D.Double rect = obs.getRect();
                double closestX = Math.max(rect.x, Math.min(p.getX(), rect.x + rect.width));
                double closestY = Math.max(rect.y, Math.min(p.getY(), rect.y + rect.height));
                double dx = p.getX() - closestX;
                double dy = p.getY() - closestY;
                if (dx * dx + dy * dy <= r * r) {
                    return true;
                }
            }
        }
        return false;
    }
}
