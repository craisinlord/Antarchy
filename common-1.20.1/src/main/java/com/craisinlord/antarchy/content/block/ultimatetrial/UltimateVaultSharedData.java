package com.craisinlord.antarchy.content.block.ultimatetrial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

public class UltimateVaultSharedData {
    static final String TAG_NAME = "shared_data";
    static final Codec<UltimateVaultSharedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UltimateVaultConfig.LENIENT_ITEM_CODEC.optionalFieldOf("display_item", ItemStack.EMPTY).forGetter(data -> data.displayItem),
            UltimateVaultServerData.UUID_LINKED_SET_CODEC.optionalFieldOf("connected_players", Set.of()).forGetter(data -> data.connectedPlayers),
            Codec.DOUBLE.optionalFieldOf("connected_particles_range", UltimateVaultConfig.DEFAULT_DEACTIVATION_RANGE).forGetter(data -> data.connectedParticlesRange)
    ).apply(instance, UltimateVaultSharedData::new));
    private ItemStack displayItem = ItemStack.EMPTY;
    private Set<UUID> connectedPlayers = new ObjectLinkedOpenHashSet<>();
    private double connectedParticlesRange = UltimateVaultConfig.DEFAULT_DEACTIVATION_RANGE;
    boolean isDirty;

    UltimateVaultSharedData(ItemStack displayItem, Set<UUID> connectedPlayers, double connectedParticlesRange) {
        this.displayItem = displayItem;
        this.connectedPlayers.addAll(connectedPlayers);
        this.connectedParticlesRange = connectedParticlesRange;
    }

    UltimateVaultSharedData() {
    }

    public ItemStack getDisplayItem() {
        return this.displayItem;
    }

    public boolean hasDisplayItem() {
        return !this.displayItem.isEmpty();
    }

    public void setDisplayItem(ItemStack stack) {
        if (!ItemStack.matches(this.displayItem, stack)) {
            this.displayItem = stack.copy();
            this.markDirty();
        }
    }

    boolean hasConnectedPlayers() {
        return !this.connectedPlayers.isEmpty();
    }

    Set<UUID> getConnectedPlayers() {
        return this.connectedPlayers;
    }

    double connectedParticlesRange() {
        return this.connectedParticlesRange;
    }

    void updateConnectedPlayersWithinRange(ServerLevel level, BlockPos pos, UltimateVaultServerData serverData, UltimateVaultConfig config, double range) {
        Set<UUID> players = config.playerDetector()
                .detect(level, pos, range, false)
                .stream()
                .filter(uuid -> !serverData.getRewardedPlayers().contains(uuid))
                .collect(Collectors.toSet());
        if (!this.connectedPlayers.equals(players)) {
            this.connectedPlayers = players;
            this.markDirty();
        }
    }

    private void markDirty() {
        this.isDirty = true;
    }

    void set(UltimateVaultSharedData other) {
        this.displayItem = other.displayItem;
        this.connectedPlayers = other.connectedPlayers;
        this.connectedParticlesRange = other.connectedParticlesRange;
    }
}
