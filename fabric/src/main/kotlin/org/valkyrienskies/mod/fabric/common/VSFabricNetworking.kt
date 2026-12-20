package org.valkyrienskies.mod.fabric.common

import io.netty.buffer.ByteBuf
import io.netty.buffer.Unpooled
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import org.valkyrienskies.core.internal.hooks.VsiCoreHooksIn
import org.valkyrienskies.core.internal.world.VsiPlayer
import org.valkyrienskies.mod.common.ValkyrienSkiesMod
import org.valkyrienskies.mod.common.playerWrapper
import org.valkyrienskies.mod.common.util.MinecraftPlayer

/**
 * Registers VS with the Fabric networking API.
 */
class VSFabricNetworking(
    private val isClient: Boolean
) {
    /**
     * An opaque vs-core packet. Holds a copy of the data, the payload may be shared between threads.
     */
    class VSPayload(private val data: ByteArray) : CustomPacketPayload {
        constructor(buf: ByteBuf) : this(
            ByteArray(buf.readableBytes()).also { buf.getBytes(buf.readerIndex(), it) }
        )

        fun toBuf(): ByteBuf = Unpooled.copiedBuffer(data)

        override fun type(): CustomPacketPayload.Type<VSPayload> = TYPE

        companion object {
            val TYPE = CustomPacketPayload.Type<VSPayload>(
                Identifier.fromNamespaceAndPath(ValkyrienSkiesMod.MOD_ID, "vs_packet")
            )

            val CODEC: StreamCodec<FriendlyByteBuf, VSPayload> = StreamCodec.of(
                { buf, payload -> buf.writeBytes(payload.data) },
                { buf -> VSPayload(ByteArray(buf.readableBytes()).also { buf.readBytes(it) }) }
            )
        }
    }

    private fun registerClientNetworking(hooks: VsiCoreHooksIn) {
        ClientPlayNetworking.registerGlobalReceiver(VSPayload.TYPE) { payload, _ ->
            hooks.onReceiveClient(payload.toBuf())
        }
    }

    fun register(hooks: VsiCoreHooksIn) {
        PayloadTypeRegistry.clientboundPlay().register(VSPayload.TYPE, VSPayload.CODEC)
        PayloadTypeRegistry.serverboundPlay().register(VSPayload.TYPE, VSPayload.CODEC)

        if (isClient) {
            registerClientNetworking(hooks)
        }

        ServerPlayNetworking.registerGlobalReceiver(VSPayload.TYPE) { payload, context ->
            hooks.onReceiveServer(payload.toBuf(), context.player().playerWrapper)
        }
    }

    fun sendToClient(data: ByteBuf, player: VsiPlayer) {
        val serverPlayer = (player as MinecraftPlayer).player as ServerPlayer
        ServerPlayNetworking.send(serverPlayer, VSPayload(data))
    }

    fun sendToServer(data: ByteBuf) {
        ClientPlayNetworking.send(VSPayload(data))
    }
}
