package shop.betterthanrealms.forestsurvival

import org.bukkit.Location
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitRunnable
import org.bukkit.scheduler.BukkitTask
import shop.betterthanrealms.forestsurvival.item.OldRadio

class OldRadioBlock(val pos: Location, val plugin: JavaPlugin) {
    var musicTask: BukkitTask? = null

    var rng = java.util.Random()

    val eventListener = object : Listener {
        @EventHandler
        fun onPlayerBreakBlock(event: org.bukkit.event.block.BlockBreakEvent) {
            if (event.block.location == pos) {
                event.isCancelled = true
                pos.block.type = org.bukkit.Material.AIR
                org.bukkit.event.HandlerList.unregisterAll(this)

                pos.world?.dropItemNaturally(pos, OldRadio(1))
            }
        }

        @EventHandler
        fun onPlayerInteract(event: org.bukkit.event.player.PlayerInteractEvent) {
            if (event.clickedBlock?.location == pos && event.action == org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
                event.isCancelled = true
                val songs = listOf("/megalovania.json", "/pm.json")

                if (musicTask != null) {
                    musicTask?.cancel()
                    musicTask = null
                } else {
                    val song = plugin.javaClass.getResourceAsStream(
                        songs[rng.nextInt(songs.size)]
                    )?.bufferedReader().use { reader ->
                        val text = reader?.readText()
                        com.google.gson.Gson().fromJson(text, Song::class.java)
                    }
                    if (song != null) {
                        musicTask = createMusicTask(song)
                    }
                }
            }
        }
    }

    data class Song(
        val bpm: Int,
        val data: List<MusicTick>
    )

    data class MusicTick(
        val bass: Pair<Float, Float>?,
        val snare: Pair<Float, Float>?,
        val hat: Pair<Float, Float>?,
        val bassDrum: Pair<Float, Float>?,
        val bell: Pair<Float, Float>?,
        val flute: Pair<Float, Float>?,
        val chime: Pair<Float, Float>?,
        val guitar: Pair<Float, Float>?,
        val xylophone: Pair<Float, Float>?,
        val ironXylophone: Pair<Float, Float>?,
        val cowBell: Pair<Float, Float>?,
        val didgeridoo: Pair<Float, Float>?,
        val bit: Pair<Float, Float>?,
        val banjo: Pair<Float, Float>?,
        val pling: Pair<Float, Float>?,
        val harp: Pair<Float, Float>?
    )

    fun createMusicTask(song: Song) = object : BukkitRunnable() {
        var tick = 0
        override fun run() {
            // @formatter:off
            song.data[tick].apply {
                bass?.let { pos.world?.playSound(pos, "minecraft:block.note_block.bass", it.first, it.second) }
                snare?.let { pos.world?.playSound(pos, "minecraft:block.note_block.snare", it.first, it.second) }
                hat?.let { pos.world?.playSound(pos, "minecraft:block.note_block.hat", it.first, it.second) }
                bassDrum?.let { pos.world?.playSound(pos, "minecraft:block.note_block.bass_drum", it.first, it.second) }
                bell?.let { pos.world?.playSound(pos, "minecraft:block.note_block.bell", it.first, it.second) }
                flute?.let { pos.world?.playSound(pos, "minecraft:block.note_block.flute", it.first, it.second) }
                chime?.let { pos.world?.playSound(pos, "minecraft:block.note_block.chime", it.first, it.second) }
                guitar?.let { pos.world?.playSound(pos, "minecraft:block.note_block.guitar", it.first, it.second) }
                xylophone?.let { pos.world?.playSound(pos, "minecraft:block.note_block.xylophone", it.first, it.second) }
                ironXylophone?.let { pos.world?.playSound(pos, "minecraft:block.note_block.iron_xylophone", it.first, it.second) }
                cowBell?.let { pos.world?.playSound(pos, "minecraft:block.note_block.cow_bell", it.first, it.second) }
                didgeridoo?.let { pos.world?.playSound(pos, "minecraft:block.note_block.didgeridoo", it.first, it.second) }
                bit?.let { pos.world?.playSound(pos, "minecraft:block.note_block.bit", it.first, it.second) }
                banjo?.let { pos.world?.playSound(pos, "minecraft:block.note_block.banjo", it.first, it.second) }
                pling?.let { pos.world?.playSound(pos, "minecraft:block.note_block.pling", it.first, it.second) }
                harp?.let { pos.world?.playSound(pos, "minecraft:block.note_block.harp", it.first, it.second) }
            }
            // @formatter:on

            pos.world.spawnParticle(org.bukkit.Particle.NOTE, pos.clone().add(0.5, 1.2, 0.5), 1, 0.0, 0.0, 0.0, 0.0)

            tick++
            if (tick > (song.data.size - 1) || pos.block.type != org.bukkit.Material.NOTE_BLOCK) {
                this.cancel()
            }
        }
    }.runTaskTimer(plugin, 0, (20 * 60 / song.bpm).toLong())

    init {
        pos.block.type = org.bukkit.Material.NOTE_BLOCK
        plugin.server.pluginManager.registerEvents(eventListener, plugin)
    }
}