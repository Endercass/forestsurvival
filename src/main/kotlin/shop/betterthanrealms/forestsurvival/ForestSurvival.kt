package shop.betterthanrealms.forestsurvival

import org.bukkit.plugin.java.JavaPlugin

class ForestSurvival : JavaPlugin() {

    override fun onEnable() {
        Campfire(server.worlds[0].getBlockAt(0, 100, 0).location, this)
    }

    override fun onDisable() {
        // Plugin shutdown logic
    }
}
