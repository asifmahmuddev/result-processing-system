package com.result.util;

import com.result.exception.ValidationException;

@FunctionalInterface
public interface CheckedSupplier<T> {

    T get() throws ValidationException;
}
