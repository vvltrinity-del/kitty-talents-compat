package com.kittytalentscompat.command;

import com.kittytalentscompat.KittyTalentsCompat;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Map;

/** /ktcompat status — shows every active and skipped integration live in chat. */
public final class CompatCommand {
    private CompatCommand() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.register(CompatCommand.class);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var cmd = Commands.literal("ktcompat")
                .then(Commands.literal("status").executes(ctx -> sendStatus(ctx.getSource())))
                .executes(ctx -> sendStatus(ctx.getSource()));
        dispatcher.register(cmd);
    }

    private static int sendStatus(CommandSourceStack source) {
        Map<String, String> states = KittyTalentsCompat.integrationStatuses();
        long active = states.values().stream().filter("ON"::equals).count();
        source.sendSuccess(() -> Component.literal("§6§l[Kitty Talents Compat 5.3.0]§r §e" + active + "/" + states.size() + " integrations active:"), false);
        states.forEach((name, status) -> {
            ChatFormatting color = switch (status) {
                case "ON" -> ChatFormatting.GREEN;
                case "DISABLED" -> ChatFormatting.YELLOW;
                case "ERROR" -> ChatFormatting.RED;
                default -> ChatFormatting.DARK_GRAY;
            };
            source.sendSuccess(() -> Component.literal("  • " + name + ": ")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(status).withStyle(color)), false);
        });
        return (int) active;
    }
}
