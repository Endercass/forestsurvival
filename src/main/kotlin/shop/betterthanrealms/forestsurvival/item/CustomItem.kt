package shop.betterthanrealms.forestsurvival.item

import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType

open class CustomItem(type: Material, val name: Component, amount: Int) : ItemStack(type, amount) {
    init {
        itemMeta = itemMeta.apply {
            displayName(name)
            persistentDataContainer.set(
                NamespacedKey.fromString("forestsurvival:custom_item_class")!!,
                PersistentDataType.STRING,
                this@CustomItem::class.simpleName as String
            )
        }
    }
}