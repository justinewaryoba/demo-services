package com.nmb.bancassurance.customers.exceptions;

public class AmbiguousNmbAccountException extends RuntimeException {
    public AmbiguousNmbAccountException() {
        super("The supplied account, phone, or identification details match multiple customers and do not resolve a single owner.");
    }
}
