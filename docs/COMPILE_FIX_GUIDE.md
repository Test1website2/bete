# If `./gradlew build` fails - read this first

This project was written without being able to compile it (no network, no Minecraft jars where it was made).
It was checked against the 1.21.11 docs and mappings pages wherever possible, but expect a handful of small
errors on the first build. They are almost always a renamed method or a moved import, and are one-line fixes.

**How to report a problem:** paste the first 5 lines of the Gradle error (file name + line + message). One error
often causes a dozen others, so always start with the FIRST one.

Everything is written with Mojang mappings. In IntelliJ, `Alt+Enter` on a red import usually offers the right
class. Below, the calls I am least sure of, most likely to fail first, with the fallback.

| # | Where | Call | If it fails |
|---|-------|------|-------------|
| 1 | build.gradle, gradle.properties | Loom `1.14-SNAPSHOT` (plugin id `fabric-loom`), Fabric API `0.141.3+1.21.11`, loader `0.18.4`, Gradle `9.2.1` | a version "not found": pick the newest 1.21.11 one on fabricmc.net/develop. With Loom 1.15+ the plugin id becomes `net.fabricmc.fabric-loom-remap` |
| 2 | NegativeDome | `net.minecraft.world.entity.projectile.Projectile` import, `getEntitiesOfClass`, `setOwner` | projectile classes were reorganised in 1.21.9+; fix the import path |
| 3 | BeteCombat, NegativeDome, Kleptophobia | `LivingEntity.hurtServer(ServerLevel, DamageSource, float)`, fields `invulnerableTime`, `hasImpulse` | older name `hurt(DamageSource, float)`; fields may be accessor methods |
| 4 | AkumuBlock, NegativeDome | `ServerLivingEntityEvents.ALLOW_DAMAGE` lambda `(entity, source, amount)` | check the interface in Fabric API; `DamageSource.getSourcePosition()`, `DamageTypeTags.BYPASSES_SHIELD` |
| 5 | BeteFx and everywhere | `new DustParticleOptions(int rgb, float size)` | 1.21.11 takes an int colour; older versions a Vector3f |
| 6 | BeteFx | `ServerLevel.sendParticles(options, x,y,z, count, dx,dy,dz, speed)` | check the parameter order in your IDE |
| 7 | Sounds | `SoundEvents.WARDEN_SONIC_CHARGE`, `ELDER_GUARDIAN_CURSE`, `AMETHYST_*`, `TRIDENT_*`, `SLIME_BLOCK_*`, `SHIELD_BREAK` ... | a missing constant: pick any other sound. `BeteFx.sound` accepts both `SoundEvent` and `Holder<SoundEvent>` |
| 8 | Particles | `ParticleTypes.SONIC_BOOM`, `REVERSE_PORTAL`, `END_ROD`, `WITCH`, `CRIT`, `SWEEP_ATTACK`, `POOF`, `SOUL` | swap for another simple particle |
| 9 | Aicophobia | `player.connection.teleport(x, y, z, yaw, pitch)` | use `player.teleportTo(level, x, y, z, Set.of(), yaw, pitch, false)` |
| 10 | BeteCombat | `new ClientboundSetEntityMotionPacket(entity)` | constructor `(int id, Vec3 movement)` |
| 11 | Stun, BeteManager | `Attributes.MOVEMENT_SPEED / JUMP_STRENGTH / MAX_HEALTH / ARMOR`, `AttributeModifier(Identifier, double, Operation)`, `addOrUpdateTransientModifier`, `removeModifier(Identifier)` | names are stable in 1.21+, but the modifier id type is `Identifier` in 1.21.11 |
| 12 | Stun | `UseItemCallback / UseBlockCallback / AttackBlockCallback / AttackEntityCallback` lambdas returning `InteractionResult` | check the parameter lists on the Fabric API javadoc |
| 13 | BeteNet, payloads | `StreamCodec.ofMember(write, read)`, `StreamCodec.composite` | `StreamCodec.of((buf, v) -> ..., buf -> ...)` is the same thing with swapped argument order |
| 14 | BeteHud, StunOverlay, DomeOverlay | `HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id, element)`, `GuiGraphics.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, tw, th)`, `drawString(font, text, x, y, color, shadow)`, `fill(x1, y1, x2, y2, color)` | the Fabric 1.21.11 docs "Rendering in the HUD" page has working examples |
| 15 | BeteKeys | `KeyMapping.Category.register(id)`, `KeyBindingHelper.registerKeyBinding` | see docs.fabricmc.net/1.21.11/develop/key-mappings |
| 16 | Aicophobia | `Level.noCollision(Entity, AABB)` | `level.noCollision(box)` |
| 17 | AkumuManager | `ServerEntityEvents.ENTITY_LOAD`, `level.addFreshEntity`, `setYBodyRot`, `setYHeadRot` | -- |
| 18 | ModEntities | `EntityType.Builder.of(..).build(ResourceKey)`, `FabricDefaultAttributeRegistry.register` | `build(key)` is required since 1.21.2 |
| 19 | AkumuRenderer | `SlimeRenderer`, `SlimeRenderState` import path; `getTextureLocation(SlimeRenderState)` | both live in `net.minecraft.client.renderer.entity[.state]` |
| 20 | BeteSkins, mixin | `new ClientAsset.ResourceTexture(id, texturePath)`, `new PlayerSkin(body, cape, elytra, model, secure)`, `PlayerInfo.getSkin()` | confirmed against 1.21.11 mappings pages; if the mixin ever fails to apply it only logs a warning |
| 21 | Rhabdophobia / BeteLock | `ServerPlayer.sendSystemMessage`, `ServerLevel.players()`, `getEntity(UUID)` | -- |

## Runtime problems (the game starts but something is off)
- **Akumu has a green shell:** add `this.layers.clear();` to the `AkumuRenderer` constructor.
- **Bete keeps the normal skin:** the skin mixin did not apply. Search `latest.log` for `betenoire` / `AbstractClientPlayer`.
- **No HUD:** check the log for a `HudElementRegistry` error; HUD code is in `BeteHud.java`.
- **Everything is too strong / weak:** edit `config/betenoire.json` (created on first launch).
- **Optional extras that ship outside `src/`:** `experimental/NegativeInversion.java.txt` (true colour inversion) and
  `experimental/PlayerModelPoseMixin.java.txt` (body poses). Both explain how to switch them on.
