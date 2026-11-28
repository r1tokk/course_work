package com.r1tokk.backend.dto;

public enum BenchmarkMode {
    BOTH,
    READ,
    WRITE;

    public boolean includesRead() {
        return this == BOTH || this == READ;
    }

    public boolean includesWrite() {
        return this == BOTH || this == WRITE;
    }
}
