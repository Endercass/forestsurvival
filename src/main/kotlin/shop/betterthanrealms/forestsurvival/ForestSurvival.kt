package shop.betterthanrealms.forestsurvival

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.*
import org.bukkit.plugin.java.JavaPlugin
import shop.betterthanrealms.forestsurvival.item.*

class ForestSurvival : JavaPlugin() {
    val recipes = mapOf<String, Recipe>(
        "bowl" to ShapedRecipe(
            NamespacedKey.fromString("forestsurvival:bowl")!!,
            ItemStack.of(Material.BOWL, 1)
        )
            .shape(
                "   ", "D D", "DDD"
            )
            .setIngredient('D', RecipeChoice.ExactChoice(Sawdust(1))),

        "cooking_pot" to ShapedRecipe(
            NamespacedKey.fromString("forestsurvival:cooking_pot")!!,
            CookingPot(1)
        )
            .shape(
                "   ", "MBM", "MMM"
            )
            .setIngredient('M', RecipeChoice.ExactChoice(MetalDust(1)))
            .setIngredient('B', ItemStack.of(Material.BOWL, 1)),

        "cooked_wolf_meat" to CampfireRecipe(
            NamespacedKey.fromString("forestsurvival:cooked_wolf_meat")!!,
            CookedMeat(1, "Wolf"),
            RecipeChoice.ExactChoice(RawMeat(1, "Wolf")),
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
            MetalDust(2)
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

        lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { commands ->
            commands.registrar().register(giveItemCommand)
        }
    }

    override fun onDisable() {
        // Plugin shutdown logic
    }
}
