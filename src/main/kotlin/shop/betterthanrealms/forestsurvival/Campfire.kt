package shop.betterthanrealms.forestsurvival

import com.destroystokyo.paper.event.entity.EntityPathfindEvent
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.*
import org.bukkit.attribute.Attribute
import org.bukkit.block.Chest
import org.bukkit.block.data.type.Campfire
import org.bukkit.block.data.type.Sapling
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.EntityType
import org.bukkit.entity.Player
import org.bukkit.entity.Wolf
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.weather.WeatherChangeEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitRunnable
import shop.betterthanrealms.forestsurvival.item.RawMeat
import shop.betterthanrealms.forestsurvival.item.WolfPelt
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

class Campfire(val pos: Location, val plugin: JavaPlugin) {
    var score: Int = 0
        set(value) {
            field = value.coerceIn(0, 100)
            if (!started && field > 0) {
                started = true
            }
            update()
        }
    var level: Int = 1
        set(value) {
            field = value.coerceIn(1, 6)
            update()
        }

    var started: Boolean = false

    val radius: Int
        get() = if (score == 0) 0 else level * 2 + 5

    val armorStand: ArmorStand

    fun createAcceleratedSaplingGrowthTask(location: Location): BukkitRunnable = object : BukkitRunnable() {
        var stages = 100
        override fun run() {
            if (stages <= 0) {
                location.block.type = Material.AIR
                location.world.generateTree(location, rng, TreeType.TREE)
                cancel()
                return
            }

            if (location.block.type != Material.OAK_SAPLING) {
                cancel()
                return
            }

            // reset built-in sapling growth timer
            val saplingData = location.block.blockData as Sapling
            saplingData.stage = 0
            location.block.blockData = saplingData
            stages--

            stages -= (level * rng.nextDouble()).toInt()
        }
    }

    val eventListener = object : Listener {
        @EventHandler
        fun onEntityDeath(event: org.bukkit.event.entity.EntityDeathEvent) {
            if (event.entity == armorStand) {
                event.isCancelled = true
                armorStand.health = armorStand.getAttribute(Attribute.MAX_HEALTH)!!.value
                plugin.server.consoleSender.sendMessage(Component.text("You cannot kill the campfire!"))
            } else if (event.entity is Wolf) {
                event.drops.clear()
                event.drops.add(RawMeat(rng.nextInt(1, 2), "Wolf"))
                if (rng.nextDouble() < 0.25) {
                    event.drops.add(WolfPelt(1))
                }
            }
        }

        @EventHandler
        fun onPlayerBreak(event: BlockBreakEvent) {
            val player = event.player
            if (event.block == pos.block) {
                event.isCancelled = true
                player.sendActionBar(Component.text("You cannot break the campfire!").color(TextColor.color(0xFF0000)))
            }
            if (event.block.location.blockY < pos.blockY - 1) {
                event.isCancelled = true
                player.sendActionBar(
                    Component.text("You cannot dig below the campfire!").color(TextColor.color(0xFF0000))
                )
            }
            when (event.block.type) {
                Material.POPPY, Material.DANDELION, Material.AZURE_BLUET, Material.OXEYE_DAISY,
                Material.SHORT_GRASS, Material.LILY_OF_THE_VALLEY, Material.CORNFLOWER, Material.OAK_LOG, Material.OAK_LEAVES, Material.OAK_PLANKS, Material.OAK_SAPLING, Material.IRON_BARS -> {
                }

                else -> {
                    event.isCancelled = true
                }
            }

            when (event.block.location.distance(pos)) {
                in 0.0..2.0 -> {
                    event.isCancelled = true
                    player.sendActionBar {
                        Component.text("You cannot break blocks this close to the campfire!").color(
                            TextColor.color(0xFF0000)
                        )
                    }
                }

                in 2.0..radius.toDouble() -> {
                }

                else -> {

                }
            }

        }

        @EventHandler
        fun onPlayerPlace(event: org.bukkit.event.block.BlockPlaceEvent) {
            when (event.block.location.distance(pos)) {
                in 0.0..2.0 -> {
                    event.isCancelled = true
                    event.player.sendActionBar {
                        Component.text("You cannot place blocks this close to the campfire!").color(
                            TextColor.color(0xFF0000)
                        )
                    }
                }

                in 2.0..radius.toDouble() -> {
                    when (event.block.type) {
                        Material.CAULDRON -> {
                            event.isCancelled = true

                            event.block.type = Material.AIR
                            event.itemInHand.amount -= 1

                            object : BukkitRunnable() {
                                override fun run() {
                                    CookingPotBlock(event.block.location, plugin)
                                }
                            }.runTaskLater(plugin, 1L)
                        }

                        Material.OAK_SAPLING -> {
                            createAcceleratedSaplingGrowthTask(event.block.location).runTaskTimer(plugin, 0L, 20L)
                        }

                        Material.NOTE_BLOCK -> {
                            OldRadioBlock(event.block.location, plugin)
                        }

                        else -> {
                            // allow placing other blocks
                        }
                    }
                }

                else -> when (event.block.type) {
                    Material.OAK_SAPLING -> {
                        createAcceleratedSaplingGrowthTask(event.block.location).runTaskTimer(plugin, 0L, 20L)
                    }

                    else -> {
                        event.isCancelled = true
                        event.player.sendActionBar {
                            Component.text("You cannot build in the woods! You are free to build within $radius blocks of the campfire.")
                                .color(
                                    TextColor.color(0xFF0000)
                                )
                        }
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
                if (event.clickedBlock == pos.block) {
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
                        player.inventory.addItem(ItemStack.of(Material.BUCKET))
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

        @EventHandler
        fun onEntityPathfind(event: EntityPathfindEvent) {
            if (event.entity is Wolf) {
                // if the wolf is trying to pathfind into the campfire radius, cancel the pathfinding unless it is already inside the radius (e.g. fire level up)
                if (event.loc.distance(pos) < radius && event.entity.location.distance(pos) > radius - 2) {
                    event.isCancelled = true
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
                var amount = if (pos.world.isClearWeather) {
                    -1
                } else {
                    -3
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

    fun createGrowTreeTask(positions: List<Location>): BukkitRunnable = object : BukkitRunnable() {
        var index = 0
        override fun run() {
            if (index >= positions.size) {
                plugin.logger.info("Finished growing trees.")
                cancel()
                return
            }

            val treePos = positions[index]
            treePos.world.generateTree(treePos, rng, TreeType.BIG_TREE)
            index++
        }
    }

    val stepDayCycleTask = object : BukkitRunnable() {
        override fun run() {
            pos.world.time = (pos.world.time + 500) % 24000
        }
    }

    val weatherTask = object : BukkitRunnable() {
        override fun run() {
            if (!started) {
                return
            }
            if (!pos.world.hasStorm() && rng.nextDouble() < 0.1) {
                pos.world.setStorm(true)
                plugin.server.consoleSender.sendMessage { Component.text("[DEBUG] Storm started") }
            } else if (pos.world.hasStorm() && rng.nextDouble() < 0.3) {
                pos.world.setStorm(false)
                plugin.server.consoleSender.sendMessage { Component.text("[DEBUG] Storm ended") }
            }
        }
    }

    val mobsUpkeepTask = object : BukkitRunnable() {
        override fun run() {
            if (!started) {
                return
            }
            val mobs = pos.world.entities.filter { it is Wolf }
            if (mobs.size > level * 2) {
                plugin.logger.info("Removing wolf, current count: ${mobs.size}, target: ${level * 2}")
                val toRemove = mobs.shuffled().take(mobs.size - level * 2)
                toRemove.forEach { it.remove() }
            } else if (mobs.size < level * 2) {
                plugin.logger.info("Spawning wolf, current count: ${mobs.size}, target: ${level * 2}")

                // spawn most be at least twice the radius away from the campfire
                val minRadius = radius * 2
                val maxRadius = level * 32 + 64

                val spawnPos = pos.clone().add(
                    (rng.nextDouble() * (maxRadius - minRadius) + minRadius) * if (rng.nextBoolean()) 1 else -1,
                    0.0,
                    (rng.nextDouble() * (maxRadius - minRadius) + minRadius) * if (rng.nextBoolean()) 1 else -1
                )

                spawnPos.y = spawnPos.world.getHighestBlockYAt(spawnPos).toDouble() + 1.0
                val wolf = spawnPos.world.spawnEntity(spawnPos, EntityType.WOLF) as Wolf

                wolf.setMetadata("persistent", org.bukkit.metadata.FixedMetadataValue(plugin, true))
                wolf.getAttribute(Attribute.MAX_HEALTH)?.baseValue = 8.0 + level * 4.0
                wolf.health = wolf.getAttribute(Attribute.MAX_HEALTH)?.baseValue ?: 8.0
            }

            for (mob in mobs) {
                if (mob is Wolf) {
                    mob.isAngry = true
                    if (mob.target == null || mob.target!!.isDead) {
                        mob.getNearbyEntities(15.0, 15.0, 15.0).filterIsInstance<Player>()
                            .sortedBy { it.location.distance(mob.location) }
                            .forEach { player ->
                                mob.target = player
                            }
                    }

                }
            }
        }
    }

    init {
        pos.world.setGameRule(GameRule.DO_MOB_SPAWNING, false)
        pos.world.setGameRule(GameRule.DO_WEATHER_CYCLE, false)
        pos.world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false)
        pos.world.difficulty = Difficulty.HARD
        pos.world.loadChunk(pos.blockX shr 4, pos.blockZ shr 4)
        pos.world.entities.filter { it is ArmorStand }
            .forEach { it.remove() }

        armorStand = pos.world.spawnEntity(
            pos.clone().add(0.5, 2.0, 0.5),
            EntityType.ARMOR_STAND
        ) as ArmorStand
        armorStand.isVisible = false
        armorStand.isMarker = true
        armorStand.setGravity(false)
        armorStand.isCustomNameVisible = true

        val treePositions = mutableListOf<Location>()

        for (x in -257..257) {
            for (z in -257..257) {
                for (y in 0..20) {
                    val block = pos.clone().add(x.toDouble(), y.toDouble(), z.toDouble()).block

                    if (block.x.absoluteValue == 257 || block.z.absoluteValue == 257) {
                        block.type = Material.OAK_LOG
                        continue
                    }

                    block.type = Material.AIR

                    when (block.type) {
                        Material.OAK_LEAVES, Material.OAK_LOG -> {
                        }

                        else -> {
                        }
                    }
                }
                val floor = pos.clone().add(x.toDouble(), -1.0, z.toDouble()).block
                floor.type = Material.GRASS_BLOCK
                if (rng.nextDouble() < 0.02
                    && floor.location.x.absoluteValue < 240.0 && floor.location.z.absoluteValue < 240.0
                ) {
                    val decorationBlock = pos.clone().add(x.toDouble(), 0.0, z.toDouble()).block
                    if (decorationBlock.location.distance(pos) < 17.0 || treePositions.any { it.distance(decorationBlock.location) < 10.0 }) {
                        continue
                    }

                    if (decorationBlock.type != Material.CAMPFIRE) {
                        val decorationType = when (rng.nextInt(100)) {
                            in 0..10 -> Material.POPPY
                            in 11..20 -> Material.DANDELION
                            in 21..30 -> Material.AZURE_BLUET
                            in 31..40 -> Material.OXEYE_DAISY
                            in 41..50 -> Material.LILY_OF_THE_VALLEY
                            in 51..60 -> Material.CORNFLOWER
                            in 61..72 -> Material.SHORT_GRASS
                            in 72..98 -> Material.OAK_SAPLING
                            in 99..100 -> Material.NOTE_BLOCK
                            else -> Material.POPPY
                        }

                        when (decorationType) {
                            Material.OAK_SAPLING -> {
                                treePositions.add(decorationBlock.location)
                            }

                            Material.NOTE_BLOCK -> {
                                OldRadioBlock(decorationBlock.location, plugin)
                            }

                            else -> {
                                decorationBlock.type = decorationType
                            }
                        }
                    }
                }
            }
        }
        pos.block.type = Material.CAMPFIRE

        pos.clone().add(0.0, 0.0, 5.0).block.type = Material.CRAFTING_TABLE
        pos.clone().add(1.0, 0.0, 5.0).block.let { chest ->
            chest.type = Material.CHEST
            (chest.state as Chest).inventory.addItem(
                ItemStack.of(Material.FLINT_AND_STEEL, 1),
            )
        }


        score = 0
        level = 1

        plugin.server.pluginManager.registerEvents(eventListener, plugin)
        decayTask.runTaskTimer(plugin, 0L, 600L)
        lightningTask.runTaskTimer(plugin, 0L, 200L)
        particleCircleTask.runTaskTimer(plugin, 0L, 2L)
        stepDayCycleTask.runTaskTimer(plugin, 0L, 150L)
        weatherTask.runTaskTimer(plugin, 0L, 600L)
        mobsUpkeepTask.runTaskTimer(plugin, 0L, 200L)
        createGrowTreeTask(treePositions).runTaskTimer(plugin, 0L, 1L)
    }

    fun update() {
        val campfireData = pos.block.blockData as Campfire
        campfireData.isLit = score > 0
        pos.block.blockData = campfireData

        val statusText =
            if (score > 0) "$score/100 (Level $level)" else "Campfire is out! (Level $level)"
        armorStand.customName(Component.text(statusText))

        // add 0.5 so the border is centered on the block, and floor to account for when the supplied location is already centered on a block
        pos.world.worldBorder.center = pos.clone().apply {
            x = floor(x) + 0.5
            z = floor(z) + 0.5
        }
        pos.world.worldBorder.size = level * 64.0 + 128.0 + 1.0
    }

    val fuelScores = mapOf(
        Material.OAK_LOG to 2,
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
