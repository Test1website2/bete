package com.betenoire;

import java.util.UUID;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;

/**
 * Akumu: Bete's pink blob. A vanilla Slime with its brain, physics, sound and vulnerability switched off,
 * moved around by {@link AkumuManager}. Because it is a real entity every player sees it with no extra
 * packets, and it is drawn by AkumuRenderer (a SlimeRenderer with a pink texture).
 */
public class AkumuEntity extends Slime {
	private UUID ownerId;

	public AkumuEntity(EntityType<? extends Slime> type, Level level) {
		super(type, level);
		this.setNoAi(true);
		this.setInvulnerable(true);
		this.setNoGravity(true);
		this.setSilent(true);
		this.setPersistenceRequired();
		this.noPhysics = true;
	}

	public UUID getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(UUID ownerId) {
		this.ownerId = ownerId;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean isPickable() {
		return false; // arrows, punches and crosshairs pass straight through
	}
}
