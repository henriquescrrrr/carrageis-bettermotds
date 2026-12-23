package pt.henrique.bettermotds.ping;

import com.destroystokyo.paper.network.StatusClient;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.logging.Logger;

/** ViaVersion rewrites the handshake before Paper stores its protocol number. */
public final class ClientProtocolResolver {
    private final Logger logger;
    private Field connection;
    private Field channel;
    private Method pipeline;
    private Method handler;
    private Method userConnection;
    private Method protocolInfo;
    private Method protocolVersion;
    private Method versionNumber;
    private boolean available;
    private boolean warned;

    public ClientProtocolResolver(Logger logger, boolean viaVersionEnabled) {
        this.logger = logger;
        if (!viaVersionEnabled) return;
        try {
            connection = Class.forName("com.destroystokyo.paper.network.PaperNetworkClient")
                    .getDeclaredField("connection");
            connection.setAccessible(true);
            channel = connection.getType().getField("channel");
            pipeline = Class.forName("io.netty.channel.Channel").getMethod("pipeline");
            handler = Class.forName("io.netty.channel.ChannelPipeline").getMethod("get", String.class);
            userConnection = Class.forName("com.viaversion.viaversion.api.platform.ViaChannelHandler")
                    .getMethod("connection");
            protocolInfo = Class.forName("com.viaversion.viaversion.api.connection.UserConnection")
                    .getMethod("getProtocolInfo");
            protocolVersion = Class.forName("com.viaversion.viaversion.api.connection.ProtocolInfo")
                    .getMethod("protocolVersion");
            versionNumber = Class.forName("com.viaversion.viaversion.api.protocol.version.ProtocolVersion")
                    .getMethod("getVersion");
            available = true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            logger.warning("Cannot resolve original ViaVersion ping protocols: " + e);
        }
    }

    public int resolve(StatusClient client) {
        if (available && connection.getDeclaringClass().isInstance(client)) {
            try {
                Object nettyChannel = channel.get(connection.get(client));
                Object decoder = handler.invoke(pipeline.invoke(nettyChannel), "via-decoder");
                if (decoder != null) {
                    Object info = protocolInfo.invoke(userConnection.invoke(decoder));
                    return (int) versionNumber.invoke(protocolVersion.invoke(info));
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                synchronized (this) {
                    if (!warned) {
                        warned = true;
                        logger.warning("Cannot read original ViaVersion ping protocol: " + e);
                    }
                }
            }
        }
        return client.getProtocolVersion();
    }
}
