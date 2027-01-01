package com.praansu.ledgercore.web;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Service identity for smoke checks. The transfer API lands in the
 * next milestone; until then this endpoint is the honest extent of
 * the HTTP surface.
 */
@RestController
public class InfoController {

    @GetMapping("/")
    public Map<String, String> info() {
        return Map.of(
                "name", "LedgerCore",
                "version", "0.1.0-SNAPSHOT",
                "status", "ok",
                "note", "foundation slice: ledger domain and persistence, transfer API next");
    }
}
