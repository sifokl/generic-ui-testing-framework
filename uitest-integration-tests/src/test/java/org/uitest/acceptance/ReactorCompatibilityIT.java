package org.uitest.acceptance;

import org.junit.jupiter.api.Test;
import org.junit.platform.launcher.core.LauncherFactory;

import static org.junit.jupiter.api.Assertions.*;

class ReactorCompatibilityIT {
    @Test
    void failsafeRunsWithTheApprovedJupiterAndLauncher() {
        assertEquals(21, Runtime.version().feature());
        assertEquals("5.14.5", Test.class.getPackage().getImplementationVersion());
        assertEquals("1.14.5", LauncherFactory.class.getPackage().getImplementationVersion());
    }
}
