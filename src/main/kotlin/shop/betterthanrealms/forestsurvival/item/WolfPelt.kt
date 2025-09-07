package shop.betterthanrealms.forestsurvival.item

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType

class WolfPelt(amount: Int) :
    CustomItem(
        Material.LEATHER, Component.text("Wolf Pelt").color(
            TextColor.color(
                0xA0522D
            )
        ).decoration(
            TextDecoration.ITALIC, false
        ), amount
    ) {
    companion object {
        fun isWolfPelt(item: ItemStack): Boolean {
            val meta = item.itemMeta ?: return false
            val customClass =
                meta.persistentDataContainer.get(
                    NamespacedKey.fromString("forestsurvival:custom_item_class")!!,
                    PersistentDataType.STRING
                ) ?: return false
            return customClass == WolfPelt::class.simpleName
        }
    }
}