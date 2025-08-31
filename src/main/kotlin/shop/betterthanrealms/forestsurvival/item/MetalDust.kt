package shop.betterthanrealms.forestsurvival.item

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType

class MetalDust(amount: Int) :
    CustomItem(
        Material.GUNPOWDER, Component.text("Metal Dust").color(
            TextColor.color(
                0xB0C4DE
            )
        ).decoration(
            TextDecoration.ITALIC, false
        ), amount
    ) {
    companion object {
        fun isMetalDust(item: ItemStack): Boolean {
            val meta = item.itemMeta ?: return false
            val customClass =
                meta.persistentDataContainer.get(
                    NamespacedKey.fromString("forestsurvival:custom_item_class")!!,
                    PersistentDataType.STRING
                ) ?: return false
            return customClass == MetalDust::class.simpleName
        }
    }
}