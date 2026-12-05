package com.betenoire.client;

import java.util.ArrayList;
import java.util.List;

import com.betenoire.net.DomeS2C;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Negative Domes the server told us about, and whether the local camera is inside one. Client thread only. */
public final class ClientDomes {
	private ClientDomes() {}

	private record Dome(double x, double y, double z, float radius, long start, int duration, int expand) {
		double radiusAt(long tick) {
			double t = Math.min(1.0, (tick - start) / (double) Math.max(1, expand));
			return radius * (1 - (1 - t) * (1 - t));
		}
	}

	private static final List<Dome> DOMES = new ArrayList<>();

	/** Set by the optional NegativeInversion class; when true the white wash is skipped. */
	public static boolean realInversion;
	/** 0..1, eases in when the camera enters a dome and out when it leaves. */
	public static float fade;

	public static void add(DomeS2C p) {
		DOMES.add(new Dome(p.x(), p.y(), p.z(), p.radius(), ClientBeteState.tick, p.durationTicks(), p.expandTicks()));
	}

	public static void clientTick(Minecraft mc) {
		DOMES.removeIf(d -> ClientBeteState.tick - d.start() >= d.duration());
		boolean in = mc.player != null && inside(mc.player.getEyePosition());
		fade += ((in ? 1f : 0f) - fade) * 0.25f;
		if (fade < 0.01f) {
			fade = 0f;
		}
	}

	public static boolean inside(Vec3 p) {
		for (Dome d : DOMES) {
			double r = d.radiusAt(ClientBeteState.tick);
			double dx = p.x - d.x();
			double dy = p.y - d.y();
			double dz = p.z - d.z();
			if (dy >= -2.0 && dx * dx + dy * dy + dz * dz <= r * r) {
				return true;
			}
		}
		return false;
	}

	public static void reset() {
		DOMES.clear();
		fade = 0f;
	}
}
