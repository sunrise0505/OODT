package com.oodt.fruitguard.model;

import java.util.ArrayList;
import java.util.List;

/** 弹弓瞄准线与飞行共用同一条折线。节点依次为发射点、侧壁碰点和上方出口。 */
public record SlingPath(List<Vec2> points) {
    public static final double WIDTH = 900;
    public static final double HEIGHT = 560;
    private static final double RADIUS = 10;
    // 限制最平的出射角，避免擦边球永远留在战场。
    private static final double MIN_RISE = .20;

    public SlingPath {
        points = List.copyOf(points);
    }

    public static Vec2 aimFromPull(Vec2 from, double dx, double dy) {
        return new Vec2(from.x() - dx, from.y() - Math.max(dy, Math.abs(dx) * MIN_RISE));
    }

    public static SlingPath toward(Vec2 from, Vec2 aim) {
        double dx = aim.x() - from.x();
        double rise = Math.max(from.y() - aim.y(), Math.abs(dx) * MIN_RISE);
        if (rise <= 0 || !Double.isFinite(rise) || !Double.isFinite(dx)) {
            throw new IllegalArgumentException("弹弓需要有效的发射方向");
        }
        double slope = dx / rise;
        var points = new ArrayList<Vec2>();
        points.add(from);
        Vec2 p = from;
        while (true) {
            double endX = p.x() + slope * (p.y() + RADIUS);
            if (endX >= RADIUS && endX <= WIDTH - RADIUS) {
                points.add(new Vec2(endX, -RADIUS));
                return new SlingPath(points);
            }
            double wall = slope > 0 ? WIDTH - RADIUS : RADIUS;
            p = new Vec2(wall, p.y() - (wall - p.x()) / slope);
            points.add(p);
            slope = -slope;
        }
    }
}
