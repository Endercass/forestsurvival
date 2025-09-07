package shop.betterthanrealms.forestsurvival

import com.mojang.brigadier.StringReader
import com.mojang.brigadier.arguments.ArgumentType
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType
import com.mojang.brigadier.suggestion.Suggestions
import com.mojang.brigadier.suggestion.SuggestionsBuilder
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.command.brigadier.MessageComponentSerializer
import io.papermc.paper.command.brigadier.argument.CustomArgumentType
import net.kyori.adventure.text.Component
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import shop.betterthanrealms.forestsurvival.item.*
import java.util.concurrent.CompletableFuture


object ItemsArgumentType : CustomArgumentType<Class<*>, String> {
    val ERROR_INVALID_ITEM = SimpleCommandExceptionType(
        MessageComponentSerializer.message().serialize(
            Component.text("Invalid item")
        )
    )


    val options = mapOf(
        CookedMeat::class.java.simpleName to CookedMeat::class.java,
        CookingPot::class.java.simpleName to CookingPot::class.java,
        MetalDust::class.java.simpleName to MetalDust::class.java,
        OldRadio::class.java.simpleName to OldRadio::class.java,
        RawMeat::class.java.simpleName to RawMeat::class.java,
        Sawdust::class.java.simpleName to Sawdust::class.java,
        Stew::class.java.simpleName to Stew::class.java,
        WolfPelt::class.java.simpleName to WolfPelt::class.java,
    )

    override fun parse(reader: StringReader): Class<*> {
        return options[reader.readString() ?: ""] ?: throw ERROR_INVALID_ITEM.create()
    }

    override fun getNativeType(): ArgumentType<String> {
        return StringArgumentType.string()
    }


    override fun <S : Any> listSuggestions(
        context: CommandContext<S>,
        builder: SuggestionsBuilder
    ): CompletableFuture<Suggestions> {
        for (option in options.keys) {
            if (option.lowercase().startsWith(builder.remainingLowerCase)) {
                builder.suggest(option)
            }
        }
        return builder.buildFuture()
    }
}

val giveItemCommand: LiteralCommandNode<CommandSourceStack> = Commands.literal("giveitem")
    .then(
        Commands.argument("item", ItemsArgumentType)
            .then(
                Commands.argument("amount", IntegerArgumentType.integer(1))
                    .then(
                        Commands.argument("extra", StringArgumentType.string())
                            .executes { context ->
                                val itemClass = context.getArgument("item", Class::class.java)
                                val amount = context.getArgument("amount", Int::class.java)
                                val extra = context.getArgument("extra", String::class.java)
                                if (context.source.sender !is Player) {
                                    context.source.sender.sendMessage("This command can only be run by a player")
                                    return@executes 0
                                }
                                val player = context.source.sender as Player
                                if (!player.hasPermission("forestsurvival.giveitem")) {
                                    player.sendMessage("You do not have permission to use this command")
                                    return@executes 0
                                }
                                val item = when (itemClass) {
                                    CookedMeat::class.java -> CookedMeat(amount, extra)
                                    RawMeat::class.java -> RawMeat(amount, extra)
                                    Stew::class.java -> Stew(extra.split(",").map { it.trim() }.toTypedArray())
                                    else -> itemClass.getConstructor(Int::class.java).newInstance(amount) as ItemStack
                                }
                                val remaining = player.inventory.addItem(item)
                                if (remaining.isNotEmpty()) {
                                    player.world.dropItemNaturally(player.location, item)
                                }
                                player.sendMessage(
                                    Component.text("Gave you $amount ")
                                        .append(item.itemMeta?.displayName() ?: Component.text(item.type.name))
                                )
                                1
                            }
                    )
            )).build()