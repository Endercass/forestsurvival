package shop.betterthanrealms.forestsurvival.item

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType

class Sawdust(amount: Int) :
    CustomItem(
        Material.GLOWSTONE_DUST, Component.text("Sawdust").color(TextColor.color(0xD2B48C)).decoration(
            TextDecoration.ITALIC, false
        ), amount
    ) {
    companion object {
        fun isSawdust(item: ItemStack): Boolean {
            val meta = item.itemMeta ?: return false
            val customClass =
                meta.persistentDataContainer.get(
                    NamespacedKey.fromString("forestsurvival:custom_item_class")!!,
                    PersistentDataType.STRING
                ) ?: return false
            return customClass == Sawdust::class.simpleName
        }
    }
}