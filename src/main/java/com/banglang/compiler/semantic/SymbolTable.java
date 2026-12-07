package com.banglang.compiler.semantic;

import com.banglang.api.dto.SymbolEntry;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SymbolTable {

    private static class Scope {
        final String name;
        final Map<String, SymbolEntry> symbols = new LinkedHashMap<>();

        Scope(String name) {
            this.name = name;
        }
    }

    private final Deque<Scope> scopes = new ArrayDeque<>();
    private final List<SymbolEntry> allEntries = new ArrayList<>();

    public SymbolTable() {
        enterScope("global");
    }

    public void enterScope(String scopeName) {
        scopes.push(new Scope(scopeName));
    }

    public void exitScope() {
        if (scopes.size() > 1) {
            scopes.pop();
        }
    }

    public String currentScopeName() {
        return scopes.peek().name;
    }

    public boolean declare(String name, String type, int line) {
        Scope current = scopes.peek();
        if (current.symbols.containsKey(name)) {
            return false;
        }
        SymbolEntry entry = new SymbolEntry(name, type, current.name, line);
        current.symbols.put(name, entry);
        allEntries.add(entry);
        return true;
    }

    public SymbolEntry lookup(String name) {
        for (Scope scope : scopes) {
            if (scope.symbols.containsKey(name)) {
                return scope.symbols.get(name);
            }
        }
        return null;
    }

    public List<SymbolEntry> getAllEntries() {
        return List.copyOf(allEntries);
    }
}
