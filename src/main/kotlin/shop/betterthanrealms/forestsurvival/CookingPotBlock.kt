package shop.betterthanrealms.forestsurvival

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.block.data.type.TrapDoor
import org.bukkit.entity.ArmorStand
import org.bukkit.event.EventHandler
import org.bukkit.event.HandlerList
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitRunnable
import shop.betterthanrealms.forestsurvival.item.CookingPot
import shop.betterthanrealms.forestsurvival.item.Stew


class CookingPotBlock(
    pos: Location, val plugin: JavaPlugin
) {
    val allowedFoods = listOf(
        Material.COOKED_BEEF,
        Material.COOKED_CHICKEN,
        Material.COOKED_MUTTON,
        Material.COOKED_PORKCHOP,
        Material.COOKED_SALMON,
        Material.COOKED_COD,
    )

    val armorStand: ArmorStand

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

                CookingPotState.DONE -> {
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

    val contents = Array(size = 3) { null as ItemStack? }

    enum class CookingPotState {
        EMPTY,
        COOKING,
        DONE,
    }

    val cauldron = pos.block
    val lid = pos.clone().add(0.0, 1.0, 0.0).block

    val eventListener = object : Listener {
        @EventHandler
        fun onPlayerInteract(event: PlayerInteractEvent) {
            if (event.clickedBlock == null) return
            if (event.clickedBlock!!.location != cauldron.location) return
            if (event.action != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return

            if (event.item == null) return
            if (state == CookingPotState.EMPTY) {
                if (event.item!!.type !in allowedFoods) return
                for (i in contents.indices) {
                    if (contents[i] == null) {
                        contents[i] = event.item!!.clone()
                        contents[i]!!.amount = 1
                        event.item!!.amount -= 1
                        if (contents.all { it != null }) {
                            state = CookingPotState.COOKING
                        }
                        break
                    }
                }
            } else if (state == CookingPotState.DONE) {
                if (event.item!!.type == Material.BOWL) {
                    event.item?.amount -= 1
                    event.player.inventory.addItem(
                        Stew(contents.map {
                            PlainTextComponentSerializer.plainText().serialize(
                                it!!.itemMeta!!.displayName()!!
                            )
                        }.toTypedArray())
                    )

                    cauldron.world.playSound(
                        cauldron.location,
                        "minecraft:item.bowl.fill",
                        1.0f,
                        1.0f
                    )

                    for (i in contents.indices) {
                        contents[i] = null
                    }
                    state = CookingPotState.EMPTY
                }
            }

        }

        @EventHandler
        fun onPlayerBreak(event: BlockBreakEvent) {
            if (event.block.location != cauldron.location && event.block.location != lid.location) return
            event.isCancelled = true
            cauldron.type = Material.AIR
            lid.type = Material.AIR
            armorStand.remove()

            cookEffectsTask.cancel()

            cauldron.world.dropItemNaturally(cauldron.location, CookingPot(1))
            for (item in contents) {
                if (item != null) {
                    cauldron.world.dropItemNaturally(cauldron.location, item)
                }
            }
            HandlerList.unregisterAll(this)
        }
    }

    val cookEffectsTask = object : BukkitRunnable() {
        var cookTimer = 0
        override fun run() {
            when (state) {
                CookingPotState.EMPTY -> {
                    cookTimer = 20
                    armorStand.customName(
                        Component.text("Pot is empty! Right click to add food.")
                            .color(net.kyori.adventure.text.format.TextColor.color(0x808080))
                    )
                }

                CookingPotState.COOKING -> {
                    armorStand.customName(
                        Component.text("Cooking...")
                            .color(net.kyori.adventure.text.format.TextColor.color(0xFF4500))
                    )

                    cauldron.world.spawnParticle(
                        org.bukkit.Particle.CAMPFIRE_COSY_SMOKE,
                        cauldron.location.clone().add(0.5, 1.0, 0.5),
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
                    cookTimer--

                    if (cookTimer <= 0) {
                        state = CookingPotState.DONE
                    }
                }

                CookingPotState.DONE -> {
                    cauldron.world.spawnParticle(
                        org.bukkit.Particle.CAMPFIRE_COSY_SMOKE,
                        cauldron.location.clone().add(0.5, 1.0, 0.5),
                        2,
                        0.2,
                        0.2,
                        0.2,
                        0.01
                    )

                    armorStand.customName(
                        Component.text("Done! Right click with bowl to collect.")
                            .color(net.kyori.adventure.text.format.TextColor.color(0x00FF00))
                    )
                }
            }
        }
    }

    init {
        cauldron.type = Material.WATER_CAULDRON
        lid.type = Material.IRON_TRAPDOOR

        plugin.server.pluginManager.registerEvents(eventListener, plugin)
        state = CookingPotState.EMPTY

        armorStand = cauldron.world.spawn(cauldron.location.add(0.5, 2.0, 0.5), ArmorStand::class.java)
        armorStand.isVisible = false
        armorStand.isMarker = true
        armorStand.setGravity(false)
        armorStand.isCustomNameVisible = true

        cookEffectsTask.runTaskTimer(plugin, 0, 10)
    }
}