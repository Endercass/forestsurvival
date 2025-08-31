package shop.betterthanrealms.forestsurvival

import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.CampfireRecipe
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.Recipe
import org.bukkit.inventory.ShapelessRecipe
import org.bukkit.plugin.java.JavaPlugin
import shop.betterthanrealms.forestsurvival.item.MetalDust
import shop.betterthanrealms.forestsurvival.item.OldRadio
import shop.betterthanrealms.forestsurvival.item.Sawdust

class ForestSurvival : JavaPlugin() {
    val recipes = mapOf<String, Recipe>(
        "cooked_porkchop" to CampfireRecipe(
            NamespacedKey.fromString("forestsurvival:cooked_porkchop")!!,
            ItemStack.of(Material.COOKED_PORKCHOP, 1),
            Material.PORKCHOP,
            0.0f,
            0
        ),
        "cooked_beef" to CampfireRecipe(
            NamespacedKey.fromString("forestsurvival:cooked_beef")!!,
            ItemStack.of(Material.COOKED_BEEF, 1),
            Material.BEEF,
            0.0f,
            0
        ),
        "ingot_metal_dust" to ShapelessRecipe(
            NamespacedKey.fromString("forestsurvival:ingot_metal_dust")!!,
            MetalDust(4)
        )
            .addIngredient(ItemStack.of(Material.IRON_INGOT)),
        "logs_sawdust" to ShapelessRecipe(NamespacedKey.fromString("forestsurvival:logs_sawdust")!!, Sawdust(4))
            .addIngredient(ItemStack.of(Material.OAK_LOG)),
        "planks" to ShapelessRecipe(
            NamespacedKey.fromString("forestsurvival:planks")!!,
            ItemStack.of(Material.OAK_PLANKS, 2)
        )
            .addIngredient(Sawdust(1)),
        "bars" to ShapelessRecipe(
            NamespacedKey.fromString("forestsurvival:bars")!!,
            ItemStack.of(Material.IRON_BARS, 2)
        )
            .addIngredient(MetalDust(1)),
        "old_radio_metal_dust" to ShapelessRecipe(
            NamespacedKey.fromString("forestsurvival:old_radio_metal_dust")!!,
            MetalDust(6)
        )
            .addIngredient(OldRadio(1)),
    )

    override fun onEnable() {
        Campfire(server.worlds[0].getBlockAt(0, 100, 0).location, this)
        server.clearRecipes()
        
        recipes.forEach { (_, recipe) ->
            server.addRecipe(recipe)
        }

        server.pluginManager.registerEvents(object : org.bukkit.event.Listener {
            @org.bukkit.event.EventHandler
            fun onPlayerJoin(event: org.bukkit.event.player.PlayerJoinEvent) {
                val player = event.player
                player.discoverRecipes(recipes.keys.map {
                    NamespacedKey.fromString("forestsurvival:$it")!!
                })
            }
        }, this)


    }

    override fun onDisable() {
        // Plugin shutdown logic
    }
}
