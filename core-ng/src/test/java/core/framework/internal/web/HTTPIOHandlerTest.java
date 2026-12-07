package core.framework.internal.web;

import io.undertow.server.HttpServerExchange;
import io.undertow.util.HeaderMap;
import io.undertow.util.Headers;
import io.undertow.util.Methods;
import io.undertow.util.Protocols;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * @author neo
 */
@ExtendWith(MockitoExtension.class)
class HTTPIOHandlerTest {
    @Mock
    HttpServerExchange exchange;
    private HTTPIOHandler handler;

    @BeforeEach
    void createHTTPIOHandler() {
        handler = new HTTPIOHandler(null, null, 1000, null);
    }

    @Test
    void hasBody() {
        assertThat(handler.hasBody(0, Methods.GET)).isFalse();
        assertThat(handler.hasBody(0, Methods.POST)).isFalse();
        assertThat(handler.hasBody(-1, Methods.POST)).isTrue();     // without content length header, Transfer-Encoding: chunked
        assertThat(handler.hasBody(100, Methods.PUT)).isTrue();
        assertThat(handler.hasBody(100, Methods.PATCH)).isTrue();
    }

    @Test
    void checkContentLength() {
        assertThat(handler.checkContentLength(1000, exchange)).isTrue();

        when(exchange.getRequestURL()).thenReturn("http://localhost/");
        assertThat(handler.checkContentLength(1001, exchange)).isFalse();
        verify(exchange).setStatusCode(413);
        verify(exchange).endExchange();
    }

    @Test
    void h2Multipart() {
        when(exchange.getProtocol()).thenReturn(Protocols.HTTP_1_1);
        assertThat(handler.h2Multipart(exchange)).isFalse();

        var headers = new HeaderMap();
        when(exchange.getProtocol()).thenReturn(Protocols.HTTP_2_0);
        when(exchange.getRequestHeaders()).thenReturn(headers);
        assertThat(handler.h2Multipart(exchange)).isFalse();

        headers.put(Headers.CONTENT_TYPE, "application/x-www-form-urlencoded");
        assertThat(handler.h2Multipart(exchange)).isFalse();

        headers.put(Headers.CONTENT_TYPE, "multipart/form-data; boundary=----boundary");
        assertThat(handler.h2Multipart(exchange)).isTrue();
    }
}
