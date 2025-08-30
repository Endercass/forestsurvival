package shop.betterthanrealms.forestsurvival

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.attribute.Attribute
import org.bukkit.block.data.type.Campfire
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.EntityType
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.weather.WeatherChangeEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitRunnable
import kotlin.math.cos
import kotlin.math.sin

class Campfire(val pos: Location, val plugin: JavaPlugin) {
    var score: Int = 0
        set(value) {
            field = value.coerceIn(0, 100)
            update()
        }
    var level: Int = 1
        set(value) {
            field = value.coerceIn(1, 6)
            update()
        }

    val radius: Int
        get() = if (score == 0) 0 else level * 2 + 5

    val armorStand: ArmorStand

    var cookingPot: CookingPot? = null

    val eventListener = object : Listener {
        @EventHandler
        fun onEntityDeath(event: org.bukkit.event.entity.EntityDeathEvent) {
            if (event.entity == armorStand) {
                event.isCancelled = true
                armorStand.health = armorStand.getAttribute(Attribute.MAX_HEALTH)!!.value
                plugin.server.consoleSender.sendMessage(Component.text("You cannot kill the campfire!"))
            }
        }

        @EventHandler
        fun onPlayerBreak(event: BlockBreakEvent) {
            val player = event.player
            if (event.block.location == pos) {
                event.isCancelled = true
                player.sendMessage("You cannot break the campfire!")
            }
        }

        @EventHandler
        fun onPlayerPlace(event: org.bukkit.event.block.BlockPlaceEvent) {
            if (event.block.location.distance(pos) < radius && event.block.location.x != pos.x && event.block.location.z != pos.z) {
                if (event.block.type == Material.CAULDRON) {
                    if (cookingPot == null) {
                        event.isCancelled = true

                        event.block.type = Material.AIR
                        event.itemInHand.amount -= 1

                        object : BukkitRunnable() {
                            override fun run() {
                                cookingPot = CookingPot(this@Campfire, event.block.location, plugin)
                            }
                        }.runTaskLater(plugin, 1L)
                    }
                }
            }
        }

        // prevent weather from entering thunderstorm state, but allow rain
        @EventHandler
        fun onWeatherChange(
            event:
            WeatherChangeEvent
        ) {
            plugin.server.consoleSender.sendMessage { Component.text("[DEBUG] Weather change event: to ${event.toWeatherState()}") }
            if (event.toWeatherState() && pos.world.hasStorm()) {
                event.isCancelled = true
            }
        }

        @EventHandler
        fun onPlayerInteract(event: PlayerInteractEvent) {
            val player = event.player
            val item = event.item
            if (item != null && event.action == org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
                val targetBlock = event.clickedBlock
                if (targetBlock != null && targetBlock.location == pos) {

                    if (!fuelScores.containsKey(item.type)) {
                        return
                    }

                    event.isCancelled = true

                    if (score > 0 && item.type == Material.FLINT_AND_STEEL) {
                        player.sendMessage {
                            Component.text("The campfire is already lit!").color(TextColor.color(0xFF0000))
                        }
                        return
                    }

                    val fuelScore = addFuel(item.type, item.amount)
                    if (fuelScore == 0) {
                        return
                    }
                    if (item.type == Material.LAVA_BUCKET) {
                        player.inventory.addItem(ItemStack(Material.BUCKET))
                    }
                    item.amount = 0

                    player.sendActionBar {
                        Component.text("Added $fuelScore fuel to the campfire! Fuel: $score").color(
                            TextColor.color(0x00FF00)
                        )
                    }
                }
            }
        }
    }

    val particleCircleTask = object : BukkitRunnable() {
        var angle = 0.0
        override fun run() {
            val step = Math.PI / 32
            if (score > 0) {
                for (i in 0 until 64) {
                    val x = radius * cos(angle + i * step)
                    val z = radius * sin(angle + i * step)
                    pos.world.spawnParticle(
                        Particle.FLAME,
                        pos.x + 0.5 + x,
                        pos.y + 0.5,
                        pos.z + 0.5 + z,
                        0,
                        0.0,
                        0.0,
                        0.0,
                        0.0
                    )
                }
                angle += step
                if (angle > Math.PI * 2) {
                    angle -= Math.PI * 2
                }
            }
        }
    }

    val decayTask = object : BukkitRunnable() {
        override fun run() {
            if (score > 0) {
                var amount = (-4 + level / 2)
                if (!pos.world.isClearWeather) {
                    amount *= 2
                }

                score = (score + amount).coerceAtLeast(0)
            }
        }
    }

    val rng = java.util.Random()

    val lightningTask = object : BukkitRunnable() {
        override fun run() {
            if (pos.world.hasStorm()) {


                val roll = rng.nextDouble()
                var hitDirect = false

                val eligiblePlayers = pos.world.players.filter { player ->
                    player.gameMode.name != "SPECTATOR" && player.gameMode.name != "CREATIVE" && (player.location.distance(
                        pos
                    ) > radius || score == 0)
                }

                val strikePos = if (roll < 0.15) {
                    // 15% chance to strike the campfire directly
                    hitDirect = true
                    pos
                } else if (roll < 0.50) {
                    // 35% chance to strike in a 20 block radius around the campfire
                    pos.clone().add(rng.nextInt(40) - 20.0, 0.0, rng.nextInt(40) - 20.0)
                } else if (roll < 0.65) {
                    // 15% chance to strike a player directly
                    if (eligiblePlayers.isEmpty()) {
                        pos.clone().add(rng.nextInt(100) - 50.0, 0.0, rng.nextInt(100) - 50.0)
                    } else {
                        hitDirect = true
                        eligiblePlayers[rng.nextInt(eligiblePlayers.size)].location
                    }
                } else {
                    // 35% chance to strike in a 20 block radius around a random player
                    if (pos.world.players.isEmpty()) {
                        pos.clone().add(rng.nextInt(100) - 50.0, 0.0, rng.nextInt(100) - 50.0)
                    } else {
                        val player = pos.world.players[rng.nextInt(pos.world.players.size)]
                        player.location.clone().add(rng.nextInt(40) - 20.0, 0.0, rng.nextInt(40) - 20.0)
                    }
                }

                if (strikePos.y < pos.world.seaLevel) {
                    strikePos.y = pos.world.seaLevel.toDouble()
                }

                strikePos.y = strikePos.world.getHighestBlockYAt(strikePos).toDouble()

                if (hitDirect) {
                    strikePos.world.strikeLightning(strikePos)
                } else {
                    strikePos.world.strikeLightningEffect(strikePos)
                }

                if (strikePos.distance(pos) < 3.0 && score > 0) {
                    score = (score - 25).coerceAtLeast(0)
                }
            }
        }
    }

    init {
        val nearbyEntities = pos.getNearbyEntities(2.0, 2.0, 2.0).filter { entity ->
            entity is ArmorStand && entity.isMarker
        }
        if (nearbyEntities.isNotEmpty()) {
            armorStand = nearbyEntities.first() as ArmorStand
        } else {
            armorStand = pos.world.spawnEntity(
                pos.add(0.5, 1.0, 0.5),
                EntityType.ARMOR_STAND
            ) as ArmorStand
            armorStand.isVisible = false
            armorStand.isMarker = true
            armorStand.setGravity(false)
            armorStand.isCustomNameVisible = true
        }

        pos.block.type = Material.CAMPFIRE

        score = 0
        level = 1

        plugin.server.pluginManager.registerEvents(eventListener, plugin)
        decayTask.runTaskTimer(plugin, 0L, 600L)
        lightningTask.runTaskTimer(plugin, 0L, 200L)
        particleCircleTask.runTaskTimer(plugin, 0L, 2L)
    }

    fun update() {
        val campfireData = pos.block.blockData as Campfire
        campfireData.isLit = score > 0
        pos.block.blockData = campfireData

        val statusText =
            if (score > 0) "$score/100 (Level $level)" else "Campfire is out! (Level $level)"
        armorStand.customName(Component.text(statusText))
    }

    val fuelScores = mapOf(
        Material.COAL to 5,
        Material.CHARCOAL to 5,
        Material.LAVA_BUCKET to 50,
        Material.FLINT_AND_STEEL to 10,
    )

    fun addFuel(material: Material, amount: Int): Int {
        val fuelScore = fuelScores[material] ?: 0
        if (fuelScore == 0) {
            return 0
        }
        val totalFuel = fuelScore * amount
        val newScore = score + totalFuel
        val newLevel = newScore / 100 + level
        if (level == 6) {
            score = newScore.coerceIn(1, 100)
        } else {
            // give one extra score if the fire would otherwise go out when fueling
            score = (newScore % 100).coerceAtLeast(1)
            level = newLevel.coerceIn(1, 6)
        }
        return totalFuel
    }
}
