package org.uitest.core.application;

@FunctionalInterface
public interface BrowserSessionFactory {
    /** Opens a fully initialized session. The factory owns rollback until this call returns. */
    BrowserSession open() throws BrowserSession.Failure;
}
