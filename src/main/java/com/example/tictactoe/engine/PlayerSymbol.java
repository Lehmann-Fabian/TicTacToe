package com.example.tictactoe.engine;

public enum PlayerSymbol {
    X,
    O;

    public PlayerSymbol other() {
        return this == X ? O : X;
    }
}
