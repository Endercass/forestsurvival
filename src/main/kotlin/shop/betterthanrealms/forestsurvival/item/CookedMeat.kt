package shop.betterthanrealms.forestsurvival.item

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.FoodProperties
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType

class CookedMeat(amount: Int, source: String) :
    CustomItem(
        Material.COOKED_BEEF, Component.text("Cooked $source Meat").color(
            TextColor.color(
                0xFF6347
            )
        ).decoration(
            TextDecoration.ITALIC, false
        ), amount
    ) {
    init {
        setData(DataComponentTypes.FOOD, FoodProperties.food().saturation(0.0f).nutrition(2).build())
    }

    companion object {
        fun isCookedMeat(item: ItemStack): Boolean {
            val meta = item.itemMeta ?: return false
            val customClass =
                meta.persistentDataContainer.get(
                    NamespacedKey.fromString("forestsurvival:custom_item_class")!!,
                    PersistentDataType.STRING
                ) ?: return false
            return customClass == CookedMeat::class.simpleName
        }
    }
}