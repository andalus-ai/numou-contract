package io.numou.contract.persistence.jdbc;

import java.util.Map;

/** JSON codec supplied by the composition layer to keep transport libraries out of the core. */
public interface EventPayloadCodec {
    String encode(Map<String, Object> payload);
    Map<String, Object> decode(String json);
}