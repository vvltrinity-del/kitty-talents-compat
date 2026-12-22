package com.kittytalentscompat.network;

import com.kittytalentscompat.KittyTalentsCompat;
import com.kittytalentscompat.integration.apotheosis.ApotheosisCompat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import com.kittytalents.util.DistExecutor;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

/** Packets for the 5.3 Apothecat Forge Menu. */
public final class CompatNetwork {
    private CompatNetwork() {}

    private static final String PROTOCOL = "6";

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL);
        registrar.playToClient(OpenForgePacket.TYPE, StreamCodec.of((buf, p) -> OpenForgePacket.encode(p, buf), OpenForgePacket::decode), OpenForgePacket::handle);
        registrar.playToServer(ForgeActionPacket.TYPE, StreamCodec.of((buf, p) -> ForgeActionPacket.encode(p, buf), ForgeActionPacket::decode), ForgeActionPacket::handle);
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(KittyTalentsCompat.MODID, name));
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload packet) {
        PacketDistributor.sendToPlayer(player, packet);
    }

    public static void sendToServer(CustomPacketPayload packet) {
        PacketDistributor.sendToServer(packet);
    }

    /** S2C: Opens (or refreshes) the Kitty Talents Apothecat Forge Menu with live server state. */
    public static final class OpenForgePacket implements CustomPacketPayload {
        public static final Type<OpenForgePacket> TYPE = CompatNetwork.type("open_forge");

        @Override
        public Type<OpenForgePacket> type() { return TYPE; }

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

        public static void encode(OpenForgePacket pkt, RegistryFriendlyByteBuf buf) {
            buf.writeVarInt(pkt.catId);
            buf.writeUtf(pkt.catName);
            buf.writeUtf(pkt.breedName);
            buf.writeNbt(pkt.apothecatTag);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, pkt.materialStack);
            buf.writeVarInt(pkt.materialCount);
            buf.writeUtf(pkt.materialRarityName);
            buf.writeInt(pkt.materialRarityRgb);
            buf.writeBoolean(pkt.creative);
            for (int i = 0; i < 6; i++) {
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, pkt.gear[i]);
                buf.writeUtf(pkt.gearRarity[i]);
                buf.writeInt(pkt.gearRarityRgb[i]);
                buf.writeBoolean(pkt.gearAffixable[i]);
            }
        }

        public static OpenForgePacket decode(RegistryFriendlyByteBuf buf) {
            int catId = buf.readVarInt();
            String catName = buf.readUtf();
            String breedName = buf.readUtf();
            CompoundTag tag = buf.readNbt();
            ItemStack mat = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
            int count = buf.readVarInt();
            String rName = buf.readUtf();
            int rRgb = buf.readInt();
            boolean creative = buf.readBoolean();
            ItemStack[] gear = new ItemStack[6];
            String[] gRar = new String[6];
            int[] gRgb = new int[6];
            boolean[] gAff = new boolean[6];
            for (int i = 0; i < 6; i++) {
                gear[i] = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
                gRar[i] = buf.readUtf();
                gRgb[i] = buf.readInt();
                gAff[i] = buf.readBoolean();
            }
            return new OpenForgePacket(catId, catName, breedName, tag, mat, count, rName, rRgb, creative, gear, gRar, gRgb, gAff);
        }

        public static void handle(OpenForgePacket pkt, IPayloadContext ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.kittytalentscompat.client.ApothecatForgeScreen.openOrRefresh(pkt));
        }
    }

    /** C2S: Player clicked an Ascend / Reforge Slot / Reforge All button inside the Apothecat Forge Menu. */
    public static final class ForgeActionPacket implements CustomPacketPayload {
        public static final Type<ForgeActionPacket> TYPE = CompatNetwork.type("forge_action");

        @Override
        public Type<ForgeActionPacket> type() { return TYPE; }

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

        public static void encode(ForgeActionPacket pkt, RegistryFriendlyByteBuf buf) {
            buf.writeVarInt(pkt.catId);
            buf.writeByte(pkt.action);
            buf.writeByte(pkt.slotIndex);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, pkt.materialTemplate);
        }

        public static ForgeActionPacket decode(RegistryFriendlyByteBuf buf) {
            return new ForgeActionPacket(buf.readVarInt(), buf.readByte(), buf.readByte(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
        }

        public static void handle(ForgeActionPacket pkt, IPayloadContext ctx) {
            if (!(ctx.player() instanceof ServerPlayer player) || !ModList.get().isLoaded("apotheosis")) return;
            try {
                ApotheosisCompat.handleForgeAction(player, pkt);
            } catch (LinkageError | RuntimeException e) {
                KittyTalentsCompat.LOGGER.error("[KittyTalentsCompat] Apothecat Forge action failed: {}", e.toString());
            }
        }
    }
}
