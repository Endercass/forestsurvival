package shop.betterthanrealms.forestsurvival

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.FoodProperties
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.block.data.type.TrapDoor
import org.bukkit.event.EventHandler
import org.bukkit.event.HandlerList
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitRunnable


class CookingPot(
    val campfire: Campfire, val pos: Location, val plugin: JavaPlugin
) {
    val allowedFoods = listOf(
        Material.COOKED_BEEF,
        Material.COOKED_CHICKEN,
        Material.COOKED_MUTTON,
        Material.COOKED_PORKCHOP,
        Material.COOKED_SALMON,
        Material.COOKED_COD,
    )


    var state: CookingPotState = CookingPotState.EMPTY
        set(value) {
            field = value
            when (value) {
                CookingPotState.EMPTY -> {
                    val lidData = lid.blockData as TrapDoor
                    lidData.isOpen = true
                    lid.blockData = lidData

                    cauldron.world.playSound(
                        cauldron.location,
                        "minecraft:block.iron_trapdoor.open",
                        1.0f,
                        1.0f
                    )
                }

                CookingPotState.COOKING -> {
                    val lidData = lid.blockData as TrapDoor
                    lidData.isOpen = false
                    lid.blockData = lidData

                    cauldron.world.playSound(
                        cauldron.location,
                        "minecraft:block.iron_trapdoor.close",
                        1.0f,
                        1.0f
                    )
                }
            }
        }

    val contents = Array(size = 3) { null as Material? }

    enum class CookingPotState {
        EMPTY,
        COOKING,
    }

    val cauldron = pos.block
    val lid = pos.clone().add(0.0, 1.0, 0.0).block

    val eventListener = object : Listener {
        @EventHandler
        fun onPlayerInteract(event: PlayerInteractEvent) {
            if (event.clickedBlock == null) return
            if (event.clickedBlock!!.location != cauldron.location) return

            if (event.item == null) return
            if (event.item!!.type !in allowedFoods) return
            if (state != CookingPotState.EMPTY) return

            for (i in contents.indices) {
                if (contents[i] == null) {
                    contents[i] = event.item!!.type
                    event.item!!.amount -= 1
                    if (contents.all { it != null }) {
                        state = CookingPotState.COOKING
                        createCookTask()
                            .runTaskLater(plugin, 20 * 10) // 10 seconds

                    }
                    break
                }
            }

        }

        @EventHandler
        fun onPlayerBreak(event: BlockBreakEvent) {
            if (event.block.location != cauldron.location && event.block.location != lid.location) return
            event.isCancelled = true
            cauldron.type = Material.AIR
            lid.type = Material.AIR

            HandlerList.unregisterAll(this)
            campfire.cookingPot = null
        }
    }

    fun createCookTask(): BukkitRunnable = object : BukkitRunnable() {
        override fun run() {
            if (state == CookingPotState.COOKING) {
                val soup = ItemStack(Material.MUSHROOM_STEW)

                soup.setData(DataComponentTypes.FOOD, FoodProperties.food().saturation(0f).nutrition(10).build())
                soup.lore(
                    listOf(
                        Component.text("A stew made from:").color(
                            TextColor.color(0xFFAA00)
                        )
                    ).plus(
                        contents.map {
                            Component.text("- ${it.toString().lowercase().replace("_", " ").replace("cooked", "")}")
                                .color(
                                    TextColor.color(0xAAAAAA)
                                )
                        })
                )

                cauldron.world.dropItemNaturally(
                    cauldron.location.add(0.5, 1.0, 0.5),
                    soup
                )

                for (i in contents.indices) {
                    contents[i] = null
                }
                state = CookingPotState.EMPTY
            }
        }
    }

    val cookEffectsTask = object : BukkitRunnable() {
        override fun run() {
            if (state == CookingPotState.COOKING) {
                cauldron.world.spawnParticle(
                    org.bukkit.Particle.CAMPFIRE_COSY_SMOKE,
                    cauldron.location.add(0.5, 1.0, 0.5),
                    5,
                    0.2,
                    0.2,
                    0.2,
                    0.01
                )
                cauldron.world.playSound(
                    cauldron.location,
                    "minecraft:block.campfire.crackle",
                    0.5f,
                    1.0f
                )
            }
        }
    }

    init {
        
        cauldron.type = Material.WATER_CAULDRON
        lid.type = Material.IRON_TRAPDOOR

        plugin.server.pluginManager.registerEvents(eventListener, plugin)
        state = CookingPotState.EMPTY

        cookEffectsTask.runTaskTimer(plugin, 0, 10)
    }


}