package com.result.util;

import com.result.exception.ValidationException;

@FunctionalInterface
public interface CheckedRunnable {

    void run() throws ValidationException;
}
