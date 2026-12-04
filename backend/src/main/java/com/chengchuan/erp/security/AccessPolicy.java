package com.chengchuan.erp.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import java.util.*;

/** 部门角色的唯一权限定义；前端读取同一份能力列表，接口默认拒绝未授权资源。 */
@Component("accessPolicy")
public class AccessPolicy {
    private static final Set<String> READ_ALL = Set.of("dashboard", "bi", "orders", "purchases",
            "inventory", "ledger", "operations", "shipments", "returns", "settlements",
            "products", "masters", "mappings", "users", "roles", "audit");
    private static final Set<String> ACTION_ALL = Set.of("orders:create", "orders:manage", "orders:sync",
            "purchases:manage", "purchases:receive", "returns:create", "returns:review", "returns:receive",
            "inventory:manage", "shipments:manage", "settlements:manage", "catalog:manage", "users:manage");
    private static final Map<String, Set<String>> POLICIES = policies();

    private static Map<String, Set<String>> policies() {
        Map<String, Set<String>> map = new HashMap<>();
        map.put("ADMIN", grants(READ_ALL, ACTION_ALL));
        Set<String> viewer = new HashSet<>(READ_ALL);
        viewer.removeAll(Set.of("users", "roles", "audit"));
        map.put("VIEWER", grants(viewer, Set.of()));
        map.put("SALES", grants(Set.of("orders", "returns", "shipments"),
                Set.of("orders:create", "orders:manage", "returns:create")));
        map.put("OPERATOR", grants(Set.of("bi", "orders", "returns", "shipments"), Set.of("orders:sync")));
        map.put("BUYER", grants(Set.of("purchases", "inventory", "ledger", "operations", "products", "masters", "mappings"),
                Set.of("purchases:manage", "catalog:manage")));
        map.put("WAREHOUSE", grants(Set.of("orders", "purchases", "returns", "inventory", "ledger", "operations", "shipments"),
                Set.of("purchases:receive", "returns:receive", "inventory:manage", "shipments:manage")));
        map.put("AFTER_SALES", grants(Set.of("orders", "returns"), Set.of("returns:create", "returns:review")));
        map.put("FINANCE", grants(Set.of("settlements"), Set.of("settlements:manage")));
        return Map.copyOf(map);
    }

    private static Set<String> grants(Set<String> reads, Set<String> actions) {
        Set<String> result = new HashSet<>(actions);
        reads.forEach(resource -> result.add("read:" + resource));
        return Set.copyOf(result);
    }

    public List<String> permissions(String role) {
        return POLICIES.getOrDefault(role, Set.of()).stream().sorted().toList();
    }

    public String currentRole() { return role(SecurityContextHolder.getContext().getAuthentication()); }

    private String role(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) return "";
        return authentication.getAuthorities().stream().map(authority -> authority.getAuthority())
                .filter(value -> value.startsWith("ROLE_"))
                .map(value -> value.substring(5)).filter(POLICIES::containsKey).findFirst().orElse("");
    }

    public boolean canRead(String resource) { return canAction("read:" + resource); }

    public boolean canAction(String action) {
        return POLICIES.getOrDefault(currentRole(), Set.of()).contains(action);
    }

    public Set<String> lookupKinds() {
        if (canRead("masters")) return Set.of("SUPPLIER", "CUSTOMER", "SHOP", "WAREHOUSE", "CHANNEL", "CATEGORY", "UNIT");
        return switch (currentRole()) {
            case "SALES", "OPERATOR", "AFTER_SALES" -> Set.of("CUSTOMER", "SHOP", "WAREHOUSE");
            case "WAREHOUSE" -> Set.of("WAREHOUSE", "CHANNEL");
            default -> Set.of();
        };
    }

    public boolean authorize(Authentication authentication, HttpServletRequest request) {
        Set<String> allowed = POLICIES.getOrDefault(role(authentication), Set.of());
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String[] parts = path.split("/");
        if (parts.length < 3) return false;
        String resource = parts[2], method = request.getMethod();
        if ("GET".equals(method)) {
            if (Set.of("detail", "export").contains(resource)) {
                if (parts.length < 4) return false;
                resource = parts[3];
            }
            return allowed.contains("read:" + resource);
        }
        String action = "";
        if ("POST".equals(method)) {
            action = switch (resource) {
                case "orders" -> parts.length == 3 ? "orders:create"
                        : "sync".equals(parts[3]) ? "orders:sync" : "orders:manage";
                case "purchases" -> path.endsWith("/receive") ? "purchases:receive" : "purchases:manage";
                case "returns" -> parts.length == 3 ? "returns:create"
                        : path.endsWith("/receive") ? "returns:receive" : "returns:review";
                case "inventory", "shipments", "settlements" -> resource + ":manage";
                case "products", "masters", "mappings" -> "catalog:manage";
                case "users" -> "users:manage";
                default -> "";
            };
        } else if ("PUT".equals(method)) {
            action = switch (resource) {
                case "products", "masters", "mappings" -> "catalog:manage";
                case "users" -> "users:manage";
                default -> "";
            };
        }
        return allowed.contains(action);
    }
}
