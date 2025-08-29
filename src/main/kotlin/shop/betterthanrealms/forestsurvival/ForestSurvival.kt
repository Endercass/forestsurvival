package shop.betterthanrealms.forestsurvival

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import org.bukkit.plugin.java.JavaPlugin

class ForestSurvival : JavaPlugin() {

    override fun onEnable() {
        // Plugin startup logic
        this.lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS, { commands ->
            commands.registrar().register(campfireManagerCommand)
        })
        server.pluginManager.registerEvents(CampfireFuelEvent, this)
        CampfireDecayTask(server.worlds[0]).runTaskTimer(this, 0L, 1200L)
    }

    override fun onDisable() {
        // Plugin shutdown logic
    }
}
