package com.kittytalentscompat.network;

import com.kittytalentscompat.KittyTalentsCompat;
import com.kittytalentscompat.integration.apotheosis.ApotheosisCompat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Lightweight Forge network channel for the 5.3 Apothecat Forge Menu. */
public final class CompatNetwork {
    private CompatNetwork() {}

    private static final String PROTOCOL = "5.3";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(KittyTalentsCompat.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static boolean registered = false;

    public static void register() {
        if (registered) return;
        registered = true;
        int id = 0;
        CHANNEL.messageBuilder(OpenForgePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenForgePacket::encode)
                .decoder(OpenForgePacket::decode)
                .consumerMainThread(OpenForgePacket::handle)
                .add();
        CHANNEL.messageBuilder(ForgeActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ForgeActionPacket::encode)
                .decoder(ForgeActionPacket::decode)
                .consumerMainThread(ForgeActionPacket::handle)
                .add();
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }

    /** S2C: Opens (or refreshes) the Kitty Talents Apothecat Forge Menu with live server state. */
    public static final class OpenForgePacket {
        public final int catId;
        public final String catName;
        public final String breedName;
        public final CompoundTag apothecatTag;
        public final ItemStack materialStack;
        public final int materialCount;
        public final String materialRarityName;
        public final int materialRarityRgb;
        public final boolean creative;
        public final ItemStack[] gear; // length 6: weapon, tool, head, chest, legs, feet
        public final String[] gearRarity;
        public final int[] gearRarityRgb;
        public final boolean[] gearAffixable;

        public OpenForgePacket(int catId, String catName, String breedName, CompoundTag apothecatTag,
                               ItemStack materialStack, int materialCount, String materialRarityName, int materialRarityRgb,
                               boolean creative, ItemStack[] gear, String[] gearRarity, int[] gearRarityRgb, boolean[] gearAffixable) {
            this.catId = catId;
            this.catName = catName;
            this.breedName = breedName;
            this.apothecatTag = apothecatTag != null ? apothecatTag : new CompoundTag();
            this.materialStack = materialStack;
            this.materialCount = materialCount;
            this.materialRarityName = materialRarityName;
            this.materialRarityRgb = materialRarityRgb;
            this.creative = creative;
            this.gear = gear;
            this.gearRarity = gearRarity;
            this.gearRarityRgb = gearRarityRgb;
            this.gearAffixable = gearAffixable;
        }

        public static void encode(OpenForgePacket pkt, FriendlyByteBuf buf) {
            buf.writeVarInt(pkt.catId);
            buf.writeUtf(pkt.catName);
            buf.writeUtf(pkt.breedName);
            buf.writeNbt(pkt.apothecatTag);
            buf.writeItem(pkt.materialStack);
            buf.writeVarInt(pkt.materialCount);
            buf.writeUtf(pkt.materialRarityName);
            buf.writeInt(pkt.materialRarityRgb);
            buf.writeBoolean(pkt.creative);
            for (int i = 0; i < 6; i++) {
                buf.writeItem(pkt.gear[i]);
                buf.writeUtf(pkt.gearRarity[i]);
                buf.writeInt(pkt.gearRarityRgb[i]);
                buf.writeBoolean(pkt.gearAffixable[i]);
            }
        }

        public static OpenForgePacket decode(FriendlyByteBuf buf) {
            int catId = buf.readVarInt();
            String catName = buf.readUtf();
            String breedName = buf.readUtf();
            CompoundTag tag = buf.readNbt();
            ItemStack mat = buf.readItem();
            int count = buf.readVarInt();
            String rName = buf.readUtf();
            int rRgb = buf.readInt();
            boolean creative = buf.readBoolean();
            ItemStack[] gear = new ItemStack[6];
            String[] gRar = new String[6];
            int[] gRgb = new int[6];
            boolean[] gAff = new boolean[6];
            for (int i = 0; i < 6; i++) {
                gear[i] = buf.readItem();
                gRar[i] = buf.readUtf();
                gRgb[i] = buf.readInt();
                gAff[i] = buf.readBoolean();
            }
            return new OpenForgePacket(catId, catName, breedName, tag, mat, count, rName, rRgb, creative, gear, gRar, gRgb, gAff);
        }

        public static void handle(OpenForgePacket pkt, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().setPacketHandled(true);
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.kittytalentscompat.client.ApothecatForgeScreen.openOrRefresh(pkt));
        }
    }

    /** C2S: Player clicked an Ascend / Reforge Slot / Reforge All button inside the Apothecat Forge Menu. */
    public static final class ForgeActionPacket {
        public static final int ACTION_ASCEND_CAT = 0;
        public static final int ACTION_REFORGE_ALL = 1;
        public static final int ACTION_REFORGE_SLOT = 2;

        public final int catId;
        public final int action;
        public final int slotIndex;
        public final ItemStack materialTemplate;

        public ForgeActionPacket(int catId, int action, int slotIndex, ItemStack materialTemplate) {
            this.catId = catId;
            this.action = action;
            this.slotIndex = slotIndex;
            this.materialTemplate = materialTemplate;
        }

        public static void encode(ForgeActionPacket pkt, FriendlyByteBuf buf) {
            buf.writeVarInt(pkt.catId);
            buf.writeByte(pkt.action);
            buf.writeByte(pkt.slotIndex);
            buf.writeItem(pkt.materialTemplate);
        }

        public static ForgeActionPacket decode(FriendlyByteBuf buf) {
            return new ForgeActionPacket(buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readItem());
        }

        public static void handle(ForgeActionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().setPacketHandled(true);
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !ModList.get().isLoaded("apotheosis")) return;
            try {
                ApotheosisCompat.handleForgeAction(player, pkt);
            } catch (LinkageError | RuntimeException e) {
                KittyTalentsCompat.LOGGER.error("[KittyTalentsCompat] Apothecat Forge action failed: {}", e.toString());
            }
        }
    }
}
