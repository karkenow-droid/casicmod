package com.royalcasino;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Random;
import java.security.SecureRandom;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("royalcasino")
public class RoyalCasino {
    private static final Random RNG = new SecureRandom();

    public RoyalCasino() {
        MinecraftForge.EVENT_BUS.addListener(this::commands);
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, Long> stake() {
        return Commands.argument("stake", LongArgumentType.longArg(1, 1_000_000));
    }

    private void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("casino")
            .then(Commands.literal("balance").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                return say(p, "Баланс: " + CasinoBank.get(p.server).balance(p.getUUID()));
            }))
            .then(Commands.literal("pay").then(Commands.argument("player", EntityArgument.player())
                .then(stake().executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    ServerPlayer to = EntityArgument.getPlayer(c, "player");
                    long n = LongArgumentType.getLong(c, "stake");
                    boolean ok = CasinoBank.get(p.server).transfer(p.getUUID(), to.getUUID(), n);
                    if (ok) say(to, "Вам перевели монет: " + n);
                    return say(p, ok ? "Переведено: " + n : "Перевод невозможен");
                }))))
            .then(Commands.literal("coinflip").then(stake()
                .then(Commands.literal("heads").executes(c -> play(c, Games.coinFlip(RNG, true))))
                .then(Commands.literal("tails").executes(c -> play(c, Games.coinFlip(RNG, false))))))
            .then(Commands.literal("slots").then(stake().executes(c -> play(c, Games.slots(RNG)))))
            .then(Commands.literal("roulette").then(stake()
                .then(Commands.argument("bet", StringArgumentType.word()).executes(c -> {
                    String bet = StringArgumentType.getString(c, "bet");
                    if (!Games.validRouletteBet(bet))
                        return say(c.getSource().getPlayerOrException(), "Ставка: red, black, even, odd, 0-36");
                    int n = RNG.nextInt(37);
                    String color = n == 0 ? "зелёное" : Games.isRed(n) ? "красное" : "чёрное";
                    return play(c, new Games.Result(n + " " + color, Games.roulettePayout(n, bet)));
                })))));
    }

    /** The result is computed before this call; a stake that can't be paid discards it unshown. */
    private static int play(CommandContext<CommandSourceStack> c, Games.Result r) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        long n = LongArgumentType.getLong(c, "stake");
        CasinoBank bank = CasinoBank.get(p.server);
        if (!bank.settle(p.getUUID(), n, r.multiplier())) return say(p, "Недостаточно монет");
        return say(p, r.text() + (r.multiplier() > 0 ? " — выплата " + n * r.multiplier() : " — проигрыш")
                + ". Баланс: " + bank.balance(p.getUUID()));
    }

    private static int say(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal(text));
        return 1;
    }
}
