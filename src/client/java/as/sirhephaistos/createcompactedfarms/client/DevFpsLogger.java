package as.sirhephaistos.createcompactedfarms.client;

import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

/** Development environment only: logs the F3 frame rate once a second ("CCFFPS <fps>") for automated render measurements. */
final class DevFpsLogger {
	private static int ticks;

	private DevFpsLogger() {}

	static void register() {
		if (!FabricLoader.getInstance().isDevelopmentEnvironment()) return;
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || ++ticks % 20 != 0) return;
			String s = mc.fpsString;
			int space = s.indexOf(' ');
			CreateCompactedFarms.LOGGER.info("CCFFPS {}", space > 0 ? s.substring(0, space) : s);
		});
	}
}
