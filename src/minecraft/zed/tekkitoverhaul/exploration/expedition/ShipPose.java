package zed.tekkitoverhaul.exploration.expedition;

import java.util.List;
import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.Vec3D;

final class ShipPose {
    final double x, y, z, c, s;
    final float yaw;

    ShipPose(double x, double y, double z, float yaw) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        c = Math.cos(Math.toRadians(yaw));
        s = Math.sin(Math.toRadians(yaw));
    }

    double worldX(double u, double v) { return x + c * u - s * v; }
    double worldZ(double u, double v) { return z + s * u + c * v; }

    Vec3D local(Vec3D p) {
        double dx = p.xCoord - x, dz = p.zCoord - z;
        return Vec3D.createVector(c * dx + s * dz, p.yCoord - y, -s * dx + c * dz);
    }

    Vec3D world(Vec3D p) {
        return Vec3D.createVector(worldX(p.xCoord, p.zCoord), y + p.yCoord, worldZ(p.xCoord, p.zCoord));
    }

    AxisAlignedBB bounds(AxisAlignedBB part) {
        return bounds(part, part.minX, part.maxX, part.minZ, part.maxZ);
    }

    private AxisAlignedBB bounds(AxisAlignedBB part, double u0, double u1, double v0, double v1) {
        double u = (u0 + u1) / 2, v = (v0 + v1) / 2;
        double dx = (u1 - u0) / 2, dz = (v1 - v0) / 2;
        double a = Math.abs(c) * dx + Math.abs(s) * dz;
        double b = Math.abs(s) * dx + Math.abs(c) * dz;
        double px = worldX(u, v), pz = worldZ(u, v);
        return AxisAlignedBB.getBoundingBox(px - a, y + part.minY, pz - b, px + a, y + part.maxY, pz + b);
    }

    boolean intersects(AxisAlignedBB local, AxisAlignedBB other, double padding) {
        if (y + local.maxY + padding <= other.minY || y + local.minY - padding >= other.maxY) return false;
        double u = (local.minX + local.maxX) / 2, v = (local.minZ + local.maxZ) / 2;
        double dx = worldX(u, v) - (other.minX + other.maxX) / 2;
        double dz = worldZ(u, v) - (other.minZ + other.maxZ) / 2;
        double a = (local.maxX - local.minX) / 2, b = (local.maxZ - local.minZ) / 2;
        double ox = (other.maxX - other.minX) / 2, oz = (other.maxZ - other.minZ) / 2;
        double ac = Math.abs(c), as = Math.abs(s);
        return Math.abs(dx) < a * ac + b * as + ox + padding
                && Math.abs(dz) < a * as + b * ac + oz + padding
                && Math.abs(c * dx + s * dz) < a + ox * ac + oz * as + padding
                && Math.abs(-s * dx + c * dz) < b + ox * as + oz * ac + padding;
    }

    /** Swept separating axes at the middle heading, expanded by the maximum corner rotation. */
    boolean sweptIntersects(AxisAlignedBB part, AxisAlignedBB other, double dx, double dy, double dz, double pad) {
        double u = (part.minX + part.maxX) / 2, v = (part.minZ + part.maxZ) / 2;
        double atX = worldX(u, v) - (other.minX + other.maxX) / 2;
        double atY = y + (part.minY + part.maxY - other.minY - other.maxY) / 2;
        double atZ = worldZ(u, v) - (other.minZ + other.maxZ) / 2;
        double a = (part.maxX - part.minX) / 2, b = (part.maxZ - part.minZ) / 2;
        double ox = (other.maxX - other.minX) / 2, oz = (other.maxZ - other.minZ) / 2;
        double ac = Math.abs(c), as = Math.abs(s);
        double[] interval = {-.5, .5};
        return overlap(interval, atY, dy, (part.maxY - part.minY + other.maxY - other.minY) / 2 - .00001)
                && overlap(interval, atX, dx, a * ac + b * as + ox + pad)
                && overlap(interval, atZ, dz, a * as + b * ac + oz + pad)
                && overlap(interval, c * atX + s * atZ, c * dx + s * dz, a + ox * ac + oz * as + pad)
                && overlap(interval, -s * atX + c * atZ, -s * dx + c * dz, b + ox * as + oz * ac + pad);
    }

    private static boolean overlap(double[] interval, double position, double velocity, double radius) {
        if (Math.abs(velocity) < .0000001) return Math.abs(position) < radius;
        double left = (-radius - position) / velocity, right = (radius - position) / velocity;
        interval[0] = Math.max(interval[0], Math.min(left, right));
        interval[1] = Math.min(interval[1], Math.max(left, right));
        return interval[0] < interval[1];
    }

    /** Native movement accepts axis-aligned contacts. Subdivide rotated parts into small cells. */
    void appendCollision(AxisAlignedBB part, AxisAlignedBB query, List<AxisAlignedBB> out) {
        if (!intersects(part, query, .001)) return;
        if (Math.abs(c * s) < .00001) {
            AxisAlignedBB flat = bounds(part);
            if (flat.intersectsWith(query)) out.add(flat);
            return;
        }
        Vec3D center = local(Vec3D.createVector((query.minX + query.maxX) / 2, y, (query.minZ + query.maxZ) / 2));
        double qx = (query.maxX - query.minX) / 2, qz = (query.maxZ - query.minZ) / 2;
        double ru = Math.abs(c) * qx + Math.abs(s) * qz + .125;
        double rv = Math.abs(s) * qx + Math.abs(c) * qz + .125;
        double u0 = part.minX + Math.max(0, Math.floor((center.xCoord - ru - part.minX) * 8)) / 8;
        double v0 = part.minZ + Math.max(0, Math.floor((center.zCoord - rv - part.minZ) * 8)) / 8;
        for (double u = u0; u < Math.min(part.maxX, center.xCoord + ru); u += .125) {
            for (double v = v0; v < Math.min(part.maxZ, center.zCoord + rv); v += .125) {
                AxisAlignedBB contact = bounds(part, u, Math.min(u + .125, part.maxX), v, Math.min(v + .125, part.maxZ));
                if (contact.intersectsWith(query)) out.add(contact);
            }
        }
    }
}
