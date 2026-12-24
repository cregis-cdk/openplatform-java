package io.github.cregiscdk.openplatform.http.netty;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.cregiscdk.openplatform.core.SdkInfo;
import io.github.cregiscdk.openplatform.core.error.CregisSdkException;
import io.github.cregiscdk.openplatform.core.error.SdkErrorCode;
import io.github.cregiscdk.openplatform.core.http.HttpClient;
import io.github.cregiscdk.openplatform.core.http.HttpRequest;
import io.github.cregiscdk.openplatform.core.http.HttpResponse;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.http.DefaultFullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpClientCodec;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpHeaderValues;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.util.CharsetUtil;

import javax.net.ssl.SSLException;
import java.io.IOException;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Netty-based HTTP client (synchronous + async), an alternative to the default
 * OkHttp implementation when {@code SdkConfig.httpClientType} is {@code "netty"}.
 *
 * <p>Requires {@code io.netty:netty-all} on the runtime classpath (declared as
 * {@code provided} by {@code openplatform-http-netty}). HTTPS is supported via
 * Netty's default trust manager.</p>
 */
public class NettyHttpClientAdapter implements HttpClient {

    private static final int MAX_RESPONSE_BYTES = 10 * 1024 * 1024; // 10MB

    private final ObjectMapper objectMapper;
    private final int connectTimeoutSeconds;
    private final EventLoopGroup workerGroup;
    private volatile SslContext sslContext;

    public NettyHttpClientAdapter(int connectTimeoutSeconds) {
        this.objectMapper = new ObjectMapper();
        this.connectTimeoutSeconds = connectTimeoutSeconds;
        this.workerGroup = new NioEventLoopGroup();
    }

    public NettyHttpClientAdapter() {
        this(10);
    }

    /**
     * Shutdown the event loop group. Call this when the application stops.
     */
    public void shutdown() {
        workerGroup.shutdownGracefully();
    }

    @Override
    public HttpResponse execute(HttpRequest request) throws CregisSdkException {
        try {
            return executeAsync(request).join();
        } catch (CompletionException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            if (cause instanceof CregisSdkException sdkException) {
                throw sdkException;
            }
            throw new CregisSdkException(SdkErrorCode.HTTP_ERROR,
                    "HTTP request failed: " + cause.getMessage(), cause);
        }
    }

    @Override
    public CompletableFuture<HttpResponse> executeAsync(HttpRequest request) throws CregisSdkException {
        CompletableFuture<HttpResponse> future = new CompletableFuture<>();

        try {
            URI uri = new URI(request.getUrl());
            boolean ssl = "https".equalsIgnoreCase(uri.getScheme());
            String host = uri.getHost();
            int port = uri.getPort() != -1 ? uri.getPort() : (ssl ? 443 : 80);
            String path = uri.getRawPath() == null || uri.getRawPath().isEmpty() ? "/" : uri.getRawPath();
            if (uri.getRawQuery() != null) {
                path = path + "?" + uri.getRawQuery();
            }

            final SslContext ctx = ssl ? sslContext() : null;

            Bootstrap bootstrap = new Bootstrap();
            bootstrap.group(workerGroup)
                    .channel(NioSocketChannel.class)
                    .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeoutSeconds * 1000)
                    .option(ChannelOption.SO_KEEPALIVE, true)
                    .handler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ChannelPipeline p = ch.pipeline();
                            if (ctx != null) {
                                p.addLast(ctx.newHandler(ch.alloc(), host, port));
                            }
                            p.addLast(new HttpClientCodec());
                            p.addLast(new HttpObjectAggregator(MAX_RESPONSE_BYTES));
                            p.addLast(new SimpleChannelInboundHandler<FullHttpResponse>() {
                                @Override
                                protected void channelRead0(ChannelHandlerContext c, FullHttpResponse msg) {
                                    Map<String, String> headers = new HashMap<>();
                                    for (Map.Entry<String, String> entry : msg.headers()) {
                                        headers.put(entry.getKey(), entry.getValue());
                                    }
                                    String body = msg.content().toString(CharsetUtil.UTF_8);

                                    future.complete(HttpResponse.builder()
                                            .statusCode(msg.status().code())
                                            .headers(headers)
                                            .body(body)
                                            .build());
                                    c.close();
                                }

                                @Override
                                public void exceptionCaught(ChannelHandlerContext c, Throwable cause) {
                                    future.completeExceptionally(new CregisSdkException(
                                            SdkErrorCode.HTTP_ERROR,
                                            "Netty HTTP request failed: " + cause.getMessage(),
                                            cause));
                                    c.close();
                                }
                            });
                        }
                    });

            String body = request.getBody();
            byte[] content = body != null ? body.getBytes(CharsetUtil.UTF_8) : new byte[0];
            io.netty.handler.codec.http.HttpRequest nettyRequest = new DefaultFullHttpRequest(
                    HttpVersion.HTTP_1_1,
                    HttpMethod.valueOf(request.getMethod() == null ? "POST" : request.getMethod()),
                    path,
                    body != null ? Unpooled.wrappedBuffer(content) : Unpooled.EMPTY_BUFFER);

            nettyRequest.headers().set(HttpHeaderNames.HOST, port == 80 || port == 443 ? host : host + ":" + port);
            nettyRequest.headers().set(HttpHeaderNames.CONNECTION, HttpHeaderValues.CLOSE);
            if (body != null) {
                nettyRequest.headers().set(HttpHeaderNames.CONTENT_TYPE, "application/json; charset=utf-8");
                nettyRequest.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, content.length);
            }
            nettyRequest.headers().set(HttpHeaderNames.USER_AGENT, SdkInfo.USER_AGENT);
            nettyRequest.headers().set("X-SDK-Name", SdkInfo.SDK_NAME);
            nettyRequest.headers().set("X-SDK-Version", SdkInfo.SDK_VERSION);
            nettyRequest.headers().set("X-SDK-Language", SdkInfo.SDK_LANGUAGE);
            request.getHeaders().forEach(nettyRequest.headers()::set);

            ChannelFuture connectFuture = bootstrap.connect(host, port);
            connectFuture.addListener((ChannelFutureListener) f -> {
                if (!f.isSuccess()) {
                    future.completeExceptionally(new CregisSdkException(
                            SdkErrorCode.HTTP_ERROR,
                            "Failed to connect to " + host + ":" + port + ": "
                                    + (f.cause() != null ? f.cause().getMessage() : "unknown"),
                            f.cause()));
                    return;
                }
                f.channel().writeAndFlush(nettyRequest).addListener((ChannelFutureListener) wf -> {
                    if (!wf.isSuccess()) {
                        future.completeExceptionally(new CregisSdkException(
                                SdkErrorCode.HTTP_ERROR,
                                "Failed to send HTTP request: "
                                        + (wf.cause() != null ? wf.cause().getMessage() : "unknown"),
                                wf.cause()));
                        wf.channel().close();
                    }
                });
            });

        } catch (Exception e) {
            future.completeExceptionally(new CregisSdkException(
                    SdkErrorCode.HTTP_ERROR,
                    "Failed to execute HTTP request: " + e.getMessage(),
                    e));
        }

        return future;
    }

    private SslContext sslContext() throws IOException {
        SslContext ctx = sslContext;
        if (ctx == null) {
            synchronized (this) {
                ctx = sslContext;
                if (ctx == null) {
                    try {
                        ctx = SslContextBuilder.forClient().build();
                    } catch (SSLException e) {
                        throw new IOException("Failed to initialize SSL context: " + e.getMessage(), e);
                    }
                    sslContext = ctx;
                }
            }
        }
        return ctx;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T post(String url, String body, Class<T> responseType) throws CregisSdkException {
        HttpRequest request = HttpRequest.builder()
                .method("POST")
                .url(url)
                .header("Content-Type", "application/json")
                .body(body)
                .build();
        HttpResponse response = execute(request);
        return parseResponse(response, responseType);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> CompletableFuture<T> postAsync(String url, String body, Class<T> responseType) throws CregisSdkException {
        HttpRequest request = HttpRequest.builder()
                .method("POST")
                .url(url)
                .header("Content-Type", "application/json")
                .body(body)
                .build();
        return executeAsync(request).thenApply(resp -> parseResponse(resp, responseType));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T post(String url, String body, TypeReference<T> typeRef) throws CregisSdkException {
        HttpRequest request = HttpRequest.builder()
                .method("POST")
                .url(url)
                .header("Content-Type", "application/json")
                .body(body)
                .build();
        HttpResponse response = execute(request);
        return parseResponse(response, typeRef);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> CompletableFuture<T> postAsync(String url, String body, TypeReference<T> typeRef) throws CregisSdkException {
        HttpRequest request = HttpRequest.builder()
                .method("POST")
                .url(url)
                .header("Content-Type", "application/json")
                .body(body)
                .build();
        return executeAsync(request).thenApply(resp -> parseResponse(resp, typeRef));
    }

    @SuppressWarnings("unchecked")
    private <T> T parseResponse(HttpResponse response, Class<T> responseType) throws CregisSdkException {
        if (response.getStatusCode() >= 500) {
            throw new CregisSdkException(SdkErrorCode.API_ERROR,
                    "Server error: HTTP " + response.getStatusCode(),
                    response.getStatusCode());
        }

        try {
            JsonNode rootNode = objectMapper.readTree(response.getBody());
            int code = rootNode.has("code") ? rootNode.get("code").asInt() : -1;
            String message = rootNode.has("message") ? rootNode.get("message").asText() : "Unknown error";
            String traceId = rootNode.has("traceId") ? rootNode.get("traceId").asText() : null;

            // Code 0 or 200 means SUCCESS - don't throw exception
            if (code != 0 && code != 200) {
                throw CregisSdkException.fromApiResponse(code, message, response.getStatusCode(), traceId);
            }

            JsonNode dataNode = rootNode.get("data");
            if (dataNode == null || dataNode.isNull()) {
                if (responseType == Void.class || responseType == void.class) {
                    return null;
                }
                return (T) objectMapper.treeToValue(objectMapper.createObjectNode(), responseType);
            }

            return objectMapper.treeToValue(dataNode, responseType);
        } catch (JsonProcessingException e) {
            throw new CregisSdkException(SdkErrorCode.API_ERROR,
                    "Failed to parse response: " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> T parseResponse(HttpResponse response, TypeReference<T> typeRef) throws CregisSdkException {
        if (response.getStatusCode() >= 500) {
            throw new CregisSdkException(SdkErrorCode.API_ERROR,
                    "Server error: HTTP " + response.getStatusCode(),
                    response.getStatusCode());
        }

        try {
            JsonNode rootNode = objectMapper.readTree(response.getBody());
            int code = rootNode.has("code") ? rootNode.get("code").asInt() : -1;
            String message = rootNode.has("message") ? rootNode.get("message").asText() : "Unknown error";
            String traceId = rootNode.has("traceId") ? rootNode.get("traceId").asText() : null;

            // Code 0 or 200 means SUCCESS - don't throw exception
            if (code != 0 && code != 200) {
                throw CregisSdkException.fromApiResponse(code, message, response.getStatusCode(), traceId);
            }

            JsonNode dataNode = rootNode.get("data");
            if (dataNode == null || dataNode.isNull()) {
                return objectMapper.readValue("{}", objectMapper.constructType(typeRef.getType()));
            }

            return objectMapper.readValue(objectMapper.treeAsTokens(dataNode), objectMapper.constructType(typeRef.getType()));
        } catch (IOException e) {
            throw new CregisSdkException(SdkErrorCode.API_ERROR,
                    "Failed to parse response: " + e.getMessage(), e);
        }
    }
}
