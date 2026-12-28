package com.royalcasino;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

/** Server-only balances. All calls happen on the server thread, so each operation is atomic. */
public class CasinoBank extends SavedData {
    private static final long START = 1000, MAX = 1_000_000_000_000L;
    private final Map<UUID, Long> balances = new HashMap<>();

    private static final SavedData.Factory<CasinoBank> FACTORY = new SavedData.Factory<>(
            CasinoBank::new, CasinoBank::load, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    public static CasinoBank get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "royalcasino_bank");
    }

    public long balance(UUID id) { return balances.getOrDefault(id, START); }

    private void set(UUID id, long value) {
        balances.put(id, Math.min(value, MAX));
        setDirty();
    }

    public boolean settle(UUID id, long stake, int multiplier) {
        long have = balance(id);
        if (stake <= 0 || stake > have) return false;
        set(id, have - stake + stake * multiplier);
        return true;
    }

    public boolean transfer(UUID from, UUID to, long amount) {
        if (from.equals(to) || amount <= 0 || amount > balance(from) || balance(to) > MAX - amount) return false;
        set(from, balance(from) - amount);
        set(to, balance(to) + amount);
        return true;
    }

    private static CasinoBank load(CompoundTag tag, HolderLookup.Provider provider) {
        CasinoBank bank = new CasinoBank();
        CompoundTag map = tag.getCompound("balances");
        for (String key : map.getAllKeys()) bank.balances.put(UUID.fromString(key), map.getLong(key));
        return bank;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag map = new CompoundTag();
        balances.forEach((id, v) -> map.putLong(id.toString(), v));
        tag.put("balances", map);
        return tag;
    }
}
