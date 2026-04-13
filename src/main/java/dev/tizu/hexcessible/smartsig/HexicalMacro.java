package dev.tizu.hexcessible.smartsig;

import at.petrak.hexcasting.api.casting.math.HexAngle;
import at.petrak.hexcasting.api.casting.math.HexDir;
import dev.tizu.hexcessible.Hexcessible;
import dev.tizu.hexcessible.Utils;
import dev.tizu.hexcessible.entries.PatternEntries;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class HexicalMacro implements SmartSig.Conditional {

    @Override
    public boolean enabled() {
        // return isModLoaded("hexical");
        return Hexcessible.isModLoaded("hexical");
    }

    @Override
    public @Nullable List<PatternEntries.Entry> get(String query) {
        return getAllMacros().stream()
                .map(m -> getFor(Utils.angle(m)))
                .toList();
    }

    @Override
    public @Nullable PatternEntries.Entry get(List<HexAngle> sig) {
        var all = getAllMacros();
        for (var macro : all) {
            if (macro.equals(Utils.angle(sig))) {
                return getFor(sig);
            }
        }
        return null;
    }

    private List<String> getAllMacros() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return List.of();
        }

        Inventory inventory = player.getInventory();
        var targetItemOpt = ForgeRegistries.ITEMS.getDelegate(
                ResourceLocation.fromNamespaceAndPath("hexical", "grimoire")
        );
        var targetItem = targetItemOpt.map(Holder::get).orElseThrow();

        Stream<ItemStack> playerInvStacks = Stream.of(
                inventory.items,
                inventory.offhand,
                inventory.armor
        ).flatMap(Collection::stream);

        Stream<ItemStack> enderChestStacks = IntStream
                .range(0, player.getEnderChestInventory().getContainerSize())
                .mapToObj(i -> player.getEnderChestInventory().getItem(i));

        return Stream.concat(playerInvStacks, enderChestStacks)
                .filter(stack -> stack.is(targetItem))
                .map(ItemStack::getTag)
                .filter(Objects::nonNull)
                .filter(tag -> tag.contains("expansions"))
                .map(tag -> tag.getCompound("expansions"))
                .map(CompoundTag::getAllKeys)
                .flatMap(Collection::stream)
                .toList();
    }

    private PatternEntries.Entry getFor(List<HexAngle> sig) {
        var i18nkey = Component.translatable("hexcessible.smartsig.grimoire").getString();
        return new PatternEntries.Entry(
                "hexical:grimoire_macro/" + Utils.angle(sig),
                i18nkey,
                () -> false,
                HexDir.EAST,
                List.of(sig),
                List.of(),
                0
        );
    }
}