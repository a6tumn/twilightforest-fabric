package twilightforest.client.listeners;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import tamaized.beanification.Component;
import tamaized.beanification.PostConstruct;
import tamaized.beanification.connector.fabric.RequiresEnvironment;
import twilightforest.TFCommon;
import twilightforest.client.LockedBiomeToast;
import twilightforest.util.Restriction;

import java.util.Optional;

@RequiresEnvironment(EnvType.CLIENT)
@Component
public class LockedBiomeToastEventListeners {
	private static boolean shownToast = false;
	private static int timeUntilToast = 60;
	private static boolean progressionEnforced = true;

	@PostConstruct
	private void setup() {
		TFCommon.LOGGER.warn("PostConstruct method invoked for class {} in environment {}", this.getClass().getName(), FabricLoader.getInstance().getEnvironmentType());
		ClientTickEvents.END_CLIENT_TICK.register(_ -> this.tickLockedToastLogic());
	}

	private void tickLockedToastLogic() {
		Player player = Minecraft.getInstance().player;
		if (player == null || !(player.level() instanceof ClientLevel level))
			return;

		//attempt to send a biome locked toast if our player is in a locked biome, only every 5 ticks
		if (level.isClientSide() && player.tickCount % 5 == 0
			&& progressionEnforced
			&& !player.isCreative() && !player.isSpectator() && !TFCommon.config().getDisableLockedBiomeToasts()) {
			Optional<Restriction> restriction = Restriction.getRestrictionForBiome(level.getBiome(player.blockPosition()).value(), player);
			if (restriction.isPresent() && restriction.get().lockedBiomeToast() != null) {
				timeUntilToast--;
				if (!shownToast && timeUntilToast <= 0) {
					Minecraft.getInstance().gui.toastManager().addToast(new LockedBiomeToast(restriction.get().lockedBiomeToast().create()));
					shownToast = true;
				}
			} else {
				if (shownToast) {
					timeUntilToast = 60;
					shownToast = false;
				}
			}
		}
	}

	public static void setProgressionEnforced(boolean enforce) {
		progressionEnforced = enforce;
	}
}
