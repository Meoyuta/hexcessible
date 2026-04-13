package dev.tizu.hexcessible.entries;

import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.casting.math.HexAngle;
import at.petrak.hexcasting.api.casting.math.HexDir;
import at.petrak.hexcasting.api.mod.HexTags;
import at.petrak.hexcasting.xplat.IXplatAbstractions;
import dev.tizu.hexcessible.Hexcessible;
import dev.tizu.hexcessible.Utils;
import dev.tizu.hexcessible.smartsig.SmartSig.SmartSigRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@SuppressWarnings("FieldMayBeFinal")
public class PatternEntries {
    public static final PatternEntries INSTANCE = new PatternEntries();
    private final Map<String, List<HexAngle>> perWorldCache = new HashMap<>();
    private final Map<String, List<Entry>> fuzzySearchCache = new HashMap<>();
    private List<Entry> entries = new ArrayList<>();
    private List<String> perWorld = new ArrayList<>();

    private PatternEntries() {
        reindex();
    }

    public void reindex() {
        entries.clear();
        perWorld.clear();

        var actionRegistry = IXplatAbstractions.INSTANCE.getActionRegistry();

        for (var id : actionRegistry.keySet()) {
            var actionEntry = actionRegistry.get(id);
            if (actionEntry == null) {
                Hexcessible.LOGGER.error("Failed to get action entry for id {}", id);
                continue;
            }

            var key = net.minecraft.resources.ResourceKey.create(actionRegistry.key(), id);

            String name = Component.translatable(
                    HexAPI.instance().getActionI18nKey(key)
            ).getString();

            Supplier<Boolean> checkLock = () -> BookEntries.INSTANCE.isLocked(id.toString());
            var dir = actionEntry.prototype().getStartDir();
            var sig = List.of(actionEntry.prototype().getAngles());
            var impls = BookEntries.INSTANCE.get(id);

            boolean isPerWorld = actionRegistry.getHolder(key)
                    .map(holder -> holder.is(HexTags.Actions.PER_WORLD_PATTERN))
                    .orElse(false);

            if (isPerWorld) {
                perWorld.add(id.toString());
            }

            entries.add(new Entry(id.toString(), name, checkLock, dir, sig, impls, 0));
        }

        invalidateCaches();
    }

    private void populatePerWorldCache() {
        Hexcessible.cfg().knownWorldPatterns.forEach(p -> {
            var knownEntry = p.split(" ");
            if (knownEntry.length != 3 || !knownEntry[0].equals(Utils.getWorldContext())) {
                return;
            }

            var id = ResourceLocation.tryParse(knownEntry[1]);
            if (id != null) {
                perWorldCache.put(id.toString(), Utils.angle(knownEntry[2]));
            }
        });
    }

    public void invalidateCaches() {
        perWorldCache.clear();
        fuzzySearchCache.clear();
        populatePerWorldCache();
    }

    public List<Entry> get() {
        // FIXME: when no query, smart sigs won't be included, even when some
        // may work without a query
        return entries;
    }

    /**
     * Fuzzy-filtered search (for autocomplete)
     */
    public List<Entry> get(String query) {
        if (query == null || query.isEmpty()) {
            return get();
        }

        if (fuzzySearchCache.containsKey(query)) {
            return fuzzySearchCache.get(query);
        }

        var entries = new ArrayList<>(this.entries);
        entries.addAll(SmartSigRegistry.get(query));

        var result = new ArrayList<>(entries.stream()
                .map(e -> {
                    var score = e.z * 10_000; // base score based on z index
                    score += Utils.fluffySearch(query, e.name()) * 3; // important!
                    score += Utils.fluffySearch(query, e.id().replaceAll("[:_/]", " "));
                    return Map.entry(e, score);
                })
                .filter(e -> (Integer) e.getValue() > 0)// Why IDEA cannot infer this e.getVaule is a Integer not Object...
                .sorted((a, b) -> (Integer) b.getValue() - (Integer) a.getValue())
                .map(Map.Entry::getKey)
                .toList());

        fuzzySearchCache.put(query, result);
        return result;
    }

    public @Nullable Entry getFromSig(List<HexAngle> sig) {
        var smart = SmartSigRegistry.get(sig);
        if (smart != null) {
            return smart;
        }

        return entries.stream()
                .filter(e -> e.is(sig))
                .findFirst()
                .orElse(null);
    }

    public @Nullable List<HexAngle> getPerWorldSig(Entry entry) {
        if (!entry.isPerWorld()) {
            return null;
        }
        return perWorldCache.get(entry.id());
    }

    public void setPerWorldSig(Entry entry, List<HexAngle> sig) {
        if (!entry.isPerWorld()) {
            throw new IllegalStateException("Tried to set per-world sig for non-per-world pattern");
        }

        var sigStr = Utils.angle(sig);
        var worldCtx = Utils.getWorldContext();
        var entryIdStr = entry.id();

        perWorldCache.put(entry.id(), sig);

        var kgp = new ArrayList<>(Hexcessible.cfg().knownWorldPatterns);
        kgp.removeIf(p -> {
            var parts = p.split(" ");
            return parts.length == 3 && parts[0].equals(worldCtx) && parts[1].equals(entryIdStr);
        });
        kgp.add(worldCtx + " " + entryIdStr + " " + sigStr);
        Hexcessible.cfg().knownWorldPatterns = kgp;
        Hexcessible.cfg().markDirty();

        Hexcessible.LOGGER.info("Learned per-world pattern {}", entry.id());
    }

    public static record Entry(
            String id,
            String rawName,
            Supplier<Boolean> checkLock,
            HexDir dir,
            List<List<HexAngle>> sig,
            List<BookEntries.Entry> impls,
            int z
    ) {
        public boolean locked() {
            return checkLock.get();
        }

        public String name() {
            if (isAliased()) {
                return Hexcessible.cfg().patternAliases.get(id);
            }
            return rawName;
        }

        public boolean isAliased() {
            return Hexcessible.cfg().patternAliases.containsKey(id);
        }

        public String toSignature() {
            var sb = new StringBuilder();
            for (var s : sig) {
                sb.append("<")
                        .append(dir)
                        .append(",")
                        .append(Utils.angle(s).toLowerCase())
                        .append(">");
            }
            return sb.toString();
        }

        @Override
        public @NotNull String toString() {
            var sb = new StringBuilder();
            if (Hexcessible.cfg().tooltipRenderSigs) {
                sb.append(toSignature());
                sb.append(" ");
            }
            sb.append(name());
            return sb.toString();
        }

        @SuppressWarnings("BooleanMethodIsAlwaysInverted")
        public boolean isPerWorld() {
            return INSTANCE.perWorld.contains(id);
        }

        public @Nullable List<List<HexAngle>> sig() {
            if (!isPerWorld()) {
                return sig;
            }

            var pws = INSTANCE.getPerWorldSig(this);
            if (pws != null) {
                return List.of(pws);
            }
            return null;
        }

        public boolean is(List<HexAngle> other) {
            var sig = this.sig();
            return sig != null && sig.size() == 1 && other.equals(sig.get(0));
        }
    }
}