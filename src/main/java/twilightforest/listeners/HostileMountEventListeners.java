package twilightforest.listeners;

import carminite.events.api.EntityEvents;
import carminite.events.api.TickEvents;
import carminite.events.modified.CarminiteEntityTeleportEvent;
import carminite.events.neoforge.EntityMountEvent;
import carminite.events.neoforge.EntityTickEvent;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import tamaized.beanification.Component;
import tamaized.beanification.PostConstruct;
import twilightforest.TFCommon;
import twilightforest.entity.IHostileMount;
import twilightforest.init.TFDamageTypes;
import twilightforest.init.TFDataAttachments;

@Component
public class HostileMountEventListeners {
	public static volatile boolean allowDismount = false;

	@PostConstruct
	private void setup() {
		TFCommon.LOGGER.warn("PostConstruct method invoked for class {} in environment {}", this.getClass().getName(), FabricLoader.getInstance().getEnvironmentType());
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(this::handleMountDamage);
		EntityEvents.CARMINITE_ENTITY_TELEPORT.register(this::preventTeleportingOffHostileMounts);
		EntityEvents.ENTITY_MOUNT.register(this::preventMountDismount);
		TickEvents.ENTITY_TICK_POST.register(this::preventHostileMountCrouching);
		ServerPlayerEvents.JOIN.register(this::playerLogOut);
	}

	private boolean handleMountDamage(LivingEntity entity, DamageSource source, float amount) {
		// lets not make the player take suffocation damage if riding something
		if (entity instanceof Player && isRidingUnfriendly(entity) && source.is(DamageTypes.IN_WALL)) {
			return false;
		}

		if (source.is(DamageTypes.FALL) && entity.getAttachedOrCreate(TFDataAttachments.YETI_THROWING).getThrown()) {
			entity.hurt(TFDamageTypes.getEntityDamageSource(entity.level(), TFDamageTypes.YEETED, entity.getAttachedOrCreate(TFDataAttachments.YETI_THROWING).getThrower()), amount);
			return false;
		}

		return true;
	}

	private void playerLogOut(ServerPlayer player) {
		hostileDismount(player);
	}

	private void preventTeleportingOffHostileMounts(CarminiteEntityTeleportEvent event) {
		// if our grabbed target tries to teleport dont let them
		if (event.getEntity() instanceof LivingEntity living && isRidingUnfriendly(living)) {
			event.setCanceled(true);
		}
	}

	public static void hostileDismount(Entity rider) {
		HostileMountEventListeners.allowDismount = true;
		rider.stopRiding();
		HostileMountEventListeners.allowDismount = false;
	}

	private void preventMountDismount(EntityMountEvent event) {
		if (!event.getLevel().isClientSide() &&
			!event.isMounting() && event.getEntityBeingMounted().isAlive() &&
			event.getEntityMounting() instanceof Player player && player.isAlive() &&
			isRidingUnfriendly(player) && !allowDismount && !player.getAbilities().invulnerable)
			event.setCanceled(true);
	}

	private void preventHostileMountCrouching(EntityTickEvent.Post event) {
		if (event.getEntity() instanceof IHostileMount)
			event.getEntity().getPassengers().forEach(e -> e.setShiftKeyDown(false));
	}

	public static boolean isRidingUnfriendly(LivingEntity entity) {
		return entity.isPassenger() && entity.getVehicle() instanceof IHostileMount;
	}
}