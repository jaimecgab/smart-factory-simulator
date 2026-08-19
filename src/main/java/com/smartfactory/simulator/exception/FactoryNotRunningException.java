package com.smartfactory.simulator.exception;

public class FactoryNotRunningException extends RuntimeException {
    public FactoryNotRunningException() {
        super("Factory must be running to inject a failure");
    }
}
