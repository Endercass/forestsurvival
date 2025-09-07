package shop.betterthanrealms.forestsurvival.item

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.Consumable
import io.papermc.paper.datacomponent.item.FoodProperties
import io.papermc.paper.datacomponent.item.consumable.ConsumeEffect
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.potion.PotionEffect

class RawMeat(amount: Int, source: String) :
    CustomItem(
        Material.BEEF, Component.text(
            "Raw $source Meat"
        ).color(
            TextColor.color(
                0xE9967A
            )
        ).decoration(
            TextDecoration.ITALIC, false
        ), amount
    ) {
    init {
        setData(DataComponentTypes.FOOD, FoodProperties.food().saturation(0.0f).nutrition(1).build())
        setData(
            DataComponentTypes.CONSUMABLE, Consumable.consumable().effects(
                listOf(
                    ConsumeEffect.applyStatusEffects(
                        listOf(
                            PotionEffect(
                                org.bukkit.potion.PotionEffectType.POISON, 100, 0, false, false, true
                            )
                        ), 0.3f
                    )
                )
            ).build()
        )

    }

    companion object {
        fun isRawMeat(item: ItemStack): Boolean {
            val meta = item.itemMeta ?: return false
            val customClass =
                meta.persistentDataContainer.get(
                    NamespacedKey.fromString("forestsurvival:custom_item_class")!!,
                    PersistentDataType.STRING
                ) ?: return false
            return customClass == RawMeat::class.simpleName
        }
    }
}