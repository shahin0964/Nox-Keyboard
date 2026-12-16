package com.nox.keyboard.core

import com.nox.keyboard.core.bridge.NoxBridgeContract
import com.nox.keyboard.core.config.NoxBuildEnvironment
import com.nox.keyboard.core.config.NoxEnvironmentConfig
import com.nox.keyboard.core.config.NoxIdentity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class NoxCoreFoundationTest {

    @Test
    fun `official project identity remains exact`() {
        assertEquals("Nox Keyboard", NoxIdentity.APPLICATION_NAME)
        assertEquals("com.nox.keyboard", NoxIdentity.PACKAGE_NAME)
        assertEquals("Nox Studios", NoxIdentity.ORGANIZATION)
        assertEquals("com.nox.keyboard/bridge", NoxBridgeContract.METHOD_CHANNEL_NAME)
        assertEquals("com.nox.keyboard/events", NoxBridgeContract.EVENT_CHANNEL_NAME)
    }

    @Test
    fun `environment config enforces https api base url`() {
        assertThrows(IllegalArgumentException::class.java) {
            NoxEnvironmentConfig(
                environment = NoxBuildEnvironment.PRODUCTION,
                versionName = "0.1.0",
                versionCode = 1,
                apiBaseUrl = "http://insecure.example.com",
                enableVerboseLogging = false,
                isDebugBuild = false,
            )
        }
    }

    @Test
    fun `environment enum resolves known ids and defaults safely to production`() {
        assertEquals(NoxBuildEnvironment.DEVELOPMENT, NoxBuildEnvironment.fromId("dev"))
        assertEquals(NoxBuildEnvironment.PRODUCTION, NoxBuildEnvironment.fromId("prod"))
        assertEquals(NoxBuildEnvironment.PRODUCTION, NoxBuildEnvironment.fromId("unknown"))
    }
}
