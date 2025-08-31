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

class Stew(foods: Array<Material>) :
    CustomItem(
        Material.MUSHROOM_STEW, Component.text("Stew").color(
            TextColor.color(
                0xA0522D
            )
        ).decoration(
            TextDecoration.ITALIC, false
        ), 1
    ) {
    init {
        itemMeta = itemMeta.apply {
            lore(
                listOf(
                    Component.text("A steaming bowl of stew made from:").color(
                        TextColor.color(
                            0xFFFF00
                        )
                    ).decoration(TextDecoration.ITALIC, false)
                ) +
                        foods.map { type ->
                            Component.text(
                                " - ${
                                    type.name.replace('_', ' ').lowercase().split(' ')
                                        .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                                }"
                            ).color(
                                TextColor.color(
                                    0xD2B48C
                                )
                            ).decoration(TextDecoration.ITALIC, false)
                        }
            )
            setData(DataComponentTypes.FOOD, FoodProperties.food().saturation(0.0f).nutrition(10).build())
        }
    }

    companion object {
        fun isStew(item: ItemStack): Boolean {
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