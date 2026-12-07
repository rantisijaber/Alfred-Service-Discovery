package com.jaberrantisi.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.jaberrantisi.exception.ServiceConfigException;
import lombok.*;

import javax.net.ssl.HostnameVerifier;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Properties;
import java.util.UUID;

@Setter
@Getter
public class AlfredService {
    private final UUID instanceId;
    private final String serviceName;
    private final String host;
    private final int port;
    private Instant timeRegistered;
    private volatile Instant lastHeartbeat;
    private int ttl;
    private volatile AlfredServiceStatus status;

    public AlfredService(String serviceName, int ttl) {
        this.serviceName = serviceName;
        this.ttl = ttl;
        this.instanceId = UUID.randomUUID();

        Properties props = loadPropsIfPresent();
        this.host = getHostConfig(props);
        this.port = getPortConfig(props);
        this.status = AlfredServiceStatus.HEALTHY;

    }
    private static Properties loadPropsIfPresent() {
        Path p = Path.of("config/application.properties");
        if (!Files.exists(p)) return null;

        Properties props = new Properties();

        try (InputStream inputStream = Files.newInputStream(p)) {
            props.load(inputStream);
            return props;
        } catch (IOException e) {
            throw new ServiceConfigException("Could not load config file: " + e);
        }
    }

    private static String resolveProps(String envKey,  String propKey, Properties properties) {
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isEmpty()) {
            return envValue;
        }
        return properties != null ? properties.getProperty(propKey) : null;
    }

    private static String getHostConfig(Properties props) {
        String host = resolveProps("ALFRED_HOST", "service.host", props);

        if (host == null) {
            throw new ServiceConfigException("Host not set, " +
                    "add ALFRED_HOST in env . " +
                    "or set service.host in config/application.properties");
        }
            return host;
    }

    private static int getPortConfig(Properties props) {
        String portStr = resolveProps("ALFRED_PORT", "service.port", props);
        if (portStr == null) throw new ServiceConfigException("Host and port not set, " +
                "add ALFRED_PORT in env " +
                "or set and service.port in config/application.properties");
        int portInt;
        try {
            portInt = Integer.parseInt(portStr.trim());
        } catch (NumberFormatException e) {
            throw new ServiceConfigException("Could not parse string port into an integer\n " + e +
                    "Port needs to be a valid integer\n" +
                    "Current port: + " + portStr + '\n' +
                    "Check config/application.properties or your env file");
        }

        return portInt;
    }

    @JsonCreator
    public AlfredService(
                @JsonProperty("serviceName") String serviceName,
                @JsonProperty("host") String host,
                @JsonProperty("port") int port,
                @JsonProperty("ttl") int ttl,
                @JsonProperty("instanceId") UUID instanceId,
                @JsonProperty("timeRegistered") Instant timeRegistered,
                @JsonProperty("lastHeartbeat") Instant lastHeartbeat,
                @JsonProperty("status") AlfredServiceStatus status) {
            this.serviceName = serviceName;
            this.host = host;
            this.port = port;
            this.ttl = ttl;
            this.instanceId = instanceId;
            this.timeRegistered = timeRegistered;
            this.lastHeartbeat = lastHeartbeat;
            this.status = status;
    }
}


