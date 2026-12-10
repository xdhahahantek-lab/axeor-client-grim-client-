package pl.simplecheat;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Rejestr wszystkich modulow + ich implementacje (wersja vanilla, bez zadnych obejsc antycheatow). */
public final class Modules {

	public static final KillAura KILL_AURA = new KillAura();
	public static final Fly FLY = new Fly();
	public static final AutoSprint SPRINT = new AutoSprint();
	public static final Speed SPEED = new Speed();
	public static final Step STEP = new Step();
	public static final AutoTool AUTO_TOOL = new AutoTool();
	public static final AutoRespawn AUTO_RESPAWN = new AutoRespawn();
	public static final Fullbright FULLBRIGHT = new Fullbright();
	public static final Esp ESP = new Esp();
	public static final Xray XRAY = new Xray();
	public static final HudModule HUD = new HudModule();

	public static final List<Feature> ALL = List.of(
			KILL_AURA,
			FLY, SPRINT, SPEED, STEP,
			AUTO_TOOL, AUTO_RESPAWN,
			FULLBRIGHT, ESP, XRAY,
			HUD
	);

	static {
		HUD.setEnabled(true);
	}

	private Modules() {
	}

	public static List<Feature> byCategory(Feature.Category category) {
		List<Feature> out = new ArrayList<>();
		for (Feature f : ALL) {
			if (f.category == category) {
				out.add(f);
			}
		}
		return out;
	}

	// ---------------------------------------------------------------- Combat

	/** Atakuje najblizszy cel w zasiegu, gdy pasek ataku jest naladowany. Bez rotacji i bez zadnych obejsc. */
	public static final class KillAura extends Feature {
		private static final double RANGE = 3.8;

		KillAura() {
			super("KillAura", "Hits the nearest target in range", Category.COMBAT);
		}

		@Override
		public void onTick(MinecraftClient mc) {
			ClientPlayerEntity player = mc.player;
			if (player == null || mc.world == null || mc.interactionManager == null || mc.currentScreen != null) {
				return;
			}
			if (player.getAttackCooldownProgress(0.5f) < 1.0f) {
				return;
			}

			LivingEntity best = null;
			double bestDist = RANGE * RANGE;
			for (Entity e : mc.world.getEntities()) {
				if (e == player || !(e instanceof LivingEntity living) || e instanceof ArmorStandEntity) {
					continue;
				}
				if (!living.isAlive() || living.isInvulnerable()) {
					continue;
				}
				double d = player.squaredDistanceTo(living);
				if (d < bestDist) {
					bestDist = d;
					best = living;
				}
			}

			if (best != null) {
				mc.interactionManager.attackEntity(player, best);
				player.swingHand(Hand.MAIN_HAND);
			}
		}
	}

	// -------------------------------------------------------------- Movement

	public static final class Fly extends Feature {
		Fly() {
			super("Fly", "Creative-style flight", Category.MOVEMENT);
		}

		@Override
		protected void onEnable() {
			ClientPlayerEntity p = MinecraftClient.getInstance().player;
			if (p != null) {
				p.getAbilities().allowFlying = true;
				p.getAbilities().flying = true;
			}
		}

		@Override
		protected void onDisable() {
			ClientPlayerEntity p = MinecraftClient.getInstance().player;
			if (p != null) {
				p.getAbilities().setFlySpeed(0.05f);
				if (!p.isCreative() && !p.isSpectator()) {
					p.getAbilities().allowFlying = false;
					p.getAbilities().flying = false;
				}
			}
		}

		@Override
		public void onTick(MinecraftClient mc) {
			mc.player.getAbilities().allowFlying = true;
			mc.player.getAbilities().setFlySpeed(0.08f);
		}
	}

	public static final class AutoSprint extends Feature {
		AutoSprint() {
			super("Sprint", "Always sprint while moving forward", Category.MOVEMENT);
		}

		@Override
		public void onTick(MinecraftClient mc) {
			if (mc.options.forwardKey.isPressed() && !mc.player.isSneaking()) {
				mc.player.setSprinting(true);
			}
		}
	}

	public static final class Speed extends Feature {
		Speed() {
			super("Speed", "Faster movement on the ground", Category.MOVEMENT);
		}

		@Override
		public void onTick(MinecraftClient mc) {
			ClientPlayerEntity p = mc.player;
			boolean moving = mc.options.forwardKey.isPressed() || mc.options.backKey.isPressed()
					|| mc.options.leftKey.isPressed() || mc.options.rightKey.isPressed();
			if (!moving || !p.isOnGround() || p.isSneaking()) {
				return;
			}
			Vec3d v = p.getVelocity();
			double horizontal = Math.hypot(v.x, v.z);
			if (horizontal > 0.001 && horizontal < 0.4) {
				p.setVelocity(v.x * 1.2, v.y, v.z * 1.2);
			}
		}
	}

	public static final class Step extends Feature {
		Step() {
			super("Step", "Walk up full blocks", Category.MOVEMENT);
		}

		private static void setStepHeight(double value) {
			ClientPlayerEntity p = MinecraftClient.getInstance().player;
			if (p == null) {
				return;
			}
			EntityAttributeInstance attr = p.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
			if (attr != null) {
				attr.setBaseValue(value);
			}
		}

		@Override
		protected void onEnable() {
			setStepHeight(1.0);
		}

		@Override
		protected void onDisable() {
			setStepHeight(0.6);
		}

		@Override
		public void onTick(MinecraftClient mc) {
			setStepHeight(1.0);
		}
	}

	// ---------------------------------------------------------------- Player

	/** Podczas kopania wybiera na pasku najszybsze narzedzie do bloku, na ktory patrzysz. */
	public static final class AutoTool extends Feature {
		AutoTool() {
			super("AutoTool", "Picks the fastest tool for the block", Category.PLAYER);
		}

		@Override
		public void onTick(MinecraftClient mc) {
			if (mc.currentScreen != null || mc.world == null || !mc.options.attackKey.isPressed()) {
				return;
			}
			if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
				return;
			}
			BlockState state = mc.world.getBlockState(hit.getBlockPos());
			if (state.isAir()) {
				return;
			}

			PlayerInventory inv = mc.player.getInventory();
			int best = inv.selectedSlot;
			float bestSpeed = inv.getStack(best).getMiningSpeedMultiplier(state);
			for (int i = 0; i < 9; i++) {
				float speed = inv.getStack(i).getMiningSpeedMultiplier(state);
				if (speed > bestSpeed) {
					bestSpeed = speed;
					best = i;
				}
			}
			if (best != inv.selectedSlot) {
				inv.selectedSlot = best;
			}
		}
	}

	public static final class AutoRespawn extends Feature {
		AutoRespawn() {
			super("AutoRespawn", "Skips the death screen", Category.PLAYER);
		}

		@Override
		public void onTick(MinecraftClient mc) {
			if (mc.currentScreen instanceof DeathScreen) {
				mc.player.requestRespawn();
			}
		}
	}

	// --------------------------------------------------------------- Visuals

	public static final class Fullbright extends Feature {
		Fullbright() {
			super("Fullbright", "Maximum brightness everywhere", Category.VISUALS);
		}

		@Override
		protected void onDisable() {
			ClientPlayerEntity p = MinecraftClient.getInstance().player;
			if (p != null) {
				p.removeStatusEffect(StatusEffects.NIGHT_VISION);
			}
		}

		@Override
		public void onTick(MinecraftClient mc) {
			mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
		}
	}

	/** ESP przez wbudowany efekt swiecenia (kontur widoczny przez sciany), ustawiany tylko po stronie klienta. */
	public static final class Esp extends Feature {
		Esp() {
			super("ESP", "Outlines entities through walls", Category.VISUALS);
		}

		@Override
		protected void onDisable() {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.world == null) {
				return;
			}
			for (Entity e : mc.world.getEntities()) {
				if (e instanceof LivingEntity && e != mc.player) {
					e.setGlowing(false);
				}
			}
		}

		@Override
		public void onTick(MinecraftClient mc) {
			if (mc.world == null) {
				return;
			}
			for (Entity e : mc.world.getEntities()) {
				if (e instanceof LivingEntity && e != mc.player) {
					e.setGlowing(true);
				}
			}
		}
	}

	/** X-Ray: renderuje tylko rudy (patrz BlockMixin). */
	public static final class Xray extends Feature {
		public static final Set<Block> BLOCKS = Set.of(
				Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE,
				Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
				Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE,
				Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE,
				Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE,
				Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE,
				Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE,
				Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE,
				Blocks.NETHER_GOLD_ORE, Blocks.NETHER_QUARTZ_ORE,
				Blocks.ANCIENT_DEBRIS, Blocks.SPAWNER
		);

		Xray() {
			super("X-Ray", "Shows only ores and spawners", Category.VISUALS);
		}

		@Override
		protected void onEnable() {
			reloadWorld();
		}

		@Override
		protected void onDisable() {
			reloadWorld();
		}

		private static void reloadWorld() {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.worldRenderer != null && mc.world != null) {
				mc.worldRenderer.reload();
			}
		}
	}

	// ---------------------------------------------------------------- Client

	public static final class HudModule extends Feature {
		HudModule() {
			super("HUD", "Watermark and active module list", Category.CLIENT);
		}
	}
}
