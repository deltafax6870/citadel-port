package com.github.alexthe666.citadel.server.world;

import com.github.alexthe666.citadel.server.tick.ServerTickRateTracker;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.resources.Identifier;
import java.nio.file.Files;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtAccounter;
import javax.annotation.Nonnull;

public class CitadelServerData extends SavedData {

    private static final String IDENTIFIER = "citadel_world_data";

    private MinecraftServer server;

    private ServerTickRateTracker tickRateTracker = null;

    public CitadelServerData(MinecraftServer server) {
        super();
        this.server = server;
    }


    public static final SavedDataType<CitadelServerData> TYPE = new SavedDataType<>(
            Identifier.parse("citadel:" + IDENTIFIER), level -> loadLegacyOrCreate(java.util.Objects.requireNonNull(level).getServer()),
            level -> {
                var server = java.util.Objects.requireNonNull(level).getServer();
                return CompoundTag.CODEC.xmap(tag -> load(server, tag), data -> data.save(new CompoundTag(), null));
            });
    public static SavedDataType<CitadelServerData> factory(MinecraftServer server) { return TYPE; }
    private static CitadelServerData loadLegacyOrCreate(MinecraftServer server) {
        var legacy = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(IDENTIFIER + ".dat");
        if (Files.isRegularFile(legacy)) {
            try {
                var tag = NbtIo.readCompressed(legacy, NbtAccounter.create(64L * 1024 * 1024));
                var migrated = load(server, tag.getCompoundOrEmpty("data"));
                migrated.setDirty();
                return migrated;
            } catch (java.io.IOException failure) {
                throw new IllegalStateException("Unable to migrate legacy Citadel world data", failure);
            }
        }
        return new CitadelServerData(server);
    }

    @Nonnull
    public static CitadelServerData get(MinecraftServer server) {
        var storage = server.getLevel(Level.OVERWORLD).getDataStorage();
        CitadelServerData data = storage.computeIfAbsent(factory(server));
        data.setDirty();
        return data;
    }

    public static CitadelServerData load(MinecraftServer server, CompoundTag tag) {
        CitadelServerData data = new CitadelServerData(server);
        if(tag.contains("TickRateTracker")){
            data.tickRateTracker = new ServerTickRateTracker(server, tag.getCompoundOrEmpty("TickRateTracker"));
        }else{
            data.tickRateTracker = new ServerTickRateTracker(server);
        }
        return data;
    }

    public ServerTickRateTracker getOrCreateTickRateTracker(){
        if(tickRateTracker == null){
            tickRateTracker = new ServerTickRateTracker(server);
        }
        return tickRateTracker;
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if(tickRateTracker != null){
            tag.put("TickRateTracker", tickRateTracker.toTag());
        }
        return tag;
    }
}
