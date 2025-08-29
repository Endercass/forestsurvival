package shop.betterthanrealms.forestsurvival

import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.block.data.type.Campfire
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.EntityType
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.scheduler.BukkitRunnable

var campfireBlock: Block? = null
var campfireArmorStand: ArmorStand? = null
var campfireScore: Int = 0
var campfireLevel: Int = 0


class CampfireDecayTask(val world: World) : BukkitRunnable() {
    init {
        buildCampfire(world)
    }

    override fun run() {
        if (campfireScore > 0) {
            val amount = if (world.isClearWeather) 1 else 5
            setCampfireStatus(campfireLevel, (campfireScore - amount).coerceAtLeast(0))
        }
    }
}

fun buildCampfire(world: World) {
    if (campfireBlock == null) {
        campfireBlock = world.getBlockAt(0, 64, 0)
    }
    campfireBlock?.type = Material.CAMPFIRE

    if (campfireArmorStand == null || campfireArmorStand?.isDead == true) {
        val nearbyEntities = world.getNearbyEntities(campfireBlock!!.location, 2.0, 2.0, 2.0) { entity ->
            entity is ArmorStand && entity.isMarker
        }
        if (nearbyEntities.isNotEmpty()) {
            campfireArmorStand = nearbyEntities.first() as ArmorStand
        } else {

            campfireArmorStand = world.spawnEntity(
                Location(world, 0.5, 65.0, 0.5),
                EntityType.ARMOR_STAND
            ) as ArmorStand
            campfireArmorStand?.isVisible = false
            campfireArmorStand?.isMarker = true
            campfireArmorStand?.setGravity(false)
            campfireArmorStand?.isCustomNameVisible = true
        }
    }
    setCampfireStatus(1, 0)
}

fun updateCampfire() {
    if (campfireBlock != null) {
        val campfireData = campfireBlock?.blockData as Campfire
        campfireData.isLit = campfireScore > 0
        campfireBlock?.blockData = campfireData
    }
    if (campfireArmorStand != null) {
        val statusText =
            if (campfireScore > 0) "$campfireScore/100 (Level $campfireLevel)" else "Campfire is out! (Level $campfireLevel)"
        campfireArmorStand?.customName(Component.text(statusText))
    }
}

fun setCampfireStatus(level: Int, score: Int = 0) {
    campfireScore = score.coerceIn(0, 100)
    campfireLevel = level.coerceIn(1, 6)

    updateCampfire()
}

val FUEL_SCORES = mapOf(
    Material.COAL to 5,
    Material.CHARCOAL to 5,
    Material.LAVA_BUCKET to 50
)


//fun set
object CampfireFuelEvent : Listener {
    @EventHandler
    fun onPlayerInteract(event: PlayerInteractEvent) {
        if (campfireBlock == null) return
        val player = event.player
        val item = event.item
        if (item != null) {
            val targetBlock = event.clickedBlock
            if (targetBlock != null && targetBlock.location == campfireBlock?.location) {

                if (!FUEL_SCORES.containsKey(item.type)) {
                    return
                }

                event.isCancelled = true
                val fuelScore = FUEL_SCORES[item.type] ?: 0
                if (fuelScore == 0) {
                    player.sendMessage("This item cannot be used as fuel.")
                    return
                }

                event.item?.amount = item.amount - 1

                val newScore = campfireScore + fuelScore
                val newLevel = newScore / 100 + campfireLevel
                if (campfireLevel == 6) {
                    setCampfireStatus(6, newScore.coerceIn(1, 100))
                } else {
                    // give one extra score if the fire would otherwise go out when fueling
                    setCampfireStatus(newLevel, (newScore % 100).coerceAtLeast(1))
                }

                player.sendActionBar {
                    Component.text("Added $fuelScore fuel to the campfire! Fuel: $campfireScore").color(
                        TextColor.color(0x00FF00)
                    )
                }
            }
        }
    }
}

var campfireManagerCommand: LiteralCommandNode<CommandSourceStack> = Commands.literal("campfireManager")
    .then(
        Commands.literal("build")
            .executes { context ->
                var executor = context.source.executor
                if (executor !is Player) {
                    executor?.sendMessage("This command can only be run by a player.")
                    return@executes 0
                }
                buildCampfire(executor.world)
                1
            }
    )
    .then(
        Commands.literal("setStatus")
            .then(
                Commands.argument("level", IntegerArgumentType.integer(0, 100))
                    .then(
                        Commands.argument("score", IntegerArgumentType.integer(0))
                            .executes { context ->
                                var level = IntegerArgumentType.getInteger(context, "level")
                                var score = IntegerArgumentType.getInteger(context, "score")
                                setCampfireStatus(level, score)
                                1
                            }
                    )
            )
    )
    .build()